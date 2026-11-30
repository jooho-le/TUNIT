#!/usr/bin/env python3
"""Opt-in real providers -> session HTTP -> disposable PostgreSQL. Never uses a development DB.

Requires PostgreSQL CLI tools, Java 21, and an already built backend JAR.
At most two public sample queries and one cached follow-up GET after Retry-After;
no server-side retry or authentication bypass.
Exit 0: primary Recording search/resolve verified, 2: partial/unavailable, 1: test failure.
"""
import argparse
import hashlib
import http.cookiejar
import json
import os
from pathlib import Path
import re
import secrets
import shutil
import socket
import subprocess as sp
import tempfile
import time
import urllib.error
import urllib.request
import uuid


def free_port():
    with socket.socket() as connection:
        connection.bind(("127.0.0.1", 0))
        return connection.getsockname()[1]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--allow-live-requests", action="store_true", required=True)
    parser.add_argument("--jar", type=Path, required=True)
    parser.add_argument("--report-dir", type=Path, required=True)
    args = parser.parse_args()
    jar = args.jar.resolve(strict=True)
    out = args.report_dir.resolve()
    out.mkdir(parents=True, exist_ok=True)
    pg = Path(sp.check_output(["pg_config", "--bindir"], text=True).strip())
    work = Path(tempfile.mkdtemp(prefix="tunit-recording-smoke-"))
    work.chmod(0o700)
    report = {"realProviderNetwork": True, "fixture": False,
              "database": "owned disposable PostgreSQL", "jarSha256": hashlib.sha256(jar.read_bytes()).hexdigest(),
              "operations": [], "primaryRecordingFlow": "NOT_VERIFIED", "linkedFallbackFlow": "NOT_VERIFIED",
              "existingTastePut": "fixture integration only; not exercised with live 5/10 selections"}
    child, started, exit_code = None, False, 1
    env = os.environ.copy()
    dbport, webport = free_port(), free_port()
    password = secrets.token_hex(32)
    pwfile = work / "password"
    pwfile.write_text(password)
    pwfile.chmod(0o600)
    url = f"jdbc:postgresql://127.0.0.1:{dbport}/tunit_recording_smoke"
    env.update(DB_URL=url, DB_USERNAME="tunit_recording_smoke", DB_PASSWORD=password, PGPASSWORD=password,
               SPRING_DATASOURCE_URL=url, SPRING_DATASOURCE_USERNAME="tunit_recording_smoke", SPRING_DATASOURCE_PASSWORD=password,
               SPRING_FLYWAY_URL=url, SPRING_FLYWAY_USER="tunit_recording_smoke", SPRING_FLYWAY_PASSWORD=password,
               SPRING_PROFILES_ACTIVE="local", SERVER_PORT=str(webport), APP_PUBLIC_URL=f"http://127.0.0.1:{webport}",
               CATALOG_LIVE_SEARCH_ENABLED="true", CATALOG_LIVE_MUSICBRAINZ_ENABLED="true", CATALOG_LIVE_THEAUDIODB_ENABLED="true",
               MUSICBRAINZ_USER_AGENT="TUNIT/0.1 (https://github.com/jooho-le/TUNIT)",
               THEAUDIODB_USER_AGENT="TUNIT/0.1 (https://github.com/jooho-le/TUNIT)", THEAUDIODB_V1_KEY="123",
               CATALOG_ARTWORK_HOSTS="", CATALOG_EXTERNAL_HOSTS="")

    def run(command, logfile):
        with (out / logfile).open("w") as log:
            sp.run([str(a) for a in command], env=env, stdout=log, stderr=sp.STDOUT, check=True)

    def db(sql):
        return sp.check_output([str(pg / "psql"), "-h", "127.0.0.1", "-p", str(dbport), "-U", "tunit_recording_smoke",
                                "-d", "tunit_recording_smoke", "-w", "-X", "-At", "-c", sql], env=env, text=True).strip()

    try:
        run([pg / "initdb", "-D", work / "data", "--username=tunit_recording_smoke", "--pwfile=" + str(pwfile),
             "--auth-local=scram-sha-256", "--auth-host=scram-sha-256", "--encoding=UTF8", "--locale=C"], "real-initdb.log")
        run([pg / "pg_ctl", "-D", work / "data", "-l", work / "postgres.log", "-o", f"-h 127.0.0.1 -p {dbport} -k {work}", "-w", "start"], "real-pg.log")
        started = True
        run([pg / "createdb", "-h", "127.0.0.1", "-p", str(dbport), "-U", "tunit_recording_smoke", "tunit_recording_smoke"], "real-createdb.log")
        java_home = env.get("TUNIT_JAVA_HOME") or env.get("JAVA_HOME") or "/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
        with (out / "real-spring.log").open("w") as log:
            child = sp.Popen([str(Path(java_home) / "bin/java"), "-jar", str(jar)], env=env, stdout=log, stderr=sp.STDOUT)
        client = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
        base, csrf = f"http://127.0.0.1:{webport}/api/v1", None

        def request(method, path, body=None):
            headers = {"Content-Type": "application/json"} if body is not None else {}
            if method != "GET" and csrf:
                headers[csrf["headerName"]] = csrf["token"]
            req = urllib.request.Request(base + path, data=json.dumps(body).encode() if body is not None else None, headers=headers, method=method)
            try:
                with client.open(req, timeout=12) as response:
                    return response.status, json.load(response)
            except urllib.error.HTTPError as error:
                return error.code, json.load(error)

        for _ in range(100):
            if child.poll() is not None:
                raise RuntimeError("Owned Spring exited")
            try:
                status, csrf = request("GET", "/auth/csrf")
                if status == 200:
                    break
            except (OSError, ValueError):
                pass
            time.sleep(0.3)
        else:
            raise RuntimeError("Owned Spring readiness timeout")
        email, login_password = secrets.token_hex(8) + "@example.test", secrets.token_hex(20)
        assert request("POST", "/auth/signup", {"email": email, "password": login_password, "nickname": "실제곡검증"})[0] == 201
        assert request("POST", "/auth/login", {"email": email, "password": login_password})[0] == 200
        _, csrf = request("GET", "/auth/csrf")
        cases = [("artist-and-title", "/catalog/search/tracks?q=Yellow&artist=Coldplay&limit=2"),
                 ("title-only", "/catalog/search/tracks?q=Teardrop&limit=1")]
        for case, path in cases:
            time.sleep(10.1 if case == "title-only" else 2.2)  # Client-side pacing, including the user's burst budget.
            before = db("select (select count(*) from artists)+(select count(*) from tracks)")
            status, body = request("GET", path)
            op = {"case": case, "searchHttp": status, "status": body.get("status"), "providerStatuses": body.get("providerStatuses"),
                  "getCatalogWrites": db("select (select count(*) from artists)+(select count(*) from tracks)") != before,
                  "items": len(body.get("items", [])), "retryAfterSeconds": body.get("retryAfterSeconds"),
                  "blockedReasons": [i["reason"] for i in body.get("items", []) if i.get("reason")]}
            assert status == 200 and not op["getCatalogWrites"]
            selectable = [i for i in body.get("items", []) if i.get("selectable") and i.get("candidateToken") and i.get("origin") == "EXTERNAL"]
            op["selectable"] = len(selectable)
            if selectable:
                item = selectable[0]
                time.sleep(2.2)
                resolved, saved = request("POST", "/catalog/resolve/tracks", {"candidateToken": item["candidateToken"]})
                op["resolveHttp"] = resolved
                if resolved == 200:
                    catalog_id, provider_id = str(uuid.UUID(saved["id"])), str(uuid.UUID(item["providerId"]))
                    op.update(provider=item["provider"], recordingId=provider_id, catalogId=catalog_id)
                    op["dbIdentityMatches"] = db(f"select count(*) from tracks where id='{catalog_id}' and source='MUSICBRAINZ' and external_id='{provider_id}'") == "1"
                    op["dbCreditCount"] = int(db(f"select count(*) from track_artists where track_id='{catalog_id}'"))
                    repeated, reused = request("POST", "/catalog/resolve/tracks", {"candidateToken": item["candidateToken"]})
                    op["sameUuidOnRepeat"] = repeated == 200 and reused.get("id") == catalog_id
                    op["creditsMatchResponse"] = op["dbCreditCount"] == len(saved["artists"]) and op["dbCreditCount"] > 0
                    assert op["dbIdentityMatches"] and op["sameUuidOnRepeat"] and op["creditsMatchResponse"]
                    mb_search_ok = any(p["provider"] == "MUSICBRAINZ" and p["status"] == "OK" for p in body["providerStatuses"])
                    # With two successful search providers the wire response deliberately does
                    # not expose internal provenance. Never call that a primary-search PASS.
                    primary = mb_search_ok and (case == "title-only" or len(body["providerStatuses"]) == 1)
                    if primary:
                        report["primaryRecordingFlow"] = "PASS"
                    elif not mb_search_ok:
                        report["linkedFallbackFlow"] = "PASS"
                    op["primarySearchProven"] = primary
                else:
                    op["resolveCode"] = saved.get("code")
            report["operations"].append(op)
            print(json.dumps(op, ensure_ascii=False), flush=True)
            if case == "artist-and-title" and not selectable and "CREDITS_REVIEW_REQUIRED" in op["blockedReasons"] and (body.get("retryAfterSeconds") or 0) <= 2:
                cases.insert(1, ("cached-followup", path))  # Exactly once; search caches prevent repeated provider searches.
            if report["primaryRecordingFlow"] == "PASS":
                break
        report["catalogCounts"] = json.loads(db("select json_build_object('artists',(select count(*) from artists),'tracks',(select count(*) from tracks),'userArtists',(select count(*) from user_artists),'userTracks',(select count(*) from user_tracks),'flyway',(select array_agg(version order by installed_rank) from flyway_schema_history))"))
        assert report["catalogCounts"]["userArtists"] == 0 and report["catalogCounts"]["userTracks"] == 0
        report["result"] = "PASS" if report["primaryRecordingFlow"] == "PASS" else "PARTIAL: primary Recording search not verified"
        exit_code = 0 if report["primaryRecordingFlow"] == "PASS" else 2
    except Exception as failure:
        report.update(result="FAIL", failureType=type(failure).__name__)
    finally:
        if child and child.poll() is None:
            child.terminate()
            try:
                child.wait(timeout=12)
            except sp.TimeoutExpired:
                child.kill()
                child.wait()
        if started:
            stopped = sp.run([str(pg / "pg_ctl"), "-D", str(work / "data"), "-m", "fast", "-w", "stop"], stdout=sp.DEVNULL, stderr=sp.DEVNULL)
            if stopped.returncode != 0:
                report["cleanup"] = "FAIL: owned PostgreSQL did not stop; private cluster retained"
                exit_code = 1
        if not started or stopped.returncode == 0:
            shutil.rmtree(work)
            report["cleanup"] = "Owned Spring/cluster stopped; temporary credentials removed; development services untouched"
        log = out / "real-spring.log"
        report["providerHttp"] = re.findall(r"liveCatalog provider=(\w+) operation=(\w+) cache=MISS status=(\w+) calls=(\d+) httpStatus=(\w+) failure=(\w+)", log.read_text() if log.exists() else "")
        (out / "real-recording-smoke.json").write_text(json.dumps(report, ensure_ascii=False, indent=2))
        print(report.get("result", "FAIL"), flush=True)
    return exit_code


if __name__ == "__main__":
    raise SystemExit(main())

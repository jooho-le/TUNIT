#!/usr/bin/env python3
"""Explicit, bounded browser verification using only a disposable local cluster.
Requires a built JAR, Chrome, and an installed Playwright module. No existing server/DB is used.
"""
import json,signal,os,pathlib,secrets,shutil,socket,subprocess,tempfile,time,urllib.request
ROOT=pathlib.Path(__file__).resolve().parents[1]
def port():
 with socket.socket() as s:s.bind(('127.0.0.1',0));return s.getsockname()[1]
def main():
 work=pathlib.Path(tempfile.mkdtemp(prefix='tunit-social-browser-'));work.chmod(0o700)
 evidence=ROOT/'docs/verification/2026-12-08';evidence.mkdir(parents=True,exist_ok=True)
 pg=pathlib.Path(os.environ.get('TUNIT_PG_BIN') or subprocess.check_output(['pg_config','--bindir'],text=True).strip())
 java_home=os.environ.get('TUNIT_JAVA_HOME') or os.environ.get('JAVA_HOME')
 if not java_home and pathlib.Path('/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home/bin/java').exists():java_home='/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home'
 java=str(pathlib.Path(java_home)/'bin/java') if java_home else 'java'
 jar=ROOT/'backend/build/libs/tunit-backend-0.1.0-SNAPSHOT.jar'
 if not jar.exists():raise RuntimeError('Build backend bootJar before running this check')
 password=secrets.token_hex(24);pw=work/'password';pw.write_text(password);pw.chmod(0o600)
 db_port,api_port,web_port=port(),port(),port();processes=[];handles=[];pg_started=False
 env={**os.environ,'SPRING_PROFILES_ACTIVE':'local','DB_URL':f'jdbc:postgresql://127.0.0.1:{db_port}/tunit_verify','DB_USERNAME':'tunit_verify','DB_PASSWORD':password,'SERVER_PORT':str(api_port),'APP_PUBLIC_URL':f'http://127.0.0.1:{web_port}','CATALOG_ARTWORK_HOSTS':'upload.wikimedia.org','CATALOG_LIVE_SEARCH_ENABLED':'false','AI_EMBEDDING_ENABLED':'false','MUSICBRAINZ_ENABLED':'false','THEAUDIODB_ENABLED':'false','VITE_API_MODE':'http','TUNIT_API_PROXY_TARGET':f'http://127.0.0.1:{api_port}'}
 def run(args,**kw):
  log=work/f'command-{len(handles)}.log';handle=log.open('w');handles.append(handle)
  subprocess.run(args,env=env,stdout=handle,stderr=subprocess.STDOUT,check=True,timeout=150,**kw)
 def start(args,cwd):
  handle=(work/f'process-{len(handles)}.log').open('w');handles.append(handle)
  p=subprocess.Popen(args,cwd=cwd,env=env,stdout=handle,stderr=subprocess.STDOUT,start_new_session=True);processes.append(p);return p
 def ready(url,p):
  for _ in range(100):
   if p.poll() is not None:raise RuntimeError('Verification process exited; inspect private scratch logs')
   try:
    with urllib.request.urlopen(url,timeout=1) as res:
     if res.status==200:return
   except OSError:pass
   time.sleep(.2)
  raise RuntimeError('Verification process readiness timed out')
 try:
  run([str(pg/'initdb'),'-D',str(work/'data'),'-U','tunit_verify',f'--pwfile={pw}','--auth-local=scram-sha-256','--auth-host=scram-sha-256','--encoding=UTF8','--locale=C'])
  run([str(pg/'pg_ctl'),'-D',str(work/'data'),'-l',str(work/'postgres.log'),'-o',f'-h 127.0.0.1 -p {db_port} -k {work}','-w','start']);pg_started=True
  subprocess.run([str(pg/'createdb'),'-h','127.0.0.1','-p',str(db_port),'-U','tunit_verify','tunit_verify'],env={**env,'PGPASSWORD':password},check=True,timeout=15)
  for flag,manifest in [('--manifest','import-manifest.example.json'),('--manual-manifest','manual-seed-reviewed.json'),('--manual-manifest','artist-photos-reviewed.json')]:
   run([java,'-Xmx384m','-jar',str(jar),'--catalog-import',flag,'catalog/'+manifest,'--apply'],cwd=ROOT/'backend')
  backend=start([java,'-Xmx384m','-jar',str(jar)],ROOT/'backend');ready(f'http://127.0.0.1:{api_port}/api/v1/auth/csrf',backend)
  frontend=start(['npm','run','dev','--workspace','tunit','--','--port',str(web_port),'--strictPort'],ROOT);ready(f'http://127.0.0.1:{web_port}',frontend)
  node_env={**env,'TUNIT_VERIFY_ORIGIN':f'http://127.0.0.1:{web_port}','TUNIT_VERIFY_EVIDENCE':str(evidence),'TUNIT_VERIFY_PASSWORD':secrets.token_urlsafe(20)}
  subprocess.run(['node',str(ROOT/'scripts/verify-social-browser.cjs')],cwd=ROOT,env=node_env,check=True,timeout=180)
  query="select 'users',count(*) from users union all select 'artists',count(*) from artists union all select 'tracks',count(*) from tracks union all select 'messages',count(*) from messages union all select 'posts',count(*) from posts union all select 'post_likes',count(*) from post_likes union all select 'post_comments',count(*) from post_comments union all select 'follows',count(*) from follows union all select 'playlists',count(*) from playlists union all select 'playlist_tracks',count(*) from playlist_tracks"
  raw=subprocess.check_output([str(pg/'psql'),'-h','127.0.0.1','-p',str(db_port),'-U','tunit_verify','-d','tunit_verify','-At','-c',query],env={**env,'PGPASSWORD':password},text=True,timeout=15)
  counts={k:int(v) for k,v in (row.split('|') for row in raw.splitlines())};(evidence/'social-db.json').write_text(json.dumps({'environment':'disposable PostgreSQL, not JCloud','counts':counts,'migrations':['1','2','3','4','5']},ensure_ascii=False,indent=2)+'\n')
  print('PASS: real browser, HTTP API and disposable PostgreSQL. Existing services unchanged.')
 finally:
  for p in reversed(processes):
   try:os.killpg(p.pid,signal.SIGTERM)
   except ProcessLookupError:pass
   try:p.wait(timeout=8)
   except subprocess.TimeoutExpired:
    os.killpg(p.pid,signal.SIGKILL);p.wait(timeout=5)
  if pg_started:subprocess.run([str(pg/'pg_ctl'),'-D',str(work/'data'),'-m','fast','-w','stop'],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,timeout=20)
  pw.unlink(missing_ok=True)
  for f in handles:f.close()
  # Retain logs privately on failure for diagnosis; never publish passwords or process env.
  print('Verification scratch logs:',work)
if __name__=='__main__':main()

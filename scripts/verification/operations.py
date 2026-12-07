#!/usr/bin/env python3
"""Opt-in isolated PostgreSQL + real Spring/Vite verification. Never uses the existing DB_URL.
Provider transport is a TEST-classpath fixture; no external provider requests are sent.
"""
import argparse, concurrent.futures, contextlib, http.cookiejar, json, math, os, pathlib, secrets, shutil, socket, statistics, subprocess, tempfile, threading, time, urllib.error, urllib.request, uuid
ROOT = pathlib.Path(__file__).resolve().parents[2]

class Client:
    def __init__(self, base):
        self.base, self.csrf = base, None
        self.opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
    def call(self, path, method='GET', body=None, expected=200, headers=None):
        headers = dict(headers or {})
        if method not in ('GET', 'HEAD', 'OPTIONS'):
            if self.csrf is None: self.csrf = self.call('/auth/csrf')
            headers[self.csrf['headerName']] = self.csrf['token']
        data = None if body is None else json.dumps(body).encode()
        if data is not None: headers['Content-Type'] = 'application/json'
        request = urllib.request.Request(self.base + path, data=data, method=method, headers=headers)
        try: response = self.opener.open(request, timeout=15)
        except urllib.error.HTTPError as error: response = error
        raw = response.read()
        if response.status != expected: raise AssertionError(f'{method} {path.split("?")[0]} expected {expected}, got {response.status}')
        value = json.loads(raw) if raw else None
        if path in ('/auth/login', '/auth/logout', '/auth/signup'): self.csrf = None
        return value

def free_port():
    with socket.socket() as connection:
        connection.bind(('127.0.0.1', 0)); return connection.getsockname()[1]

def wait_ready(url, process):
    for _ in range(300):
        if process.poll() is not None: raise RuntimeError('Verification process exited before readiness')
        try:
            with urllib.request.urlopen(url, timeout=1) as response:
                if response.status == 200: return
        except (urllib.error.URLError, TimeoutError, ConnectionError): pass
        time.sleep(.2)
    raise RuntimeError('Verification readiness timeout')

def percentile(values, quantile):
    return sorted(values)[max(0, math.ceil(len(values)*quantile)-1)] if values else None

def performance(clients, taste, jdbc_stats, pid, directory, pool_stats, concurrencies=(1,5,10)):
    stages=[]
    for concurrency in concurrencies:
        samples={}; failures=[]; cpu=[]; pool=[]; stop=threading.Event(); lock=threading.Lock()
        def monitor():
            while not stop.wait(1):
                row=subprocess.check_output(['ps','-p',str(pid),'-o','%cpu=,rss='],text=True).split()
                if row: cpu.append({'cpuPercent':float(row[0]),'rssKiB':int(row[1])})
                pool.append(pool_stats())
        def worker(index, until, record):
            sender,receiver=clients[index]
            def run(name, callback):
                started=time.monotonic()
                try: result=callback()
                except Exception as error:
                    if record:
                        with lock: failures.append({'scenario':name,'type':type(error).__name__})
                    return None
                if record:
                    with lock: samples.setdefault(name,[]).append((time.monotonic()-started)*1000)
                return result
            while time.monotonic()<until:
                run('catalog',lambda:sender.call('/catalog/tracks?page=0&size=20'))
                run('profile',lambda:sender.call('/me/profile'))
                run('recommendation',lambda:sender.call('/matches?page=0&size=10'))
                run('taste',lambda:sender.call('/me/taste','PUT',taste))
                request=run('interest',lambda:sender.call('/interests','POST',{'recipientId':receiver.user_id},201))
                if request:
                    result=run('accept',lambda:receiver.call('/interests/'+request['id']+'/accept','POST'))
                    if result and result.get('connectionId'): run('disconnect',lambda:sender.call('/connections/'+result['connectionId'],'DELETE',expected=204))
                time.sleep(.04)
        def phase(seconds, record):
            until=time.monotonic()+seconds
            with concurrent.futures.ThreadPoolExecutor(max_workers=concurrency) as executor:
                list(executor.map(lambda i:worker(i,until,record),range(concurrency)))
        phase(10,False)
        before=jdbc_stats(); thread=threading.Thread(target=monitor,daemon=True);thread.start()
        started=time.monotonic();phase(60,True)
        # Only extend the same phase when one or more normal scenarios lack 100 samples.
        if any(len(v)<100 for v in samples.values()): phase(60,True)
        elapsed=time.monotonic()-started;stop.set();thread.join(timeout=2)
        after=jdbc_stats(); metrics={}
        for name,values in samples.items():
            limit=500 if name in ('catalog','profile') else 1000
            metrics[name]={'count':len(values),'p50Ms':round(percentile(values,.5),2),'p95Ms':round(percentile(values,.95),2),'p99Ms':round(percentile(values,.99),2),'p99ReferenceOnly':len(values)<1000,'limitMs':limit,'pass':len(values)>=100 and percentile(values,.95)<=limit}
        count=sum(len(v) for v in samples.values())
        rate=len(failures)/max(1,count+len(failures))
        stage={'concurrency':concurrency,'warmupSeconds':10,'measurementSeconds':round(elapsed,2),'scenarios':metrics,'unexpectedErrors':len(failures),'unexpectedErrorRate':rate,'maxCpuPercent':max((c['cpuPercent'] for c in cpu),default=None),'maxRssKiB':max((c['rssKiB'] for c in cpu),default=None),'postgresStatements':max(0,after-before),'configuredPoolMaximum':10,'failures':failures[:20]}
        stage['postgresPoolSamples']=len(pool)
        stage['postgresJdbcConnectionsPeak']=max((entry[0] for entry in pool),default=None)
        stage['postgresJdbcActivePeak']=max((entry[1] for entry in pool),default=None)
        stage['pass']=len(metrics)==7 and all(m['pass'] for m in metrics.values()) and rate<=.01 and bool(pool)
        stages.append(stage)
        (directory/'performance.json').write_text(json.dumps(stages,indent=2)+'\n')
        print(f"PERFORMANCE concurrency={concurrency} pass={stage['pass']} requests={count}",flush=True)
    return stages

def live_metrics(clients, stats_file, output):
    rows=[];cold=[];hits=[]
    def counts():return json.loads(stats_file.read_text()) if stats_file.exists() else {}
    def measure(client,path):
        started=time.monotonic();result=client.call(path);return result,(time.monotonic()-started)*1000
    # Existing egress1.1s and per-user6/min remain unchanged. Twenty test sessions are used in rotation.
    for i in range(100):
        time.sleep(1.2)
        client=clients[(i//2)%10][i%2];path='/catalog/search/artists?q=fixture-normal-'+str(i)+'&limit=1'
        before=counts().get('normal',0);body,elapsed=measure(client,path)
        assert body['status']=='COMPLETE' and counts().get('normal',0)==before+1
        cold.append(elapsed);body,elapsed=measure(client,path);assert body['status']=='COMPLETE' and counts().get('normal',0)==before+1;hits.append(elapsed)
        if (i+1)%25==0:print(f'LIVE normal miss/hit samples={i+1}',flush=True)
    for name,data in [('normalCacheMiss',cold),('positiveCacheHit',hits)]:rows.append({'scenario':name,'samples':len(data),'p95Ms':round(percentile(data,.95),2),'result':'PASS' if len(data)>=100 and percentile(data,.95)<=6500 else 'FAIL'})
    time.sleep(1.2);limited,elapsed=measure(clients[9][1],'/catalog/search/tracks?q=throttled-fixture&limit=1');assert limited['externalStatus']=='RATE_LIMITED'
    before=counts();rate=[]
    for _ in range(100):
        response,ms=measure(clients[9][1],'/catalog/search/tracks?q=throttled-fixture&limit=1');assert response['externalStatus']=='RATE_LIMITED';rate.append(ms)
    assert counts()==before
    rows.append({'scenario':'rateLimitCacheHit','samples':100,'p95Ms':round(percentile(rate,.95),2),'result':'PASS','actualProviderCallsDuringHits':0})
    time.sleep(2.2);timeouts=[]
    for i in range(4):
        response,ms=measure(clients[7+i//2][i%2],'/catalog/search/tracks?q=timeout-fixture-'+str(i)+'&limit=1');assert response['externalStatus']=='UNAVAILABLE';timeouts.append(ms)
    rows.append({'scenario':'uncachedTimeout','samples':counts().get('timeout',0),'maxObservedMs':round(max(timeouts),2),'referenceP95Ms':round(percentile(timeouts,.95),2),'result':'BLOCKED','reason':'Independent timeout samples below 100. Preserve real circuit breaker/quotas; no statistical p95 pass claimed.'})
    time.sleep(31) # Respect the circuit rather than resetting it to manufacture timeout samples.
    response,elapsed=measure(clients[6][0],'/catalog/search/tracks?q=unavailable-fixture&limit=1');assert response['externalStatus']=='UNAVAILABLE'
    before=counts();unavailable=[]
    for _ in range(100):
        response,ms=measure(clients[6][0],'/catalog/search/tracks?q=unavailable-fixture&limit=1');assert response['externalStatus']=='UNAVAILABLE';unavailable.append(ms)
    assert counts()==before
    rows.append({'scenario':'unavailableNegativeCacheHit','samples':100,'coldResponseMs':round(elapsed,2),'p95Ms':round(percentile(unavailable,.95),2),'result':'PASS','actualProviderCallsDuringHits':0})
    (output/'live-performance.json').write_text(json.dumps({'fixtureOnly':True,'measurements':rows,'transportCalls':counts()},indent=2)+'\n')
    return rows

def main():
    parser=argparse.ArgumentParser();parser.add_argument('--performance',action='store_true');parser.add_argument('--performance-concurrency',type=int,choices=[1,5,10],help='Optional single-stage resource follow-up; default is all three stages');parser.add_argument('--browser',action='store_true');parser.add_argument('--live-metrics',action='store_true');parser.add_argument('--output',default='.preview/codex-seven-2026-12-05/http');args=parser.parse_args()
    output=(ROOT/args.output).resolve();output.mkdir(parents=True,exist_ok=True);output.chmod(0o700)
    assert output.is_relative_to(ROOT/'.preview'), 'Verification artifacts must stay under .preview/'
    pg_bin=pathlib.Path(os.environ.get('TUNIT_PG_BIN') or subprocess.check_output(['pg_config','--bindir'],text=True).strip())
    java=os.environ.get('TUNIT_JAVA_HOME','/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home')
    env=os.environ.copy();env['JAVA_HOME']=java
    for key in list(env):
        if key.startswith(('DB_','TUNIT_TEST_DB_')): env.pop(key)
    processes=[];report={'source':'isolated real PostgreSQL + Spring HTTP + Vite; outbound transport fixture only','checks':{},'performance':[],'blocked':[]};pg_started=False
    with tempfile.TemporaryDirectory(prefix='tunit-http-') as temporary:
        work=pathlib.Path(temporary);work.chmod(0o700);pg_port,spring_port,vite_port=free_port(),free_port(),free_port()
        password=secrets.token_hex(24);(work/'password').write_text(password+'\n');(work/'password').chmod(0o600)
        pg_env={**env,'PGPASSWORD':password}
        def command(values,log):
            with open(output/log,'w') as stream: subprocess.run(values,env=env,cwd=ROOT,stdout=stream,stderr=subprocess.STDOUT,check=True)
        def sql(statement):
            return subprocess.check_output([str(pg_bin/'psql'),'-X','-qAt','-h','127.0.0.1','-p',str(pg_port),'-U','tunit_verify','-d','tunit_verify','-v','ON_ERROR_STOP=1'],input=statement,text=True,env=pg_env)
        def spawn(values,child_env,log,cwd=ROOT):
            stream=open(output/log,'w');process=subprocess.Popen(values,cwd=cwd,env=child_env,stdout=stream,stderr=subprocess.STDOUT,start_new_session=True,umask=0o027);stream.close();processes.append(process);return process
        try:
            command([str(pg_bin/'initdb'),'-D',str(work/'data'),'--username=tunit_verify','--pwfile='+str(work/'password'),'--auth-local=scram-sha-256','--auth-host=scram-sha-256','--encoding=UTF8','--locale=C'],'initdb.log')
            command([str(pg_bin/'pg_ctl'),'-D',str(work/'data'),'-l',str(output/'postgres.log'),'-o',f'-h 127.0.0.1 -p {pg_port} -k {work} -c shared_preload_libraries=pg_stat_statements','-w','start'],'pg-start.log');pg_started=True
            subprocess.run([str(pg_bin/'createdb'),'-h','127.0.0.1','-p',str(pg_port),'-U','tunit_verify','tunit_verify'],env=pg_env,check=True)
            command([str(ROOT/'backend/gradlew'),'-p',str(ROOT/'backend'),'--no-daemon','--console=plain','testClasses','verificationClasspath'],'build.log')
            classpath=(ROOT/'backend/build/verification-classpath.txt').read_text()
            fixture_env={**env,'DB_URL':f'jdbc:postgresql://127.0.0.1:{pg_port}/tunit_verify','DB_USERNAME':'tunit_verify','DB_PASSWORD':password,'SERVER_PORT':str(spring_port),'APP_PUBLIC_URL':f'http://127.0.0.1:{vite_port}','SPRING_PROFILES_ACTIVE':'local,verification','TUNIT_HTTP_VERIFICATION':'1','TUNIT_VERIFICATION_PID_FILE':str(work/'pid'),'TUNIT_VERIFICATION_TRANSPORT_STATS':str(work/'transport-stats.json'),'TUNIT_PROVIDER_BUDGET_DIRECTORY':str(work/'provider-budget'),'CATALOG_LIVE_SEARCH_ENABLED':'true','CATALOG_LIVE_MUSICBRAINZ_ENABLED':'true','CATALOG_LIVE_THEAUDIODB_ENABLED':'true','MUSICBRAINZ_USER_AGENT':'TUNIT/verification (https://github.com/jooho-le/TUNIT)','THEAUDIODB_USER_AGENT':'TUNIT/verification (https://github.com/jooho-le/TUNIT)','AI_EMBEDDING_ENABLED':'false','SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE':'10'}
            spring=spawn([str(pathlib.Path(java)/'bin/java'),'-cp',classpath,'com.tunit.verification.VerificationApplication','--spring.main.banner-mode=off'],fixture_env,'spring.log')
            base=f'http://127.0.0.1:{spring_port}/api/v1';wait_ready(base+'/auth/csrf',spring)
            fixture_env.update({'VITE_API_MODE':'http','VITE_API_BASE_URL':'/api/v1','TUNIT_API_PROXY_TARGET':f'http://127.0.0.1:{spring_port}'})
            vite=spawn(['node',str(ROOT/'node_modules/vite/bin/vite.js'),'--host','127.0.0.1','--port',str(vite_port),'--strictPort'],fixture_env,'vite.log',ROOT/'frontend')
            wait_ready(f'http://127.0.0.1:{vite_port}/',vite)
            sql('CREATE EXTENSION IF NOT EXISTS pg_stat_statements;')
            artists=[str(uuid.uuid4()) for _ in range(63)];tracks=[str(uuid.uuid4()) for _ in range(63)];tags=[str(uuid.uuid4()),str(uuid.uuid4())]
            statements=[]
            for i,a in enumerate(artists):statements.append(f"INSERT INTO artists(id,name,source) VALUES('{a}','검증 Artist {i:03d}','VERIFICATION');")
            for i,t in enumerate(tracks):
                statements.append(f"INSERT INTO tracks(id,title,source) VALUES('{t}','검증 Song {i:03d}','VERIFICATION');")
                statements.append(f"INSERT INTO track_artists(track_id,artist_id,artist_role) VALUES('{t}','{artists[i]}','PRIMARY');")
            statements.extend([f"INSERT INTO taste_tags(id,name,type) VALUES('{tags[0]}','검증 장르','GENRE'),('{tags[1]}','검증 무드','MOOD');",f"INSERT INTO artist_genres(artist_id,tag_id) SELECT id,'{tags[0]}' FROM artists;",f"INSERT INTO track_genres(track_id,tag_id) SELECT id,'{tags[0]}' FROM tracks;"])
            sql('\n'.join(statements));taste={'artistIds':artists[:5],'trackIds':tracks[:10],'tagIds':tags}
            fixture_password='Verification-'+secrets.token_hex(12)
            def account(index):
                client=Client(base);email=f'verify-{index}@example.test';client.call('/auth/signup','POST',{'email':email,'nickname':f'검증 사용자 {index}','password':fixture_password},201);user=client.call('/auth/login','POST',{'email':email,'password':fixture_password});client.user_id=user['id'];client.call('/me/taste','PUT',taste);client.call('/me/profile/settings','PATCH',{'isPublic':True,'comparisonConsent':True});return client
            clients=[(account(i*2),account(i*2+1)) for i in range(10)];client=clients[0][0]
            pages=[client.call(f'/catalog/artists?q=&page={i}&size=20') for i in range(4)]
            ids=[a['id'] for page in pages for a in page['items']];assert len(ids)==len(set(ids))==63
            for length in (0,1,2,100,101,255): client.call('/catalog/artists?q='+urllib.parse.quote('가'*length))
            client.call('/catalog/artists?q='+('a'*256),expected=400);client.call('/catalog/tracks?page=2147483647&size=50',expected=400)
            assert client.call('/catalog/tracks?q='+urllib.parse.quote('%_'))['totalElements']==0
            assert client.call('/me/taste')['tasteStatus']=='COMPLETE'
            assert sql("SELECT string_agg(version,',' ORDER BY installed_rank) FROM flyway_schema_history WHERE success;").strip()=='1,2,3,4,5'
            report['checks']['migrations-pagination-unicode-save']='PASS'
            before=sql('SELECT count(*) FROM artists;')
            external=client.call('/catalog/search/artists?q=remote-verification');token=next(i['candidateToken'] for i in external['items'] if i['selectable'] and i['origin']=='EXTERNAL')
            assert sql('SELECT count(*) FROM artists;')==before
            time.sleep(1.2);resolved=client.call('/catalog/resolve/artists','POST',{'candidateToken':token})
            repeated=client.call('/catalog/resolve/artists','POST',{'candidateToken':token});assert resolved['id']==repeated['id']
            assert int(sql('SELECT count(*) FROM artists;'))==int(before)+1
            report['checks']['fixture-search-get-no-write-resolve-uuid-idempotence']='PASS'
            # A new user has an independent quota; the shared provider budget still applies.
            time.sleep(1.2);song_search=clients[1][0].call('/catalog/search/tracks?q=remote-recording');song_token=next(i['candidateToken'] for i in song_search['items'] if i['selectable'] and i['origin']=='EXTERNAL')
            time.sleep(1.2);song=clients[1][0].call('/catalog/resolve/tracks','POST',{'candidateToken':song_token})
            new_taste={**taste,'artistIds':[resolved['id']]+artists[1:5],'trackIds':[song['id']]+tracks[1:10]}
            client.call('/me/taste','PUT',new_taste);saved=client.call('/me/taste');assert saved['tasteStatus']=='COMPLETE' and song['id'] in saved['trackIds'];client.call('/me/taste','PUT',taste)
            report['checks']['fixture-recording-resolve-preference-put']='PASS'
            if args.live_metrics:
                report['livePerformance']=live_metrics(clients,work/'transport-stats.json',output)
            if args.performance:
                stats=lambda:int(sql('SELECT coalesce(sum(calls),0)::bigint FROM pg_stat_statements;'))
                pool_stats=lambda:tuple(map(int,sql("SELECT count(*),count(*) FILTER (WHERE state='active') FROM pg_stat_activity WHERE datname=current_database() AND application_name='PostgreSQL JDBC Driver';").split('|')))
                stages=(args.performance_concurrency,) if args.performance_concurrency else (1,5,10)
                report['performance']=performance(clients,taste,stats,int((work/'pid').read_text()),output,pool_stats,stages)
            if args.browser:
                input_data={'origin':f'http://127.0.0.1:{vite_port}','email':'verify-0@example.test','password':fixture_password,'peerEmail':'verify-1@example.test','peerId':clients[0][1].user_id}
                config=work/'browser.json';config.write_text(json.dumps(input_data));config.chmod(0o600)
                command(['node',str(ROOT/'scripts/verification/browser.mjs'),str(config),str(output)],'browser-command.log')
                report['browser']=json.loads((output/'browser.json').read_text())
            report['integrity']={'duplicateConnections':int(sql('SELECT count(*) FROM (SELECT user_a_id,user_b_id FROM connections GROUP BY 1,2 HAVING count(*)>1) x;')),'partialComplete':int(sql("SELECT count(*) FROM taste_profiles p WHERE status='COMPLETE' AND ((SELECT count(*) FROM user_artists a WHERE a.user_id=p.user_id)<>5 OR (SELECT count(*) FROM user_tracks t WHERE t.user_id=p.user_id)<>10);"))}
            assert not any(report['integrity'].values())
            for log in ('spring.log','vite.log'):
                contents=(output/log).read_text();assert password not in contents and fixture_password not in contents, 'Test secret appeared in process log'
            report['checks']['test-secret-process-log-scan']='PASS'
            # Inspect Vite's actual served module (including its public env injection), not just source files.
            module=urllib.request.urlopen(f'http://127.0.0.1:{vite_port}/src/api/client.ts',timeout=5).read().decode()
            assert password not in module and fixture_password not in module and 'TUNIT_API_PROXY_TARGET' not in module
            for artifact in (ROOT/'frontend/dist').rglob('*.js'):
                contents=artifact.read_text();assert password not in contents and fixture_password not in contents
                assert 'PRIVATE_SQL_PASSWORD_STACK' not in contents and 'TUNIT_API_PROXY_TARGET' not in contents
            report['checks']['served-module-build-secret-scan']='PASS'
            report['success']=all(stage['pass'] for stage in report['performance'])
        except Exception as error:
            report['success']=False;report['failure']=type(error).__name__+': '+str(error)
            print(report['failure'],flush=True)
        finally:
            for process in reversed(processes):
                if process.poll() is None:
                    process.terminate()
                    try:process.wait(timeout=15)
                    except subprocess.TimeoutExpired:process.kill();process.wait()
            if pg_started:
                subprocess.run([str(pg_bin/'pg_ctl'),'-D',str(work/'data'),'-m','fast','-w','stop'],env=env,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,check=True)
            report['testProcessesStopped']=True
            (output/'report.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n')
    print(json.dumps({'success':report.get('success'),'checks':report['checks'],'failure':report.get('failure'),'report':str(output/'report.json')},ensure_ascii=False),flush=True)
    return 0 if report.get('success') else 1
if __name__=='__main__':raise SystemExit(main())

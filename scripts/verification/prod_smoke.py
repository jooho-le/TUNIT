#!/usr/bin/env python3
"""Production-profile JAR checks in a disposable authenticated PostgreSQL cluster, loopback only."""
import http.cookies,json,os,pathlib,secrets,socket,subprocess,tempfile,time,urllib.error,urllib.request
from operations import ROOT,free_port,wait_ready

def main():
 out=ROOT/'.preview/codex-seven-2026-12-05/prod';out.mkdir(parents=True,exist_ok=True);out.chmod(0o700)
 pg=pathlib.Path(subprocess.check_output(['pg_config','--bindir'],text=True).strip());java=pathlib.Path(os.getenv('TUNIT_JAVA_HOME','/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home'))/'bin/java'
 env=os.environ.copy();env['JAVA_HOME']=str(java.parent.parent)
 for key in list(env):
  if key.startswith(('DB_','TUNIT_TEST_DB_')):env.pop(key)
 report={'checks':{},'blocked':['Actual JCloud/TLS/systemd installation and nginx runtime unavailable; not deployed.']};process=None;started=False
 with tempfile.TemporaryDirectory(prefix='tunit-prod-check-') as temp:
  work=pathlib.Path(temp);password=secrets.token_hex(24);pw=work/'password';pw.write_text(password);pw.chmod(0o600);port=free_port();http_port=free_port()
  pg_env={**env,'PGPASSWORD':password}
  def run(cmd,filename,**kwargs):
   with open(out/filename,'w') as log:return subprocess.run(cmd,env=kwargs.pop('env',env),stdout=log,stderr=subprocess.STDOUT,umask=0o027,**kwargs)
  try:
   run([str(pg/'initdb'),'-D',str(work/'data'),'--username=tunit_prod_check','--pwfile='+str(pw),'--auth-local=scram-sha-256','--auth-host=scram-sha-256','--encoding=UTF8','--locale=C'],'init.log',check=True)
   run([str(pg/'pg_ctl'),'-D',str(work/'data'),'-l',str(out/'pg.log'),'-o',f'-h 127.0.0.1 -p {port} -k {work}','-w','start'],'start.log',check=True);started=True
   subprocess.run([str(pg/'createdb'),'-h','127.0.0.1','-p',str(port),'-U','tunit_prod_check','tunit_prod_check'],env=pg_env,check=True)
   jar=next((ROOT/'backend/build/libs').glob('*SNAPSHOT.jar'));logdir=out/('logs-'+secrets.token_hex(4));logdir.mkdir(exist_ok=True);logdir.chmod(0o750)
   prod={**env,'SPRING_PROFILES_ACTIVE':'prod','SERVER_PORT':str(http_port),'APP_PUBLIC_URL':'https://verification.example.test','SESSION_COOKIE_SECURE':'true','DB_URL':f'jdbc:postgresql://127.0.0.1:{port}/tunit_prod_check','DB_USERNAME':'tunit_prod_check','DB_PASSWORD':password,'TUNIT_LOG_DIRECTORY':str(logdir),'CATALOG_LIVE_SEARCH_ENABLED':'false','MUSICBRAINZ_ENABLED':'false','THEAUDIODB_ENABLED':'false','THEAUDIODB_METADATA_ENABLED':'false','AI_EMBEDDING_ENABLED':'false'}
   invalid={**prod};invalid.pop('DB_URL')
   result=run([str(java),'-jar',str(jar),'--spring.main.banner-mode=off'],'missing-env.log',env=invalid,timeout=30)
   assert result.returncode!=0;assert password not in (out/'missing-env.log').read_text();report['checks']['missing-env-safe-failure']='PASS'
   wrong={**prod,'DB_PASSWORD':'WRONG_TEST_PASSWORD_CANARY'}
   result=run([str(java),'-jar',str(jar),'--spring.main.banner-mode=off','--spring.datasource.hikari.connection-timeout=1000','--spring.datasource.hikari.initialization-fail-timeout=1000'],'wrong-password.log',env=wrong,timeout=30)
   assert result.returncode!=0 and 'WRONG_TEST_PASSWORD_CANARY' not in (out/'wrong-password.log').read_text();report['checks']['db-authentication-safe-failure']='PASS'
   with open(out/'console.log','w') as log:process=subprocess.Popen([str(java),'-jar',str(jar),'--spring.main.banner-mode=off'],env=prod,stdout=log,stderr=subprocess.STDOUT,umask=0o027)
   base=f'http://127.0.0.1:{http_port}/api/v1';wait_ready(base+'/auth/csrf',process)
   response=urllib.request.urlopen(base+'/auth/csrf');cookie=response.headers.get('Set-Cookie');token=json.load(response);assert 'Secure' in cookie and 'HttpOnly' in cookie and 'SameSite=Lax' in cookie
   parsed=http.cookies.SimpleCookie();parsed.load(cookie);cookie_header='JSESSIONID='+parsed['JSESSIONID'].value
   secret='PRIVATE_LOG_CANARY_'+secrets.token_hex(8)
   for path,method,expected,body,headers in [('/auth/me?private='+secret,'GET',401,None,{'Cookie':secret}),('/me/taste','DELETE',403,None,{}),('/auth/signup','POST',400,{'email':'invalid','nickname':'x','password':secret},{'Cookie':cookie_header,token['headerName']:token['token']})]:
    req=urllib.request.Request(base+path,method=method,data=json.dumps(body).encode() if body else None,headers={**headers,'Content-Type':'application/json','X-Request-Id':secret})
    try:res=urllib.request.urlopen(req)
    except urllib.error.HTTPError as error:res=error
    assert res.status==expected;assert res.headers.get('Access-Control-Allow-Origin') is None;assert secret not in res.headers.get('X-Request-Id','')
   time.sleep(.5);log=logdir/'application.log';contents=log.read_text();assert secret not in contents and password not in contents and parsed['JSESSIONID'].value not in contents
   assert 'status=401' in contents and 'status=403' in contents and 'status=400' in contents;assert (log.stat().st_mode&0o777)==0o640;assert (logdir.stat().st_mode&0o777)==0o750
   report['checks']['secure-cookie-safe-request-id-private-rolling-log-mode']='PASS';report['success']=True
  except Exception as error:report['success']=False;report['failure']=type(error).__name__+': '+str(error)
  finally:
   if process is not None and process.poll() is None:
    process.terminate()
    try:process.wait(timeout=15)
    except subprocess.TimeoutExpired:process.kill();process.wait()
   if started:run([str(pg/'pg_ctl'),'-D',str(work/'data'),'-m','fast','-w','stop'],'stop.log',check=True)
   report['testProcessesStopped']=True;(out/'report.json').write_text(json.dumps(report,indent=2)+'\n')
 print(json.dumps(report));return 0 if report.get('success') else 1
if __name__=='__main__':raise SystemExit(main())

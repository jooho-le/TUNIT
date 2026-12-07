#!/usr/bin/env python3
"""Explicit assessment deployment; never rewrites prod env, DB, service or release links."""
import argparse,datetime,hashlib,json,os,pathlib,pwd,re,secrets,shlex,shutil,subprocess,time,urllib.request,zipfile
ROOT=pathlib.Path('/srv/tunit/assessment')
ENV=pathlib.Path('/etc/tunit/assessment.env')
ORIGIN='http://s.jedutools.io:23107'
def run(args,**kw):return subprocess.run(list(map(str,args)),check=True,**kw)
def scalar(sql,database='postgres'):
 return subprocess.check_output(['runuser','-u','postgres','--','psql','-X','-At','-d',database,'-c',sql],text=True).strip()
def atomic_secret(path,content):
 tmp=path.with_suffix(path.suffix+'.next')
 with tmp.open('x') as out:out.write(content)
 tmp.chmod(0o600);os.replace(tmp,path)
def main():
 os.umask(0o027)
 p=argparse.ArgumentParser();p.add_argument('--source',required=True,type=pathlib.Path);p.add_argument('--release',required=True);p.add_argument('--expires-at',required=True);a=p.parse_args()
 assert os.geteuid()==0 and re.fullmatch(r'[A-Za-z0-9_-]{8,80}',a.release)
 source=a.source.resolve(strict=True);assert source.is_relative_to(pathlib.Path('/home/ubuntu/tunit-deploy/staging'))
 expiry=datetime.datetime.fromisoformat(a.expires_at.replace('Z','+00:00'));now=datetime.datetime.now(datetime.timezone.utc)
 assert expiry.tzinfo and now<expiry<=now+datetime.timedelta(days=31)
 jar=source/'backend/build/libs/tunit-backend-0.1.0-SNAPSHOT.jar';dist=source/'frontend/dist'
 with zipfile.ZipFile(jar) as z:assert 'BOOT-INF/classes/application-assessment-http.yml' in z.namelist()
 build=json.loads((dist/'assessment-build.json').read_text());assert build=={'origin':ORIGIN,'expiresAt':a.expires_at,'mode':'assessment-http'}
 prod_env=pathlib.Path('/etc/tunit/tunit.env');prod_digest=hashlib.sha256(prod_env.read_bytes()).hexdigest()
 production_release=str(pathlib.Path('/srv/tunit/current').resolve())
 if subprocess.run(['id','-u','tunit-assessment'],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL).returncode:
  run(['useradd','--system','--user-group','--home-dir','/var/lib/tunit-assessment','--shell','/usr/sbin/nologin','tunit-assessment'])
 user=pwd.getpwnam('tunit-assessment')
 for directory,mode,owned in [(ROOT,0o755,False),(ROOT/'releases',0o755,False),(pathlib.Path('/var/lib/tunit-assessment'),0o700,True),(pathlib.Path('/var/log/tunit-assessment'),0o750,True),(pathlib.Path('/var/backups/tunit-assessment'),0o700,False)]:
  directory.mkdir(parents=True,exist_ok=True);directory.chmod(mode)
  if owned:os.chown(directory,user.pw_uid,user.pw_gid)
 settings={}
 if ENV.exists():
  assert ENV.stat().st_uid==0 and ENV.stat().st_mode&0o777==0o600
  for line in ENV.read_text().splitlines():
   key,sep,value=line.partition('=')
   if sep:settings[key]=shlex.split(value)[0] if value else ''
  assert settings['DB_URL']=='jdbc:postgresql://127.0.0.1:5432/tunit_assessment' and settings['DB_USERNAME']=='tunit_assessment'
 else:
  assert scalar("select count(*) from pg_roles where rolname='tunit_assessment'")=='0','Existing unowned role needs review; no password reset'
  assert scalar("select count(*) from pg_database where datname='tunit_assessment'")=='0','Existing DB needs review'
  password=secrets.token_hex(32)
  sql="CREATE ROLE tunit_assessment LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION PASSWORD '"+password+"';"
  run(['runuser','-u','postgres','--','psql','-X','-v','ON_ERROR_STOP=1'],input=sql,text=True,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
  run(['runuser','-u','postgres','--','createdb','--owner=tunit_assessment','tunit_assessment'])
  scalar('REVOKE ALL ON DATABASE tunit_assessment FROM PUBLIC')
  settings={'DB_URL':'jdbc:postgresql://127.0.0.1:5432/tunit_assessment','DB_USERNAME':'tunit_assessment','DB_PASSWORD':password}
 settings.update(SPRING_PROFILES_ACTIVE='assessment-http',SESSION_COOKIE_SECURE='false',APP_PUBLIC_URL=ORIGIN,ASSESSMENT_HTTP_ENABLED='true',ASSESSMENT_HTTP_EXPIRES_AT=a.expires_at,SERVER_PORT='8081',TUNIT_LOG_DIRECTORY='/var/log/tunit-assessment',CATALOG_ARTWORK_HOSTS='upload.wikimedia.org',CATALOG_LIVE_SEARCH_ENABLED='false',AI_EMBEDDING_ENABLED='false')
 stamp=datetime.datetime.now(datetime.timezone.utc).strftime('%Y%m%dT%H%M%S')
 backups=pathlib.Path('/etc/tunit/backups');backups.mkdir(mode=0o700,exist_ok=True)
 if ENV.exists():shutil.copy2(ENV,backups/('assessment-env-'+stamp))
 atomic_secret(ENV,''.join(k+'='+shlex.quote(v)+'\n' for k,v in settings.items()))
 release=ROOT/'releases'/a.release;release.mkdir();(release/'backend').mkdir();(release/'frontend').mkdir()
 for directory in [release,release/'backend',release/'frontend']:directory.chmod(0o755)
 shutil.copy2(jar,release/'backend/tunit.jar');(release/'backend/tunit.jar').chmod(0o644)
 shutil.copytree(source/'backend/catalog',release/'backend/catalog');shutil.copytree(dist,release/'frontend/dist');shutil.copytree(source/'deploy/jcloud/assessment',release/'ops')
 backup=pathlib.Path('/var/backups/tunit-assessment')/('before-'+a.release+'.dump')
 with backup.open('xb') as out:run(['runuser','-u','postgres','--','pg_dump','-Fc','-d','tunit_assessment'],stdout=out)
 backup.chmod(0o600)
 reports={}
 def seed(option,file,apply):
  proc=subprocess.run(['runuser','-u','tunit-assessment','--preserve-environment','--','java','-Xmx384m','-jar',str(release/'backend/tunit.jar'),'--catalog-import',option,str(release/'backend/catalog'/file),'--apply' if apply else '--dry-run'],env={**os.environ,**settings},cwd=release/'backend',capture_output=True,text=True,umask=0o027,timeout=120)
  if proc.returncode:raise RuntimeError('Catalog CLI failed; raw output withheld')
  report=json.loads(proc.stdout.strip());assert report.get('reviewCount',0)==0;return report
 reports['migrate']=seed('--manifest','import-manifest.example.json',True)
 for kind,file in [('metadata','manual-seed-reviewed.json'),('photos','artist-photos-reviewed.json')]:
  reports[kind+'Dry']=seed('--manual-manifest',file,False);reports[kind+'Apply']=seed('--manual-manifest',file,True);repeat=seed('--manual-manifest',file,True)
  assert repeat['inserts']==0 and repeat['updates']==0;reports[kind+'Repeat']=repeat
 previous=str((ROOT/'current').resolve()) if (ROOT/'current').is_symlink() else None
 tmp=ROOT/('next-'+a.release);tmp.symlink_to(release);os.replace(tmp,ROOT/'current')
 if previous:
  tmp=ROOT/('previous-'+a.release);tmp.symlink_to(previous);os.replace(tmp,ROOT/'previous')
 service=pathlib.Path('/etc/systemd/system/tunit-assessment.service')
 if service.exists():shutil.copy2(service,backups/('assessment-service-'+stamp))
 shutil.copy2(release/'ops/tunit-assessment.service',service);service.chmod(0o644)
 run(['systemd-analyze','verify',service]);run(['systemctl','daemon-reload']);run(['systemctl','enable','tunit-assessment']);run(['systemctl','restart','tunit-assessment'])
 ready=False
 for _ in range(120):
  try:
   request=urllib.request.Request('http://127.0.0.1:8081/api/v1/auth/csrf',headers={'Host':'s.jedutools.io:23107'})
   with urllib.request.urlopen(request,timeout=2) as response:
    if response.status==200:ready=True;break
  except OSError:pass
  time.sleep(.5)
 assert ready,'Assessment readiness failed; production service untouched'
 target=pathlib.Path('/etc/nginx/sites-available/tunit');old=target.read_bytes();shutil.copy2(target,backups/('before-assessment-nginx-'+stamp))
 log=pathlib.Path('/var/log/tunit-assessment/nginx-access.log');log.touch(exist_ok=True);log.chmod(0o640);os.chown(log,user.pw_uid,user.pw_gid)
 shutil.copy2(release/'ops/nginx.conf',target);target.chmod(0o644)
 try:run(['nginx','-t'])
 except Exception:target.write_bytes(old);raise
 shutil.copy2(release/'ops/logrotate.conf','/etc/logrotate.d/tunit-assessment')
 run(['systemctl','reload','nginx'])
 assert prod_digest==hashlib.sha256(prod_env.read_bytes()).hexdigest()
 assert production_release==str(pathlib.Path('/srv/tunit/current').resolve())
 state={'release':a.release,'productionReleasePreserved':production_release,'productionEnvironmentUnchanged':True,'expiresAt':a.expires_at,'origin':ORIGIN,'backup':str(backup),'catalogReports':reports,'ready':True,'baseCommit':subprocess.check_output(['git','-C',str(source),'rev-parse','HEAD'],text=True).strip(),'jarSha256':hashlib.sha256(jar.read_bytes()).hexdigest(),'sourceOverrides':subprocess.check_output(['git','-C',str(source),'status','--porcelain','--','backend/src','frontend/src','deploy/jcloud/assessment'],text=True).splitlines()}
 (release/'release.json').write_text(json.dumps(state,indent=2)+'\n')
 (pathlib.Path('/var/lib/tunit-assessment/deployment-state.json')).write_text(json.dumps(state,indent=2)+'\n')
 print(json.dumps({k:state[k] for k in ['release','origin','expiresAt','ready','productionEnvironmentUnchanged']}))
if __name__=='__main__':main()

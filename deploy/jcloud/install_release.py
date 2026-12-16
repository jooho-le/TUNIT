#!/usr/bin/env python3
"""Root-only explicit deployment: no credentials printed; keep DB data and prior release."""
import argparse,datetime,hashlib,json,os,pathlib,pwd,re,shlex,shutil,subprocess,time,urllib.request,zipfile
ROOT=pathlib.Path('/srv/tunit');ENV=pathlib.Path('/etc/tunit/tunit.env')
def command(args,**kwargs):return subprocess.run(list(map(str,args)),check=True,**kwargs)
def db_scalar(sql):
 return subprocess.check_output(['runuser','-u','postgres','--','psql','-X','-At','-d','tunit_prod','-c',sql],text=True).strip()
def backup_database(label):
 p=pathlib.Path('/var/backups/tunit')/(label+'.dump')
 with p.open('xb') as out:command(['runuser','-u','postgres','--','pg_dump','-Fc','-d','tunit_prod'],stdout=out)
 p.chmod(0o600);return str(p)
def main():
 parser=argparse.ArgumentParser();parser.add_argument('--source',type=pathlib.Path,required=True);parser.add_argument('--release',required=True);args=parser.parse_args()
 assert os.geteuid()==0,'Root required';assert re.fullmatch(r'[a-zA-Z0-9_-]{8,80}',args.release)
 source=args.source.resolve(strict=True);assert source.is_relative_to(pathlib.Path('/home/ubuntu/tunit-deploy/staging'))
 jar=source/'backend/build/libs/tunit-backend-0.1.0-SNAPSHOT.jar';dist=source/'frontend/dist';assert jar.is_file() and (dist/'index.html').is_file()
 with zipfile.ZipFile(jar) as z:assert 'BOOT-INF/classes/db/migration/V4__approved_initial_taste_tags.sql' in z.namelist()
 assert (ENV.stat().st_mode&0o777)==0o600 and ENV.stat().st_uid==0
 environment={}
 for line in ENV.read_text().splitlines():
  if not line.strip() or line.lstrip().startswith('#'):continue
  key,sep,value=line.partition('=');assert sep;words=shlex.split(value);environment[key]=words[0] if words else ''
 assert environment['DB_URL']=='jdbc:postgresql://127.0.0.1:5432/tunit_prod'
 assert environment['SESSION_COOKIE_SECURE']=='true' and environment['SPRING_PROFILES_ACTIVE']=='prod'
 assert environment['APP_PUBLIC_URL']=='https://localhost:18443'
 release=ROOT/'releases'/args.release;assert not release.exists(),'Use a new immutable release ID'
 release.mkdir(mode=0o755);(release/'backend').mkdir();(release/'frontend').mkdir()
 shutil.copy2(jar,release/'backend/tunit.jar');shutil.copytree(dist,release/'frontend/dist')
 shutil.copytree(source/'backend/catalog',release/'backend/catalog');shutil.copytree(source/'deploy',release/'deploy')
 os.chmod(release/'backend/tunit.jar',0o644)
 metadata={'baseCommit':subprocess.check_output(['git','-C',str(source),'rev-parse','HEAD'],text=True).strip(),'jarSha256':hashlib.sha256(jar.read_bytes()).hexdigest(),'mode':'public-http-view-only; private-https-api-over-ssh','approvedTagMigration':'V4','builtOnServer':True}
 (release/'release.json').write_text(json.dumps(metadata,indent=2)+'\n')
 backup=backup_database('before-'+args.release)
 runtime={**os.environ,**environment}
 def seed(option,file,apply):
  proc=subprocess.run(['runuser','-u','tunit','--preserve-environment','--','/usr/bin/java','-Xmx512m','-jar',str(release/'backend/tunit.jar'),'--catalog-import',option,str(release/'backend/catalog'/file),'--apply' if apply else '--dry-run'],env=runtime,cwd=release/'backend',capture_output=True,text=True,umask=0o027)
  if proc.returncode:raise RuntimeError('Catalog CLI failed; credentials and raw output withheld')
  report=json.loads(proc.stdout.strip());assert report.get('reviewCount',0)==0,report.get('reviewCount');return report
 application_log=pathlib.Path('/var/log/tunit/application.log')
 if application_log.exists():application_log.chmod(0o640)
 reports={'migrate':seed('--manifest','import-manifest.example.json',True)}
 for name,file in [('metadata','manual-seed-reviewed.json'),('photos','artist-photos-reviewed.json')]:
  reports[name+'DryRun']=seed('--manual-manifest',file,False)
  reports[name+'Apply']=seed('--manual-manifest',file,True)
  reports[name+'Repeat']=seed('--manual-manifest',file,True)
  assert reports[name+'Repeat']['inserts']==0 and reports[name+'Repeat']['updates']==0
 counts={table:int(db_scalar('SELECT count(*) FROM '+table)) for table in ['artists','tracks','taste_tags','artist_genres','track_genres','user_artists','user_tracks']}
 versions=db_scalar('SELECT string_agg(version,\',\' ORDER BY installed_rank) FROM flyway_schema_history')
 assert versions=='1,2,3,4,5'
 current=ROOT/'current';previous=str(current.resolve()) if current.is_symlink() else None
 if current.exists() and not current.is_symlink():raise RuntimeError('Refuse replacing a non-symlink current directory')
 staging=ROOT/('current-next-'+args.release);staging.symlink_to(release);os.replace(staging,current)
 if previous:
  previous_link=ROOT/'previous';temporary=ROOT/('previous-next-'+args.release);temporary.symlink_to(previous);os.replace(temporary,previous_link)
 account=pwd.getpwnam('tunit');log=pathlib.Path('/var/log/tunit/nginx-access.log');log.touch(exist_ok=True);log.chmod(0o640);os.chown(log,account.pw_uid,account.pw_gid)
 stamp=datetime.datetime.now(datetime.timezone.utc).strftime('%Y%m%d%H%M%S')
 for src,target in [(release/'deploy/jcloud/tunit.service',pathlib.Path('/etc/systemd/system/tunit.service')),(release/'deploy/jcloud/nginx-http-view.conf',pathlib.Path('/etc/nginx/sites-available/tunit')),(release/'deploy/logrotate/tunit.example',pathlib.Path('/etc/logrotate.d/tunit'))]:
  if target.exists():shutil.copy2(target,pathlib.Path('/etc/tunit/backups')/(target.name+'-'+stamp))
  shutil.copy2(src,target);target.chmod(0o644)
 default=pathlib.Path('/etc/nginx/sites-enabled/default')
 if default.is_symlink():default.rename(pathlib.Path('/etc/tunit/backups')/('nginx-default-enabled-'+stamp))
 enabled=pathlib.Path('/etc/nginx/sites-enabled/tunit')
 if not enabled.exists():enabled.symlink_to('/etc/nginx/sites-available/tunit')
 command(['systemd-analyze','verify','/etc/systemd/system/tunit.service']);command(['nginx','-t'])
 command(['systemctl','daemon-reload']);command(['systemctl','enable','postgresql','nginx','tunit']);command(['systemctl','restart','tunit'])
 ready=False
 for _ in range(120):
  try:
   with urllib.request.urlopen('http://127.0.0.1:8080/api/v1/auth/csrf',timeout=2) as r:
    if r.status==200:ready=True;break
  except OSError:pass
  time.sleep(.5)
 if not ready:raise RuntimeError('API readiness failed. Preserve backup and release; no automatic database rollback.')
 command(['systemctl','reload','nginx'])
 state={'release':args.release,'previous':previous,'backup':backup,'migrations':versions,'counts':counts,'catalogReports':reports,'metadata':metadata,'ready':ready}
 path=pathlib.Path('/var/lib/tunit/deployment-state.json');path.write_text(json.dumps(state,ensure_ascii=False,indent=2)+'\n');path.chmod(0o600)
 print(json.dumps({k:state[k] for k in ['release','previous','backup','migrations','counts','ready']},ensure_ascii=False))
if __name__=='__main__':main()

#!/usr/bin/env python3
"""Read-only preflight for a private systemd EnvironmentFile. Never sources or prints values."""
import argparse, json, os, pathlib, shlex, stat, urllib.parse

def validate(path, test=False):
    errors=[];path=pathlib.Path(path)
    if path.is_symlink() or not path.is_file(): return ['ENV_FILE_NOT_REGULAR']
    info=path.stat()
    if stat.S_IMODE(info.st_mode)!=0o600:errors.append('ENV_FILE_MODE_0600_REQUIRED')
    if info.st_uid!=(os.getuid() if test else 0):errors.append('ENV_FILE_OWNER_INVALID')
    values={}
    for line in path.read_text().splitlines():
        line=line.strip()
        if not line or line.startswith('#'):continue
        key,sep,value=line.partition('=')
        if not sep or not key.replace('_','').isalnum():errors.append('ENV_FILE_SYNTAX');continue
        try:
            words=shlex.split(value,comments=False)
            if len(words)>1:errors.append(key+'_MUST_BE_QUOTED');continue
            values[key]=words[0] if words else ''
        except ValueError:errors.append(key+'_INVALID_QUOTING')
    for key in ['DB_URL','DB_USERNAME','DB_PASSWORD','APP_PUBLIC_URL']:
        if not values.get(key):errors.append(key+'_REQUIRED')
    if values.get('SPRING_PROFILES_ACTIVE')!='prod':errors.append('PROD_PROFILE_REQUIRED')
    if values.get('SESSION_COOKIE_SECURE')!='true':errors.append('SECURE_COOKIE_REQUIRED')
    url=urllib.parse.urlparse(values.get('APP_PUBLIC_URL',''))
    if url.scheme!='https' or not url.hostname or url.username or url.password or url.query or url.fragment:errors.append('HTTPS_PUBLIC_ORIGIN_REQUIRED')
    db=values.get('DB_URL','')
    if not db.startswith('jdbc:postgresql://') or 'password=' in db.lower():errors.append('DB_URL_INVALID')
    if values.get('AI_EMBEDDING_ENABLED','false')!='false':errors.append('AI_OUT_OF_SCOPE')
    if any(key.startswith('VITE_') for key in values):errors.append('FRONTEND_VARIABLE_IN_SERVER_FILE')
    return sorted(set(errors))
if __name__=='__main__':
    parser=argparse.ArgumentParser();parser.add_argument('env_file');parser.add_argument('--test',action='store_true',help='Allow the current uid for a temporary fixture file only');args=parser.parse_args()
    errors=validate(args.env_file,args.test)
    print(json.dumps({'pass':not errors,'errors':errors}));raise SystemExit(bool(errors))

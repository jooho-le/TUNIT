#!/usr/bin/env python3
"""Maintain only named TUNIT logs in the explicitly supplied dedicated directory.
No symlinks, no truncation of active logs, no global journal/nginx changes.
"""
import argparse, json, os, pathlib, re, stat, time
PATTERN=re.compile(r'^(application\.log|application\.\d{4}-\d{2}-\d{2}\.\d+\.log(?:\.gz)?|nginx-access\.log(?:-\d{8,14}(?:\.gz)?)?)$')
ACTIVE={'application.log','nginx-access.log'}
def maintain(directory, max_bytes=100*1024*1024, days=14, now=None):
    root=pathlib.Path(directory);now=time.time() if now is None else now
    if root.is_symlink() or not root.is_dir():raise ValueError('Dedicated regular log directory required')
    if os.geteuid()!=0 and root.stat().st_uid!=os.geteuid():raise ValueError('Log directory owner mismatch')
    files=[];removed=[]
    for path in root.iterdir():
        if not PATTERN.fullmatch(path.name):continue
        if path.is_symlink() or not stat.S_ISREG(path.lstat().st_mode):raise ValueError('Unsafe log entry')
        files.append(path)
    root.chmod(0o750)
    for path in files:path.chmod(0o640)
    archives=sorted((p for p in files if p.name not in ACTIVE),key=lambda p:p.stat().st_mtime)
    for path in archives[:]:
        if path.stat().st_mtime<now-days*86400:path.unlink();removed.append(path.name);files.remove(path);archives.remove(path)
    total=sum(p.stat().st_size for p in files)
    for path in archives:
        if total<=max_bytes:break
        total-=path.stat().st_size;path.unlink();removed.append(path.name)
    return {'removed':removed,'bytes':total,'withinTarget':total<=max_bytes,'activeLogsNeverTruncated':True}
if __name__=='__main__':
    parser=argparse.ArgumentParser();parser.add_argument('directory');args=parser.parse_args()
    print(json.dumps(maintain(args.directory)))

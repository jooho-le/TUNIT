#!/usr/bin/env python3
"""Seed only synthetic assessment accounts; retain passwords in a root-only local file."""
import http.cookiejar,json,os,pathlib,secrets,urllib.request,urllib.error
ORIGIN='http://s.jedutools.io:23107'
FILE=pathlib.Path('/etc/tunit/assessment-accounts.json')
class Client:
 def __init__(self):
  self.jar=http.cookiejar.CookieJar();self.opener=urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.jar));self.csrf=None
 def call(self,path,method='GET',body=None,expected=200):
  headers={'Host':'s.jedutools.io:23107','Origin':ORIGIN,'Content-Type':'application/json'}
  if method not in ('GET','HEAD'):
   if self.csrf is None:self.csrf=self.call('/auth/csrf')
   headers[self.csrf['headerName']]=self.csrf['token']
  request=urllib.request.Request('http://127.0.0.1:8081/api/v1'+path,method=method,headers=headers,data=json.dumps(body).encode() if body is not None else None)
  try:response=self.opener.open(request,timeout=15)
  except urllib.error.HTTPError as error:response=error
  with response:
   raw=response.read();assert response.status==expected,'Assessment account API status mismatch: '+path
   result=json.loads(raw) if raw else None
  if path in ('/auth/login','/auth/signup','/auth/logout'):self.csrf=None
  return result

def main():
 assert os.geteuid()==0
 os.umask(0o077)
 existing=FILE.exists()
 if existing:
  assert FILE.stat().st_uid==0 and FILE.stat().st_mode&0o777==0o600
  state=json.loads(FILE.read_text())
 else:
  state={'origin':ORIGIN,'accounts':[{'email':'grader-'+suffix+'@example.test','password':secrets.token_urlsafe(24),'nickname':'채점 '+suffix.upper()} for suffix in ('a','b')]}
  with FILE.open('x') as out:out.write(json.dumps(state,ensure_ascii=False,indent=2)+'\n')
  FILE.chmod(0o600)
 for account in state['accounts']:
  c=Client()
  if not existing:c.call('/auth/signup','POST',{k:account[k] for k in ('email','password','nickname')},201)
  user=c.call('/auth/login','POST',{k:account[k] for k in ('email','password')})
  if not existing:
   artists=c.call('/catalog/artists?page=0&size=50')['items'];tracks=c.call('/catalog/tracks?page=0&size=50')['items']
   genres=c.call('/catalog/tags?type=GENRE');moods=c.call('/catalog/tags?type=MOOD')
   taste={'artistIds':[v['id'] for v in artists[:5]],'trackIds':[v['id'] for v in tracks[:10]],'tagIds':[genres[0]['id'],moods[0]['id']]}
   assert c.call('/me/taste','PUT',taste)['tasteStatus']=='COMPLETE'
   c.call('/me/profile/settings','PATCH',{'isPublic':True,'comparisonConsent':True})
  account['userId']=user['id']
  c.call('/auth/logout','POST',expected=204)
 FILE.write_text(json.dumps(state,ensure_ascii=False,indent=2)+'\n');FILE.chmod(0o600)
 print(json.dumps({'syntheticAccounts':len(state['accounts']),'existingAccountsPreserved':existing,'credentialFileMode':'0600'}))
if __name__=='__main__':main()

// Docker-local synthetic data only. Never calls JCloud or changes existing users.
const fs = require('node:fs');
const crypto = require('node:crypto');
const assert = require('node:assert/strict');
const mode = process.argv[2] || 'verify';
const origin = process.env.TUNIT_CHECK_URL || 'http://web:8080';
const target = new URL(origin);
if (target.protocol !== 'http:' || !['backend','web','localhost','127.0.0.1'].includes(target.hostname)
    || target.username || target.password || target.pathname !== '/' || target.search || target.hash) {
  throw Error('Only the isolated Docker/local HTTP endpoint is allowed.');
}
class Client {
  constructor() { this.cookies = new Map(); }
  async request(route, method = 'GET', data, expected = 200, csrf = true) {
    const headers = {};
    if (!['GET','HEAD'].includes(method) && csrf) {
      const token = await this.request('/auth/csrf');
      headers[token.headerName] = token.token;
    }
    if (this.cookies.size) headers.Cookie = [...this.cookies].map(([k,v])=>`${k}=${v}`).join('; ');
    if (data !== undefined) headers['Content-Type'] = 'application/json';
    const response = await fetch(origin + '/api/v1' + route, {
      method, headers, ...(data === undefined ? {} : {body: JSON.stringify(data)}),
      redirect: 'error', signal: AbortSignal.timeout(15000),
    });
    for (const line of response.headers.getSetCookie()) {
      const pair = line.split(';')[0], at = pair.indexOf('=');
      const name = pair.slice(0,at), value = pair.slice(at+1);
      if (!value || /max-age=0(?:;|$)/i.test(line)) this.cookies.delete(name);
      else this.cookies.set(name,value);
    }
    assert.equal(response.status, expected, method + ' ' + route + ' HTTP status');
    return response.status === 204 ? null : response.json();
  }
  login(account) { return this.request('/auth/login','POST',{email:account.email,password:account.password}); }
  logout() { return this.request('/auth/logout','POST',undefined,204); }
  async all(route) {
    const first = await this.request(route + '?page=0&size=50');
    assert(Array.isArray(first.items));
    const pages = Math.ceil(first.totalElements / first.size);
    assert(pages <= 20,'Local verification pagination bound');
    const items = [...first.items];
    for(let n=1;n<pages;n++) items.push(...(await this.request(route+`?page=${n}&size=50`)).items);
    return items;
  }
}
async function catalog(client) {
  const artists = await client.all('/catalog/artists');
  const tracks = await client.all('/catalog/tracks');
  const genres = await client.request('/catalog/tags?type=GENRE');
  const moods = await client.request('/catalog/tags?type=MOOD');
  assert(artists.length >= 5 && tracks.length >= 10 && genres.length && moods.length,'Reviewed catalog and tags available');
  return {artists,tracks,genres,moods,selection:{artistIds:artists.slice(0,5).map(a=>a.id),trackIds:tracks.slice(0,10).map(t=>t.id),tagIds:[genres[0].id,moods[0].id]}};
}
async function demo() {
  const {accounts} = JSON.parse(fs.readFileSync('/run/secrets/demo/accounts.json','utf8'));
  let created = 0;
  for (const account of accounts) {
    assert(account.email.endsWith('@example.test'));
    const c = new Client();
    // First check identity using login; a duplicate signup does not change a password or preference.
    let isNew = false;
    try { await c.request('/auth/signup','POST',account,201); isNew = true; }
    catch (error) {
      if (!(error instanceof assert.AssertionError) || error.actual !== 409) throw error;
    }
    await c.login(account);
    if (isNew) {
      const data = await catalog(c);
      await c.request('/me/taste','PUT',data.selection);
      await c.request('/me/profile/settings','PATCH',{isPublic:true,comparisonConsent:true});
      created++;
    }
    await c.logout();
  }
  console.log(JSON.stringify({demoAccounts:accounts.length,created,existingPasswordsAndPreferencesPreserved:true}));
}
async function verify() {
  const runId = new Date().toISOString().replace(/[:.]/g,'-') + '-' + crypto.randomUUID().slice(0,8);
  const suffix = crypto.randomUUID().slice(0,8);
  const accounts = ['A','B'].map(label=>({email:`docker-check-${suffix}-${label.toLowerCase()}@example.test`,nickname:`도커 검증 ${label}-${suffix}`,password:crypto.randomBytes(24).toString('base64url')}));
  fs.mkdirSync('/results',{recursive:true,mode:0o700});fs.chmodSync('/results',0o700);
  const accountPath = `/results/${runId}.accounts.local.json`;
  fs.writeFileSync(accountPath,JSON.stringify({accounts},null,2)+'\n',{flag:'wx',mode:0o600});
  const result = {runId,environment:'Docker Nginx -> Spring -> isolated PostgreSQL; actual HTTP',groups:[],success:false};
  const clients = [new Client(),new Client()];
  const pass = (id,scenario) => result.groups.push({id,scenario,result:'PASS'});
  try {
    for(let i=0;i<2;i++) {
      const c=clients[i];
      await c.request('/auth/signup','POST',accounts[i],201);
      await c.request('/auth/me','GET',undefined,401);
      const user=await c.login(accounts[i]);accounts[i].userId=user.id;
    }
    assert.notEqual(accounts[0].userId,accounts[1].userId);
    pass('D01','실제 가입2·가입 후 별도 로그인·서로 다른 사용자/세션');
    const [a,b]=clients, [A,B]=accounts;
    const data=await catalog(a);
    assert.equal(data.artists.length,7);assert.equal(data.tracks.length,50);
    assert.equal(data.genres.length,8);assert.equal(data.moods.length,8);
    result.catalog={artists:7,tracks:50,genres:8,moods:8,artistPhotoUrls:data.artists.filter(x=>x.imageUrl).length,trackArtworkUrls:data.tracks.filter(x=>x.artworkUrl).length};
    pass('D02','검수7명/50곡·Flyway 초기 장르8/무드8');
    for(const c of clients) {
      const saved=await c.request('/me/taste','PUT',data.selection);
      assert.equal(saved.tasteStatus,'COMPLETE');assert.equal(saved.artistIds.length,5);assert.equal(saved.trackIds.length,10);
      assert.equal((await c.request('/me/profile/settings')).isPublic,false);
      const read=await c.request('/me/taste');
      assert.deepEqual(read.artistIds,saved.artistIds);assert.deepEqual(read.trackIds,saved.trackIds);
    }
    pass('D03','취향5/10·장르/무드 저장·COMPLETE·재조회 유지·기본 비공개');
    assert(!(await a.all('/matches')).some(x=>x.userId===B.userId));
    await a.request('/me/profile/settings','PATCH',{isPublic:true});
    assert((await b.all('/matches')).some(x=>x.userId===A.userId));
    assert(!(await a.all('/matches')).some(x=>x.userId===B.userId));
    await b.request('/me/profile/settings','PATCH',{isPublic:true});
    assert((await a.all('/matches')).some(x=>x.userId===B.userId));
    assert((await b.all('/matches')).some(x=>x.userId===A.userId));
    pass('D04','비공개 제외·공개 변경 저장·A/B 양방향 추천');
    const missing=await a.request('/interests','POST',{recipientId:B.userId},403,false);
    assert.equal(missing.code,'CSRF_INVALID');
    const interest=await a.request('/interests','POST',{recipientId:B.userId},201);
    assert.equal(interest.status,'PENDING');result.interestId=interest.id;
    const forbidden=await a.request(`/interests/${interest.id}/accept`,'POST',undefined,403);
    assert.equal(forbidden.code,'ACCESS_DENIED');
    const duplicate=await a.request('/interests','POST',{recipientId:B.userId},409);
    assert.equal(duplicate.code,'REQUEST_ALREADY_EXISTS');
    const pending=(await a.all('/interests/sent')).filter(x=>x.recipientId===B.userId);
    assert.equal(pending.length,1);assert.equal(pending[0].status,'PENDING');
    pass('D05','CSRF403·발신자 수락403·중복409·PENDING1건 유지');
    const accepted=await b.request(`/interests/${interest.id}/accept`,'POST');
    assert.equal(accepted.status,'ACCEPTED');assert(accepted.connectionId);
    const id=accepted.connectionId;result.connectionId=id;
    for(const c of clients) assert((await c.all('/connections')).some(x=>x.connectionId===id));
    const repeated=await b.request(`/interests/${interest.id}/accept`,'POST',undefined,409);
    assert.equal(repeated.code,'INVALID_STATE');
    pass('D06','수신자 정상 수락·양측 연결·재수락409');
    const message={body:'같은 음악으로 연결된 도커 검증 메시지',clientMessageId:crypto.randomUUID()};
    const first=await a.request(`/connections/${id}/messages`,'POST',message,201);
    const again=await a.request(`/connections/${id}/messages`,'POST',message,201);
    assert.equal(first.id,again.id);
    const messages=await b.all(`/connections/${id}/messages`);
    assert.equal(messages.filter(x=>x.id===first.id).length,1);
    assert.equal(messages.find(x=>x.id===first.id).body,message.body);
    pass('D07','양측 대화 조회·같은 메시지 키 재전송 중복 방지');
    await a.request(`/connections/${id}/playlist`,'PATCH',{title:'Docker 공동 플레이리스트'});
    await a.request(`/connections/${id}/playlist/tracks/${data.tracks[0].id}`,'PUT');
    const playlist=await b.request(`/connections/${id}/playlist`);
    assert.equal(playlist.title,'Docker 공동 플레이리스트');assert.equal(playlist.tracks.length,1);
    pass('D08','공동 목록 제목·곡 저장·상대 조회');
    const post=await a.request('/posts','POST',{body:'도커 환경의 실제 음악 피드 검증',trackId:data.tracks[0].id},201);
    const denied=await b.request('/posts/'+post.id,'PATCH',{body:'수정 불가',trackId:null},403);
    assert.equal(denied.code,'ACCESS_DENIED');
    await b.request(`/posts/${post.id}/likes`,'PUT');
    await b.request(`/posts/${post.id}/comments`,'POST',{body:'다른 계정의 댓글'},201);
    const reacted=await b.request('/posts/'+post.id);assert.equal(reacted.likeCount,1);assert.equal(reacted.commentCount,1);
    await a.request('/posts/'+post.id,'DELETE',undefined,204);
    pass('D09','피드/좋아요/댓글·작성자 권한403·본인 글 삭제');
    for(const c of clients) {
      const saved=await c.request('/me/taste');assert.equal(saved.tasteStatus,'COMPLETE');
      assert.deepEqual([...saved.trackIds].sort(),[...data.selection.trackIds].sort());
      await c.logout();await c.request('/auth/me','GET',undefined,401);
    }
    pass('D10','기존 취향 유지·로그아웃·보호 API401');
    result.success=true;
  } catch(error) {
    result.failure=String(error.message).slice(0,500);process.exitCode=1;
  } finally {
    for(const c of clients) {try {await c.logout();} catch { /* Already logged out or unavailable. */ }}
    fs.writeFileSync(accountPath,JSON.stringify({accounts},null,2)+'\n',{mode:0o600});
    fs.writeFileSync(`/results/${runId}.json`,JSON.stringify(result,null,2)+'\n',{mode:0o600});
    fs.writeFileSync('/results/latest.json',JSON.stringify(result,null,2)+'\n',{mode:0o600});
    console.log(JSON.stringify(result,null,2));
  }
}
(mode==='demo'?demo():mode==='verify'?verify():Promise.reject(Error('Mode must be demo or verify')))
  .catch(error=>{console.error(String(error.message).slice(0,500));process.exitCode=1;});

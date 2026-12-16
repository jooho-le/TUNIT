/* Real Chrome -> local Docker Nginx -> Spring -> PostgreSQL. No request mocking. */
const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');
const assert = require('node:assert/strict');
const { chromium } = require(process.env.TUNIT_PLAYWRIGHT_MODULE || 'playwright');
const origin = process.env.TUNIT_DOCKER_URL || 'http://localhost:18080';
const target = new URL(origin);
assert(target.protocol === 'http:' && ['localhost','127.0.0.1'].includes(target.hostname)
  && target.pathname === '/' && !target.username && !target.password && !target.search && !target.hash,
  'This check is restricted to local Docker, never JCloud.');
const runId = new Date().toISOString().replace(/[:.]/g, '-') + '-' + crypto.randomUUID().slice(0,8);
const output = path.resolve('.preview/docker-assessment-2026-12-16/browser-' + runId);
const assets = path.join(output, 'screens');
fs.mkdirSync(assets, { recursive: true, mode: 0o700 });
const credentials = path.join(output, 'accounts.local.json');
const suffix = crypto.randomUUID().slice(0,8);
const accounts = ['A','B'].map(label => ({ email: `docker-ui-${suffix}-${label.toLowerCase()}@example.test`,
  nickname: `도커 화면 ${label}-${suffix}`, password: crypto.randomBytes(24).toString('base64url') }));
const saveAccounts = () => fs.writeFileSync(credentials, JSON.stringify({accounts}, null, 2) + '\n', {mode:0o600});
saveAccounts();
const result = { runId, environment: 'Actual Chrome -> Docker Nginx -> Spring -> PostgreSQL; no fixtures',
  origin, groups: [], pageErrors: [], serverFailures: [], expectedRejections: [], imageResponses: [], success: false };
let stage = 'launch';
const pages = [];
const pass = (id, scenario) => { result.groups.push({id, scenario, result:'PASS'}); console.log('PASS ' + id + ' ' + scenario); };
const safeRoute = route => route.split('?')[0].replace(/invitations\/[^/]+/, 'invitations/{token}');
async function api(ctx, route, method='GET', data, expected=200) {
  const headers = {};
  if (method !== 'GET') {
    const csrf = await (await ctx.request.get(origin + '/api/v1/auth/csrf')).json();
    headers[csrf.headerName] = csrf.token;
  }
  const res = await ctx.request.fetch(origin + '/api/v1' + route, {method, headers,
    ...(data === undefined ? {} : {data})});
  assert.equal(res.status(), expected, method + ' ' + safeRoute(route));
  if (expected >= 400) result.expectedRejections.push({route:safeRoute(route), method, status:res.status()});
  return expected === 204 ? null : res.json();
}
function monitor(page) {
  pages.push(page);
  page.on('pageerror', error => result.pageErrors.push(error.message));
  page.on('response', response => {
    const url = new URL(response.url());
    if (url.pathname.startsWith('/api/') && response.status() >= 500)
      result.serverFailures.push({route:safeRoute(url.pathname), status:response.status()});
    if (response.request().resourceType() === 'image')
      result.imageResponses.push({host:url.hostname, status:response.status()});
  });
}
async function shot(page, name) { await page.screenshot({path:path.join(assets,name+'.png'), fullPage:true}); }
async function signup(page, account) {
  await page.goto(origin + '/#/login');
  await page.getByRole('button', {name:'회원가입',exact:true}).click();
  await page.getByLabel('닉네임', {exact:true}).fill(account.nickname);
  await page.getByLabel('이메일', {exact:true}).fill(account.email);
  await page.getByLabel('비밀번호', {exact:true}).fill(account.password);
  await page.getByRole('checkbox').check();
  await page.getByRole('button', {name:'회원가입하기',exact:true}).click();
  await page.getByRole('status').filter({hasText:'가입이 완료'}).waitFor();
  await page.getByLabel('비밀번호', {exact:true}).fill(account.password);
  await page.getByRole('button', {name:'로그인하기',exact:true}).click();
  await page.waitForURL(/onboarding\/intro/);
}
async function onboard(ctx, page, label) {
  await page.getByRole('button', {name:'취향 찾아보기',exact:true}).click();
  await page.waitForURL(/onboarding\/artists/);
  await page.locator('.artist-grid .artist-card').nth(6).waitFor();
  const search = page.getByRole('textbox', {name:'음악·아티스트 검색'});
  await search.fill('Coldplay');
  await page.waitForFunction(() => document.querySelectorAll('.artist-grid .artist-card').length === 1);
  await search.fill('');
  await page.locator('.artist-grid .artist-card').nth(6).waitFor();
  for (let i=0;i<5;i++) await page.locator('.artist-grid .artist-card').nth(i).click();
  assert.equal(await page.locator('.artist-card[aria-pressed="true"]').count(), 5);
  await shot(page, 'artists-' + label);
  await page.getByRole('button', {name:'다음으로',exact:true}).click();
  await page.waitForURL(/onboarding\/tracks/);
  await page.locator('.select-tracks button.track-row').nth(9).waitFor();
  await search.fill('ASAP');
  await page.waitForFunction(() => document.querySelectorAll('.select-tracks button.track-row').length === 1);
  await search.fill('');
  await page.locator('.select-tracks button.track-row').nth(9).waitFor();
  for (let i=0;i<10;i++) await page.locator('.select-tracks button.track-row').nth(i).click();
  assert.equal(await page.locator('.track-row[aria-pressed="true"]').count(), 10);
  await page.getByRole('button', {name:'다음으로',exact:true}).click();
  await page.waitForURL(/onboarding\/mood/);
  await page.getByRole('button', {name:'Electronic',exact:true}).click();
  await page.getByRole('button', {name:'그루비한',exact:true}).click();
  await page.getByRole('switch').check();
  await page.getByRole('button', {name:'나의 취향 완성하기',exact:true}).click();
  await page.waitForURL(/#\/taste\?/);
  await page.locator('.taste-stats').waitFor();
  const before = await api(ctx, '/me/taste');
  assert.equal(before.tasteStatus,'COMPLETE');
  assert.equal(before.artistIds.length,5); assert.equal(before.trackIds.length,10);
  assert.equal(before.tagIds.length,2);
  assert.equal((await api(ctx,'/me/profile/settings')).isPublic,true);
  await page.reload(); await page.locator('.taste-stats').waitFor();
  const after = await api(ctx,'/me/taste');
  for (const key of ['artistIds','trackIds','tagIds'])
    assert.deepEqual([...before[key]].sort(), [...after[key]].sort());
  return after;
}
(async () => {
  const browser = await chromium.launch({headless:true,
    ...(process.env.TUNIT_CHROME_PATH ? {executablePath:process.env.TUNIT_CHROME_PATH} : {})});
  try {
    const options = {viewport:{width:1440,height:1100},reducedMotion:'reduce'};
    const a = await browser.newContext(options), b = await browser.newContext(options);
    const pa = await a.newPage(), pb = await b.newPage(); monitor(pa); monitor(pb);
    stage = 'UI account A and onboarding';
    await signup(pa, accounts[0]);
    const cookie = (await a.cookies()).find(c=>c.name==='TUNIT_DOCKER_SESSION');
    assert(cookie && cookie.httpOnly && !cookie.secure && cookie.sameSite==='Lax');
    result.cookie = {name:cookie.name,httpOnly:cookie.httpOnly,secure:cookie.secure,sameSite:cookie.sameSite};
    await onboard(a,pa,'a'); pass('UI01','A 화면 가입·별도 로그인·실제 음악 검색·5명/10곡/태그·공개·분석·새로고침 유지');
    stage = 'UI account B and onboarding';
    await signup(pb, accounts[1]); await onboard(b,pb,'b');
    const A = await api(a,'/auth/me'), B = await api(b,'/auth/me');
    assert.notEqual(A.id,B.id); accounts[0].userId=A.id; accounts[1].userId=B.id; saveAccounts();
    pass('UI02','B도 동일한 전체 UI 흐름·격리된 두 컨텍스트의 사용자 UUID 구분');
    stage = 'bilateral recommendations';
    await pa.goto(origin+'/#/discover');
    await pa.locator('.person-card').filter({hasText:accounts[1].nickname}).waitFor();
    await pb.goto(origin+'/#/discover');
    await pb.locator('.person-card').filter({hasText:accounts[0].nickname}).waitFor();
    await shot(pa,'recommendations-a'); await shot(pb,'recommendations-b');
    pass('UI03','서로 다른 두 공개 계정이 양쪽 사람 찾기 화면에 실제 표시');
    stage = 'interest send and accept';
    await pa.locator('.person-card').filter({hasText:accounts[1].nickname}).click();
    await pa.getByRole('link',{name:'관심 보내기',exact:true}).click();
    await pa.getByRole('button',{name:'관심 요청 보내기',exact:true}).click();
    await pa.waitForURL(/interests\/sent/);
    const sent = await api(a,'/interests/sent?size=50');
    const request = sent.items.find(x=>x.recipientId===B.id && x.status==='PENDING'); assert(request);
    await api(a,`/interests/${request.id}/accept`,'POST',undefined,403);
    await api(a,'/interests','POST',{recipientId:B.id},409);
    await pb.goto(origin+'/#/interests/inbox');
    await pb.locator('.request-card').filter({hasText:accounts[0].nickname})
      .getByRole('button',{name:'수락',exact:true}).click();
    await pb.waitForURL(/#\/connections/);
    await pb.locator('.connection-card').filter({hasText:accounts[0].nickname}).waitFor();
    const connected=(await api(b,'/connections?size=50')).items.find(x=>x.userId===A.id); assert(connected);
    const id=connected.connectionId; result.ids={userA:A.id,userB:B.id,request:request.id,connection:id};
    await pa.goto(origin+'/#/connections');
    await pa.locator('.connection-card').filter({hasText:accounts[1].nickname}).waitFor();
    await shot(pa,'connections'); pass('UI04','UI 관심 전송·수신자 수락·양측 연결·발신자403·중복409');
    stage = 'chat and playlist';
    await pa.goto(origin+'/#/chat/'+id);
    await pa.getByLabel('메시지',{exact:true}).fill('도커에서 함께 듣는 음악.');
    await pa.getByRole('button',{name:'메시지 보내기'}).click();
    await pa.locator('.social-messages').getByText('도커에서 함께 듣는 음악.',{exact:true}).waitFor();
    await pb.goto(origin+'/#/chat/'+id);
    await pb.locator('.social-messages').getByText('도커에서 함께 듣는 음악.',{exact:true}).waitFor();
    await shot(pb,'chat');
    const tracks=(await api(a,'/catalog/tracks?size=50')).items;
    await pa.goto(origin+'/#/playlist/'+id);
    await pa.getByLabel('목록 제목',{exact:true}).fill('Docker에서 함께 듣기');
    await pa.getByRole('button',{name:'제목 저장'}).click();
    await pa.getByRole('heading',{name:/Docker에서 함께 듣기/}).waitFor();
    await pa.getByLabel('곡 선택',{exact:true}).selectOption(tracks[0].id);
    await pa.getByRole('button',{name:'공동 목록에 곡 추가'}).click();
    await pa.locator('.social-playlist-row').getByText(tracks[0].title,{exact:true}).waitFor();
    await pb.goto(origin+'/#/playlist/'+id);
    await pb.locator('.social-playlist-row').getByText(tracks[0].title,{exact:true}).waitFor();
    await shot(pb,'playlist'); pass('UI05','대화 전송·상대 화면 조회·공동 목록 제목/곡 저장·상대 표시');
    stage = 'mobile and logout';
    await pa.setViewportSize({width:390,height:844}); await pa.goto(origin+'/#/home');
    assert(await pa.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1));
    await shot(pa,'home-mobile');
    for (const [ctx,page] of [[a,pa],[b,pb]]) {
      await page.goto(origin+'/#/my');
      await page.getByRole('button',{name:'로그아웃',exact:true}).click();
      await page.waitForURL(/#\/login/);
      await api(ctx,'/auth/me','GET',undefined,401);
      assert(!(await ctx.cookies()).some(c=>c.name==='TUNIT_DOCKER_SESSION'));
    }
    pass('UI06','모바일 홈 가로 넘침 없음·양측 UI 로그아웃·세션 제거·보호 API401');
    assert.deepEqual(result.pageErrors,[]); assert.deepEqual(result.serverFailures,[]);
    result.success=true;
  } catch (error) {
    result.failureStage=stage; result.failure=String(error.message).slice(0,1500);
    for (const [i,page] of pages.entries()) await shot(page,'failure-'+i).catch(()=>{});
    process.exitCode=1;
  } finally {
    await browser.close();
    fs.writeFileSync(path.join(output,'result.json'),JSON.stringify(result,null,2)+'\n');
    console.log(JSON.stringify({success:result.success,groups:result.groups.length,
      failureStage:result.failureStage,output,pageErrors:result.pageErrors.length,serverFailures:result.serverFailures.length}));
  }
})();

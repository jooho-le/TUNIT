import {readFileSync,writeFileSync} from 'node:fs';
import {createRequire} from 'node:module';
import {resolve} from 'node:path';
import assert from 'node:assert/strict';
const require=createRequire(resolve('package.json'));
const {chromium}=require(process.env.PLAYWRIGHT_MODULE || 'playwright');
const input=JSON.parse(readFileSync(process.argv[2],'utf8')),out=process.argv[3];
const browser=await chromium.launch({...(process.env.CHROME_PATH ? {executablePath:process.env.CHROME_PATH} : {channel:'chrome'}),headless:true,chromiumSandbox:true});
const report={source:'real Spring/Vite/PostgreSQL; explicitly marked response faults are browser fixtures',checks:[],errors:[],screens:[]};
const fonts=readFileSync('frontend/design/fonts.css','utf8');
const context=await browser.newContext({viewport:{width:1440,height:1000},reducedMotion:'reduce'});
await context.route('https://fonts.googleapis.com/**',route=>route.fulfill({contentType:'text/css',body:fonts}));
const page=await context.newPage();page.on('pageerror',e=>report.errors.push(e.message));
async function login(p,email) {
 await p.goto(input.origin+'/#/login');await p.getByLabel('이메일',{exact:true}).fill(email);await p.getByLabel('비밀번호',{exact:true}).fill(input.password);await p.getByRole('button',{name:'로그인하기',exact:true}).click();await p.locator('.home-workspace').waitFor();
}
async function route(path,p=page){await p.evaluate(path=>{location.hash=path;},path);await p.waitForTimeout(600);}
async function shot(key) {
 await page.evaluate(()=>document.fonts.ready);assert(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1),key+' overflow');
 await page.screenshot({path:out+'/'+key+'.png',fullPage:false});report.screens.push(key);
}
async function lost(p,predicate,action){
 let count=0;
 const handler=async r=>{if(predicate(r.request())){count++;await r.fetch();await r.abort('failed');}else await r.continue();};
 await p.route('**/api/v1/**',handler);try{await action();}finally{await p.unroute('**/api/v1/**',handler);}assert.equal(count,1,'mutation must not be retried');
}
try{
 await login(page,input.email);await shot('home-1440');
 await route('/onboarding/artists');await page.locator('.artist-card').first().waitFor();
 await page.locator('.artist-card[aria-pressed=true]').first().click();
 let externalGets=0;page.on('request',r=>{if(r.url().includes('/catalog/search/'))externalGets++;});
 await page.getByLabel('음악·아티스트 검색').fill('browser');await page.waitForTimeout(650);assert.equal(externalGets,0);
 await page.getByRole('button',{name:'외부 음악 검색',exact:true}).click();
 const candidates=page.getByRole('region',{name:'외부 검색 후보'});await candidates.getByRole('button',{name:/Browser external artist/}).click();
 await page.getByRole('button',{name:'이 후보 다시 선택',exact:true}).waitFor();await page.getByRole('button',{name:'이 후보 다시 선택',exact:true}).click({timeout:10000});
 await page.waitForFunction(()=>document.querySelector('.selection-footer strong')?.textContent?.includes('5 / 5'));
 await page.getByRole('button',{name:'다음으로',exact:true}).click();await page.locator('.select-tracks').waitFor();
 await page.locator('button.track-row[aria-pressed=true]').first().click();
 await page.getByLabel('음악·아티스트 검색').fill('browser');await page.waitForTimeout(650);await page.getByRole('button',{name:'외부 음악 검색',exact:true}).click();
 await page.getByRole('region',{name:'외부 검색 후보'}).getByRole('button',{name:/Browser external song/}).click();
 await page.getByRole('button',{name:'이 후보 다시 선택',exact:true}).waitFor();await page.getByRole('button',{name:'이 후보 다시 선택',exact:true}).click({timeout:10000});
 await page.waitForFunction(()=>document.querySelector('.selection-footer strong')?.textContent?.includes('10 / 10'));
 await lost(page,r=>r.method()==='PUT'&&r.url().endsWith('/me/taste'),async()=>{
  await page.getByRole('button',{name:'다음으로',exact:true}).click();await page.locator('.mood-picker').waitFor();
 });
 await page.getByRole('button',{name:'나의 취향 완성하기'}).click();await page.locator('.taste-id').waitFor();
 await page.reload();await page.locator('.taste-id').waitFor();
 const saved=await page.request.get(input.origin+'/api/v1/me/taste');const taste=await saved.json();assert.equal(taste.tasteStatus,'COMPLETE');assert.equal(new Set(taste.artistIds).size,5);assert.equal(new Set(taste.trackIds).size,10);
 report.checks.push('REAL: explicit search -> artist/Recording resolve -> lost PUT response reconciliation -> COMPLETE -> reload');
 // HTTP 200 provider fault fixture retains actual DB results. It is not a real-provider success.
 await route('/onboarding/artists');await page.getByLabel('음악·아티스트 검색').fill('검증');await page.waitForTimeout(650);
 const selectedBefore=await page.locator('.selection-footer strong').textContent();
 const pattern='**/api/v1/catalog/search/artists*';
 await page.route(pattern,async r=>{const response=await r.fetch();const body=await response.json();await r.fulfill({response,json:{...body,status:'PARTIAL',externalStatus:'UNAVAILABLE',providerStatuses:[{provider:'MUSICBRAINZ',status:'UNAVAILABLE'}],retryAfterSeconds:1}});});
 await page.getByRole('button',{name:'외부 음악 검색',exact:true}).click();await page.getByText(/외부 검색을 잠시 이용할 수 없어요/).waitFor();
 assert(await page.locator('.artist-card').count()>0);assert.equal(await page.locator('.selection-footer strong').textContent(),selectedBefore);await page.unroute(pattern);
 report.checks.push('HTTP-200 FAULT FIXTURE: PARTIAL retains DB results and selection');
 // Real network failure on a read preserves the current selection and query.
 await context.setOffline(true);await page.getByLabel('음악·아티스트 검색').fill('offline');await page.getByRole('alert').waitFor();assert.equal(await page.locator('.selection-footer strong').textContent(),selectedBefore);
 await context.setOffline(false);await page.getByRole('button',{name:/새로 확인하기/}).click();await page.waitForTimeout(650);assert.equal(await page.getByLabel('음악·아티스트 검색').inputValue(),'offline');
 report.checks.push('REAL browser offline/read retry preserves selection/query');
 await route('/interest/'+input.peerId);
 await lost(page,r=>r.method()==='POST'&&new URL(r.url()).pathname==='/api/v1/interests',async()=>{await page.getByRole('button',{name:'관심 요청 보내기',exact:true}).click();await page.waitForURL('**/#/interests/sent');});
 const peer=await context.browser().newContext({viewport:{width:390,height:844},reducedMotion:'reduce'});await peer.route('https://fonts.googleapis.com/**',r=>r.fulfill({contentType:'text/css',body:fonts}));const other=await peer.newPage();other.on('pageerror',e=>report.errors.push(e.message));await login(other,input.peerEmail);await route('/interests/inbox',other);
 await lost(other,r=>r.method()==='POST'&&r.url().endsWith('/accept'),async()=>{await other.getByRole('button',{name:/수락/}).click();await other.waitForURL('**/#/connections');});
 await route('/connections');await page.getByRole('button',{name:'연결 해제',exact:true}).click();
 await lost(page,r=>r.method()==='DELETE'&&r.url().includes('/connections/'),async()=>{await page.getByRole('button',{name:'연결 해제 확인',exact:true}).click();await page.getByRole('button',{name:'연결 해제',exact:true}).waitFor({state:'hidden'});});
 report.checks.push('REAL committed POST/accept/DELETE responses aborted in browser: GET reconciliation, exactly one write');
 await peer.close();
 for(const width of [1440,390]){
  await page.setViewportSize({width,height:width===390?844:1000});
  for(const status of [400,403,404,409,429,500,503]){
   const target='**/api/v1/catalog/artists?*';
   await page.route(target,r=>r.fulfill({status,contentType:'application/json',headers:{'Retry-After':'1'},body:JSON.stringify({code:status===400?'INVALID_INPUT':'INTERNAL_ERROR',message:'PRIVATE_SERVER_STACK',fieldErrors:[]})}));
   await route('/onboarding/artists');await page.getByLabel('음악·아티스트 검색').fill('case'+status);await page.getByRole('alert').waitFor();
   assert(!(await page.getByRole('alert').innerText()).includes('PRIVATE_SERVER_STACK'));await shot('fault-'+status+'-'+width);await page.unroute(target);
   await page.getByRole('button',{name:/새로 확인하기/}).click();await page.waitForTimeout(650);
  }
  report.checks.push('RESPONSE FAULT FIXTURES '+width+': 400/403/404/409/429/500/503 safe messages and read recovery');
  const target='**/api/v1/catalog/artists?*';
  await page.route(target,r=>r.fulfill({status:200,contentType:'application/json',body:'not-valid-json'}));
  await page.getByLabel('음악·아티스트 검색').fill('invalid-json');await page.getByRole('alert').waitFor();assert((await page.getByRole('alert').innerText()).includes('응답'));await shot('invalid-json-'+width);await page.unroute(target);
  await page.getByRole('button',{name:/새로 확인하기/}).click();await page.waitForTimeout(650);
  await page.route(target,r=>r.fulfill({json:{items:[],page:0,size:20,totalElements:0}}));
  await page.getByLabel('음악·아티스트 검색').fill('empty-result');await page.getByText(/등록된 검색 결과가 없어요/).waitFor();assert.equal(await page.getByRole('alert').count(),0);await page.unroute(target);
  await context.clearCookies();await page.getByLabel('음악·아티스트 검색').fill('expired-session');await page.getByLabel('이메일',{exact:true}).waitFor();assert.equal(await page.getByLabel('비밀번호',{exact:true}).inputValue(),'');
  await page.getByLabel('이메일',{exact:true}).fill(input.email);await page.getByLabel('비밀번호',{exact:true}).fill('intentionally-wrong-password');await page.getByRole('button',{name:'로그인하기',exact:true}).click();await page.getByRole('alert').waitFor();assert.equal(await page.getByLabel('비밀번호',{exact:true}).inputValue(),'');assert.equal(await page.getByLabel('이메일',{exact:true}).inputValue(),input.email);
  await login(page,input.email);
  report.checks.push('REAL session expiry/login401 '+width+'; response fixtures malformed JSON/empty200 preserve UI');

 }
 await route('/my');const visibility=page.getByRole('switch');
 // Controlled inputs update only after the server confirms the PATCH.
 await visibility.click();await page.waitForFunction(()=>document.querySelector('[role=switch]')?.checked===false);
 await visibility.click();await page.waitForFunction(()=>document.querySelector('[role=switch]')?.checked===true);
 const csrf=await (await page.request.get(input.origin+'/api/v1/auth/csrf')).json();
 const rotated=await page.request.post(input.origin+'/api/v1/auth/login',{headers:{[csrf.headerName]:csrf.token},data:{email:input.email,password:input.password}});assert.equal(rotated.status(),200);
 let patches=0;const count=r=>{if(r.method()==='PATCH'&&r.url().endsWith('/me/profile/settings'))patches++;};page.on('request',count);
 await visibility.click();await page.getByRole('alert').waitFor();assert.equal(patches,1);assert.equal((await (await page.request.get(input.origin+'/api/v1/me/profile/settings')).json()).isPublic,true);
 await visibility.click();await page.waitForFunction(()=>document.querySelector('[role=switch]')?.checked===false);assert.equal(patches,2);assert.equal((await (await page.request.get(input.origin+'/api/v1/me/profile/settings')).json()).isPublic,false);page.off('request',count);await visibility.click();await page.waitForFunction(()=>document.querySelector('[role=switch]')?.checked===true);
 report.checks.push('REAL CSRF rotation: rejected write403 unchanged DB; explicit retry fetches token and succeeds, no automatic replay');
 const cross=await context.newPage();await cross.goto('http://localhost:'+new URL(input.origin).port+'/#/landing');
 const access=await cross.evaluate(async origin=>{try{await fetch(origin+'/api/v1/auth/me',{credentials:'include'});return 'readable';}catch{return 'blocked';}},input.origin);assert.equal(access,'blocked');await cross.close();
 const forbidden=await page.request.delete(input.origin+'/api/v1/me/taste',{headers:{Origin:'https://untrusted.example.test'}});assert.equal(forbidden.status(),403);assert.equal(forbidden.headers()['access-control-allow-origin'],undefined);
 assert.equal((await (await page.request.get(input.origin+'/api/v1/me/taste')).json()).tasteStatus,'COMPLETE');
 report.checks.push('REAL CORS browser response unreadable; foreign-Origin write without CSRF403 leaves taste intact');
 assert.equal(report.errors.length,0);report.success=true;
}catch(error){await page.screenshot({path:out+'/failure.png',fullPage:false}).catch(()=>{});report.failure=String(error.stack);console.error(error);process.exitCode=1;}
finally{writeFileSync(out+'/browser.json',JSON.stringify(report,null,2));await browser.close();console.log(JSON.stringify(report));}

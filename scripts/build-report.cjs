// Print the editable HTML with the same fonts/assets; no app server or network.
const {chromium}=require(process.env.TUNIT_PLAYWRIGHT_MODULE||'playwright');
const path=require('node:path'),{pathToFileURL}=require('node:url'),fs=require('node:fs');
(async()=>{const browser=await chromium.launch({headless:true,...(process.env.TUNIT_CHROME_PATH?{executablePath:process.env.TUNIT_CHROME_PATH}:{})});try{
 const page=await browser.newPage();await page.goto(pathToFileURL(path.resolve(__dirname,'../docs/report.html')).href);await page.emulateMedia({media:'print'});await page.evaluate(()=>document.fonts.ready);
 const problems=await page.$$eval('.sheet',sheets=>sheets.flatMap((sheet,i)=>{const content=sheet.querySelector('.content').getBoundingClientRect(),footer=sheet.querySelector('footer').getBoundingClientRect();return content.bottom>footer.top-10?[{page:i+1,overflowPx:Math.ceil(content.bottom-footer.top+10)}]:[];}));
 const broken=await page.$$eval('img',imgs=>imgs.filter(i=>!i.complete||i.naturalWidth===0).map(i=>i.src));if(problems.length||broken.length)throw Error(JSON.stringify({problems,broken}));
 await page.pdf({path:path.resolve(__dirname,'../docs/report.pdf'),preferCSSPageSize:true,printBackground:true,tagged:true,outline:true});console.log('PASS: report.pdf generated, all page bounds and local images checked');
}finally{await browser.close();}})().catch(e=>{console.error(e.message);process.exitCode=1;});

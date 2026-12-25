// Never contact a deployed site. Serve local build files at simulated origins.
import assert from 'node:assert/strict';
import {existsSync,readFileSync} from 'node:fs';
import {resolve,sep} from 'node:path';
import {chromium} from 'playwright-core';
import {makeHandler} from '../public/_worker.js';

const pages = 'https://bootik-d7k.pages.dev';
const workers = 'https://bootik.naxa-home.workers.dev';
const login = 'https://idupfjbkwjcavyisxteo.supabase.co/functions/v1/bootik-gateway/login';
const browser = await chromium.launch({
  executablePath:process.env.CHROME_BIN, args:['--host-resolver-rules=MAP * ~NOTFOUND']
});
async function check(folder,origin,expected) {
  const root = resolve(folder);
  const context = await browser.newContext({serviceWorkers:'block',reducedMotion:'reduce'});
  const page = await context.newPage();
  const posts = [],errors = [];
  page.setDefaultTimeout(10000);
  page.on('pageerror',error=>errors.push(error.name));
  await context.route('**/*',async route=>{
    const req = route.request(), url = new URL(req.url());
    const headers = {'Access-Control-Allow-Origin':origin,'Access-Control-Allow-Headers':'content-type','Access-Control-Allow-Methods':'POST'};
    if(req.method()==='OPTIONS') return route.fulfill({status:204,headers});
    if(req.method()==='POST'){
      posts.push({url:req.url(),app:req.postDataJSON().app_id});
      return route.fulfill({status:401,headers,json:{error:'synthetic-denial'}});
    }
    if(req.method()!=='GET'||url.origin!==origin) return route.abort();
    const file = resolve(root,'.'+(url.pathname==='/'?'/index.html':url.pathname));
    if(!file.startsWith(root+sep)||!existsSync(file)) return route.fulfill({status:404,body:''});
    return route.fulfill({path:file});
  });
  await page.goto(origin+'/');
  await page.locator('input[autocomplete=username]').fill('synthetic');
  const password = page.locator('input[autocomplete=current-password]');
  await password.fill('fixture-only');
  await page.locator('form button.bootik-primary').click();
  await page.waitForFunction(()=>document.querySelector('input[autocomplete=current-password]')?.value==='');
  assert.deepEqual(errors,[]);
  assert.deepEqual(posts,expected?[{url:expected,app:'BOOTIK'}]:[]);
  assert.doesNotMatch(await page.locator('body').innerText(),/Socle Web responsive/);
  const sw = readFileSync(resolve(root,'sw.js'),'utf8');
  const manifest=JSON.parse(sw.match(/^const RELEASE=(.+);$/m)[1]);
  assert.match(manifest.id,/^[a-f0-9]{24}$/);
  for(const file of ['/index.html','/bootik-logo.png','/naxa-sticker-logo.png']){
    assert.ok(manifest.files.includes(file));
  }
  assert.ok(manifest.files.some(path=>path.startsWith('/assets/')&&path.endsWith('.js')));
  assert.ok(manifest.files.every(path=>!path.startsWith('/bootik-api')&&existsSync(resolve(root,'.'+path))));
  await context.close();
  console.log('RESULT',folder,origin,expected?'BOOTIK login routed':'no outbound login');
}
try{
  await check('dist-pages',pages,login);
  await check('dist',workers,workers+'/bootik-api/login');
  await check('dist-pages','https://untrusted.invalid',null);
  await check('dist-pages',workers,null);
  let target;
  const proxy = makeHandler(async (url,options)=>{
    target=url;
    assert.equal(JSON.parse(options.body).app_id,'BOOTIK');
    return Response.json({ok:true});
  });
  const r=await proxy(new Request(workers+'/bootik-api/login',{
    method:'POST',headers:{Origin:workers,'Content-Type':'application/json'},
    body:JSON.stringify({app_id:'BOOTIK',identifier:'synthetic',password:'fixture-only'})
  }),{});
  assert.equal(r.status,200);
  assert.equal(target,login);
  console.log('RESULT worker forwards BOOTIK to the original gateway');
}finally{
  await browser.close();
}

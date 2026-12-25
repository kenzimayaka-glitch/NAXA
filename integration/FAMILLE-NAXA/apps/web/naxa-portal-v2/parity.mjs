import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import {pathToFileURL} from 'node:url';
import {products,knownWebEntries} from '../naxa-portal/catalogue.mjs';
const {chromium}=await import(pathToFileURL(process.env.PLAYWRIGHT_ENTRY));
const read=path=>readFile(new URL(path,import.meta.url),'utf8');
const routes=JSON.parse(await read('../naxa-portal/dist/routes.json'));
const manifest=JSON.parse(await read('../naxa-portal-compose/build/route-manifest.json'));
const byRoute=new Map(manifest.map(p=>[p.path,p]));
assert.equal(byRoute.size,manifest.length);
assert.equal(manifest.length,routes.length+6);
for(const path of routes)assert.ok(byRoute.has(path),path);
const compose=await read('../naxa-portal-compose/src/commonMain/kotlin/portal/Catalogue.kt');
const slugs=[...compose.matchAll(/Product\("([a-z0-9-]+)"/g)].map(m=>m[1]);
assert.deepEqual(slugs.sort(),[...products.map(p=>p.slug),'agricolte'].sort());
for(const lang of ['fr','en','ar'])for(const slug of slugs){
 const path=(lang==='fr'?'':'/'+lang)+'/solutions/'+slug+'/';
 assert.equal(byRoute.get(path)?.lang,lang,path);
}
console.log('ROUTES',routes.length,'COMPOSE',manifest.length,'BASE',products.length,'COMPOSE_PRODUCTS',slugs.length);
const browser=await chromium.launch();
try {
 for(const width of [320,390,768,1366]){
  const page=await browser.newPage({viewport:{width,height:810}, reducedMotion:'reduce'});
  const errors=[];
  page.on('pageerror',e=>errors.push(e.message));
  page.on('requestfailed',r=>errors.push(r.url()));
  await page.route('**/*',r=>r.request().url().startsWith('http://127.0.0.1:4176/')?r.continue():r.abort());
  await page.goto('http://127.0.0.1:4176/');
  const result=await page.evaluate(async()=>{
   await Promise.all([...document.images].map(i=>{i.loading='eager';return i.decode()}));
   return {width:document.documentElement.scrollWidth,
    broken:[...document.links].filter(a=>a.hash&&!document.getElementById(a.hash.slice(1))).map(a=>a.hash),
    links:[...document.querySelectorAll('.products li')].map(l=>[l.id,l.querySelector('a').getAttribute('href')]),
    photos:document.images.length};
  });
  assert.ok(result.width<=width+1,'overflow '+JSON.stringify([width,result.width]));
  assert.deepEqual(result.broken,[]);
  assert.equal(result.links.length,products.length);
  for(const p of products){
   const href=result.links.find(([id])=>id==='solution-'+p.slug)?.[1];
   assert.equal(href,knownWebEntries[p.slug]??'mailto:contact@naxa.cm?subject='+encodeURIComponent('Information '+p.name));
  }
  const filters=page.locator('[data-ecosystem]');
  assert.equal(await filters.count(),4);
  for(const filter of await filters.all()){
   await filter.click({timeout:5000});
   assert.equal(await page.locator('.ecosystem:visible').count(),1);
   assert.equal(await page.locator('.ecosystem:visible').getAttribute('id'),await filter.getAttribute('data-ecosystem'));
  }
  await page.locator('[data-filter=all]').click({timeout:5000});
  assert.equal(await page.locator('.products li:visible').count(),products.length);
  assert.deepEqual(errors,[]);
  console.log('V2',width,'products',result.links.length,'images',result.photos,'filters',await filters.count());
  await page.close();
 }
}finally{await browser.close()}

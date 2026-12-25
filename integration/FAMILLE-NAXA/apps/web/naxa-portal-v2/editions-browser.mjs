import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import {pathToFileURL} from 'node:url';
import {products,knownWebEntries} from '../naxa-portal/catalogue.mjs';
const {chromium}=await import(pathToFileURL(process.env.PLAYWRIGHT_ENTRY));
const browser=await chromium.launch();
try {
 for(const lang of ["fr","en","ar"])for(const width of [320,390,768,1366]){
  const page=await browser.newPage({viewport:{width,height:810}, reducedMotion:'reduce'});
  const errors=[];
  page.on('pageerror',e=>errors.push(e.message));
  page.on('requestfailed',r=>errors.push(r.url()));
  await page.route('**/*',r=>r.request().url().startsWith('http://127.0.0.1:4176/')?r.continue():r.abort());
  await page.goto('http://127.0.0.1:4176/'+(lang==='fr'?'index':lang)+'.html');
  assert.equal(await page.locator('html').getAttribute('lang'),lang);
  assert.equal(await page.locator('html').getAttribute('dir'),lang==='ar'?'rtl':'ltr');
  assert.equal(await page.locator('.editions a').count(),3);
  assert.equal(await page.locator('.editions [aria-current]').getAttribute('hreflang'),lang);
  assert.equal(await page.locator('.photo-pause').isVisible(),false);
  if(lang!=='fr')assert.doesNotMatch(await page.locator('main').innerText(),/Rapprocher|Donner aux|Nos univers|Se renseigner|Notre écosystème|Accéder|Contacter NAXA/);
  if(lang==='ar')for(const item of await page.locator('.product-copy span').all())assert.match(await item.innerText(),/\p{Script=Arabic}/u);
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
  await page.emulateMedia({reducedMotion:'no-preference'});
  const button=page.locator('.photo-pause');await button.click();
  assert.equal(await button.innerText(),{fr:'Reprendre le défilement',en:'Resume slideshow',ar:'استئناف العرض'}[lang]);
  await button.click();assert.equal(await button.getAttribute('aria-pressed'),'false');
  const next={fr:'en',en:'ar',ar:'fr'}[lang];
  await page.locator('.editions a[hreflang="'+next+'"]').click();await page.waitForSelector('html[lang="'+next+'"]');
  assert.deepEqual(errors,[]);
  console.log('V2',lang,width,'products',result.links.length,'images',result.photos,'filters',await filters.count());
  await page.close();
 }
}finally{await browser.close()}

import test from 'node:test';
import assert from 'node:assert/strict';
import {readFile,access} from 'node:fs/promises';
const data=async p=>JSON.parse(await readFile('dist/'+p,'utf8'));
test('three main routes per language and legal routes remain indexed in the manifest',async()=>{
 const routes=await data('routes.json');
 assert.equal(routes.length,18);
 for(const l of ['', '/en','/ar'])for(const p of ['/','/solutions/','/contact/','/legal/','/legal/confidentialite/','/404.html'])assert.ok(routes.includes(l+p));
});
test('all legacy routes are mapped to valid documents and exact anchors',async()=>{
 const map=await data('redirect-map.json'),cf=await readFile('dist/_redirects','utf8');
 assert.equal(Object.keys(map).length,183);
 for(const [old,u] of Object.entries(map)){
  const [route,id]=u.split('#');
  assert.ok(cf.includes(old+' '+u+' 301\n'));
  const page=await readFile('dist'+route+'index.html','utf8');
  if(id)assert.ok(page.includes('id="'+id+'"'),u);
  await assert.rejects(access('dist'+old+'index.html'));
 }
});
test('contact contains no collection and never claims that an email has been sent',async()=>{
 for(const l of ['', '/en','/ar']){
   const page=await readFile('dist'+l+'/contact/index.html','utf8');
   assert.match(page,/mailto:contact@naxa\.cm/);
   assert.match(page,/mailto:support@naxa\.cm/);
   assert.doesNotMatch(page,/<form |password|message envoyé|sent successfully/i);
 }
});

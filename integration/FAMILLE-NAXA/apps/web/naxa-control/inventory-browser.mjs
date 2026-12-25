import {build} from 'esbuild';
import {chromium} from 'playwright';
import {strict as assert} from 'node:assert';
const code=`
import React from 'react';
import {createRoot} from 'react-dom/client';
import Panel from './src/IntegrationInventoryPanel.tsx';
const root=createRoot(document.getElementById('root'));
window.renderScope=(token,app)=>root.render(<Panel token={token} app={app} api={window.api}/>);
`;
await build({stdin:{contents:code,loader:'tsx',resolveDir:process.cwd()},bundle:true,outfile:'inventory.js'});
const browser=await chromium.launch();
try{
 const p=await browser.newPage();p.setDefaultTimeout(7000);
 const errors=[];p.on('pageerror',e=>errors.push(e.message));
 await p.route('**/*',r=>r.request().url()==='http://localhost/'?r.fulfill({contentType:'text/html',body:'<div id="root"></div>'}):r.abort());
 await p.goto('http://localhost/');await p.addScriptTag({path:'inventory.js'});
 await p.evaluate(()=>{
  const items=['grillad','widemeet'].map(code=>({product:code,code,app_id:'id-'+code,registry_status:'active',native_sources:[],kyc_policy_present:null,central_plan_present:null,ba_mapping_present:null,recent_portfolio_projection:null,native_provision_record_present:null}));
  window.api={integrationInventory:async token=>{
    if(token==='revoked')throw Error('denied');
    return {version:1,observed_at:new Date().toISOString(),items};
   },centralOverview:async(token,code)=>new Promise(resolve=>window.complete=()=>{window.complete=null;resolve(code==='grillad'?{organizations:11}:{rooms:42})})};
  window.renderScope('a','id-grillad');
 });
 const read=async name=>{await p.getByText('Actualiser les indicateurs '+name).click();await p.waitForFunction(()=>!!window.complete)};
 const assertBlank=async()=>assert.equal(await p.locator('dd').count(),0);
 await read('GrillaD');
 assert.equal(await p.locator('tbody tr').count(),1);
 await p.evaluate(()=>window.renderScope('b','id-widemeet'));await p.getByText('Actualiser les indicateurs WideMeet').waitFor();
 await p.evaluate(()=>window.complete());await assertBlank();
 assert.doesNotMatch(await p.locator('tbody').innerText(),/grillad/i);
 await read('WideMeet');
 await p.evaluate(()=>{window.dispatchEvent(new Event('pagehide'));window.complete()});await assertBlank();
 await read('WideMeet');await p.evaluate(()=>window.complete());await p.locator('dd').waitFor();
 assert.equal(await p.locator('dd').innerText(),'42');
 await p.evaluate(()=>window.dispatchEvent(new Event('pagehide')));await p.locator('dd').waitFor({state:'detached'});
 await p.evaluate(()=>window.renderScope('revoked',''));await p.getByText(/Diagnostic indisponible/).waitFor();await assertBlank();
 await p.evaluate(()=>window.renderScope('',''));await p.locator('section').waitFor({state:'detached'});assert.deepEqual(errors,[]);
 console.log('ADMIN_INVENTORY_SCOPE_OK');
}finally{await browser.close()}

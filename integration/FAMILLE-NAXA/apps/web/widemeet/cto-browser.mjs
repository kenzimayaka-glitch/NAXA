import {build} from 'esbuild';
import {chromium} from 'playwright';
import {strict as assert} from 'node:assert';
import {execFileSync} from 'node:child_process';
import {writeFile} from 'node:fs/promises';
const code=`
import React from 'react';
import {createRoot} from 'react-dom/client';
import {WideMeetCentral} from './admin-console/src/WideMeetCentral.tsx';
import {createMinutesPdf} from './widemeet/src/minutes-pdf.mjs';
const root=createRoot(document.getElementById('root'));
window.renderAs=(token,access)=>root.render(<WideMeetCentral token={token} access={access} client={window.client}/>);
window.pdf=createMinutesPdf;
`;
await build({stdin:{contents:code,loader:'tsx',resolveDir:process.cwd()},bundle:true,outfile:'bundle.js',plugins:[{name:'no-media-in-synthetic-ticket',setup(b){
 b.onResolve({filter:/SupportMediaPanel$/},()=>({path:'media',namespace:'fixture'}));
 b.onLoad({filter:/.*/,namespace:'fixture'},()=>({contents:'export function SupportMediaPanel(){ throw Error("unexpected media request") }'}));
}}]});
await build({entryPoints:['widemeet/src/MinutesPanel.tsx'],bundle:false,write:false});
const browser=await chromium.launch();
try{
 const p=await browser.newPage();p.setDefaultTimeout(8000);
 const errors=[];p.on('pageerror',e=>errors.push(e.message));
 await p.route('**/*',r=>r.request().url()==='http://localhost/'?r.fulfill({contentType:'text/html',body:'<div id="root"></div>'}):r.abort());
 await p.goto('http://localhost/');await p.addScriptTag({path:'bundle.js'});
 const data={recipient_name:'Mina',version_id:'v2',verification_id:'v2',version:2,room_id:'A',approved_at:'2026-12-25T10:00:00Z',published_at:'2026-12-25T11:00:00Z',body:'Intro'};
 for(const invalid of [{recipient_name:' '},{body:''},{version:0},{verification_id:null},{room_id:'B'},{published_at:'2026-12-24T11:00:00Z'},{approved_at:null},{version_id:'v3',verification_id:'v3'},{revoked_at:data.published_at},{status:'revoked'},{state:'revoked'},{revoked:true}]){
  assert.equal(await p.evaluate(d=>window.pdf(d,'fr','v2','A').then(()=>false,e=>e.message),{...data,...invalid}),'INVALID_EXPORT');
 }
 for(const lang of ['fr','en']){
  const encoded=await p.evaluate(async({data,lang})=>{
   const blob=await window.pdf({...data,body:'Introduction\n'+'Point important\n'.repeat(160)+'FIN2026'},lang,'v2','A');
   return await new Promise(resolve=>{const r=new FileReader();r.onload=()=>resolve(r.result.split(',')[1]);r.readAsDataURL(blob)});
  },{data,lang});
  const path=lang+'.pdf';await writeFile(path,Buffer.from(encoded,'base64'));
  const pages=execFileSync('pdftotext',[path,'-'],{encoding:'utf8'}).split('\f').filter(s=>s.trim());
  assert.ok(pages.length>=3);assert.ok(pages.every(s=>s.includes('Mina')&&s.includes(lang==='fr'?'Compte rendu':'Meeting minutes')));
  assert.ok(pages.at(-1).includes('FIN2026'));console.log('PDF',lang,pages.length,'pages');
 }
 await p.evaluate(()=>{
  const id='10000000-0000-4000-8000-000000000001';
  window.client={widemeet:async(token,action)=>{
   if(action==='support-queue')return {items:[{id,subject:'File '+token,assigned:true}]};
   if(action==='support-read'&&token==='A')return new Promise(resolve=>window.finish=()=>resolve({id,subject:'Privé A',status:'assigned'}));
   if(action==='support-read')return {id:id.slice(0,-1)+'2',subject:'Autre ticket',status:'assigned'};
   throw Error('Unexpected action');
  }};
  window.renderAs('A',{agent:true});
 });
 await p.getByText('Ouvrir').click();await p.waitForFunction(()=>!!window.finish);
 await p.evaluate(()=>window.renderAs('B',{agent:true}));
 await p.getByText('File B').waitFor();await p.evaluate(()=>window.finish());
 await p.getByText('Ouvrir').click();await p.getByRole('alert').waitFor();
 assert.doesNotMatch(await p.locator('body').innerText(),/Privé A|File A|Autre ticket/);
 await p.evaluate(()=>window.renderAs('B',{agent:false}));await p.locator('section').waitFor({state:'detached'});
 assert.deepEqual(errors,[]);console.log('CENTRAL_SESSION_AND_TICKET_OK');
}finally{await browser.close()}

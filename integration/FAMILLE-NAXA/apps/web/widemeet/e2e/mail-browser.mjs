import assert from 'node:assert/strict';
import {build} from 'esbuild';
import {chromium} from 'playwright';

const {outputFiles}=await build({stdin:{contents:
  "import React from 'react'; import {createRoot} from 'react-dom/client'; import {WorkMail} from './src/WorkMail';"+
  "const root=createRoot(document.querySelector('main')); const now=Date.now();"+
  "const session={member_id:'owner',device_id:'device',access_token:'example-only-opaque-value',observed_wall:now,observed_mono:performance.now(),server_now:now,expires_at:now+300000,active_workspace_id:'one',workspaces:[{id:'one',enabled:true}]};"+
  "root.render(<WorkMail base='https://mail.invalid/widemeet-auth' session={session} locale='fr' onBack={()=>root.unmount()}/>);",
  resolveDir:process.cwd(),loader:'tsx'},bundle:true,write:false,define:{'import.meta.env.VITE_WIDEMEET_CHAT_MEDIA_ENABLED':'"false"'}});
const browser=await chromium.launch();
try {
 const page=await browser.newPage({viewport:{width:360,height:780},locale:'fr-FR'});
 page.setDefaultTimeout(7000);
 const errors=[],requests=[],messages=[];
 let revoked=false,hideFirst=true;
 page.on('pageerror',e=>errors.push(e.message));
 await page.route('**/*',async route=>{
   const req=route.request();
   if(req.isNavigationRequest()&&req.url()==='https://mail.invalid/')return route.fulfill({contentType:'text/html',body:'<!doctype html><main></main>'});
   if(req.url()!=='https://mail.invalid/widemeet-auth/identity'||req.method()!=='POST')return route.abort();
   const {action,data}=req.postDataJSON();requests.push(action);
   if(revoked)return route.fulfill({status:403,json:{error:'forbidden'}});
   if(action==='center-contacts')return route.fulfill({json:{items:[{member_id:'bob',display_name:'Bob'},{member_id:'cecile',display_name:'Cécile'}]}});
   if(action==='center-thread'){
     if(hideFirst&&messages.length){hideFirst=false;return route.fulfill({status:503,json:{error:'retry'}})}
     return route.fulfill({json:{items:messages.filter(m=>m.recipient_id===data.peer_id)}});
   }
   if(action==='center-send'){
     messages.push({sender_id:'owner',recipient_id:data.peer_id,body:data.body,created_at:new Date().toISOString(),id:data.message_id});
     return route.fulfill({json:{sent:true}});
   }
   return route.abort();
 });
 await page.goto('https://mail.invalid/');await page.addScriptTag({content:outputFiles[0].text});
 const button=name=>page.getByRole('button',{name,exact:true});
 await page.getByLabel('Destinataire').selectOption('bob');
 await page.getByLabel('Objet',{exact:true}).fill('Réunion');
 await page.getByLabel('Texte',{exact:true}).fill('Compte rendu interne');
 await button('Envoyer').click();
 await button('Vérifier sans renvoyer').click();
 await page.getByText('Envoi confirmé par le serveur.').waitFor();
 assert.equal(requests.filter(x=>x==='center-send').length,1);
 assert.equal(messages[0].body,'[WideMeet Mail/1]\nRéunion\n\nCompte rendu interne');
 await button('Archiver').click();
 await page.getByLabel('Dossier').selectOption('archive');
 await button('Transférer le texte').click();
 assert.equal(await page.getByLabel('Destinataire').inputValue(),'');
 await page.getByLabel('Destinataire').selectOption('cecile');
 assert.equal(await page.getByLabel('Destinataire').inputValue(),'cecile');
 assert.equal(await page.getByRole('textbox',{name:'Texte',exact:true}).inputValue(),'Compte rendu interne');
 assert.equal(messages.length,1);
 await button('Effacer le brouillon').click({trial:true});
 page.once('dialog',d=>d.accept());await button('Effacer le brouillon').click();
 await page.getByLabel('Destinataire').selectOption('bob');
 assert.equal(await page.getByLabel('Dossier').inputValue(),'all');
 assert.equal(await page.locator('article').count(),0);
 await page.getByLabel('Dossier').selectOption('archive');
 await page.getByRole('heading',{name:'Réunion'}).waitFor();
 revoked=true;
 await button('Actualiser').click();
 await page.getByText(/Accès ou résultat/).waitFor();
 assert.equal(await page.locator('article').count(),0);
 assert.deepEqual(errors,[]);
 console.log('PASS WM09 Chromium, partial receipt, unique write, explicit forwarding, session archive and scope revocation');
}finally{await browser.close()}

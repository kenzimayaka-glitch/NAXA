import {build} from 'esbuild';
import assert from 'node:assert/strict';
import {chromium} from 'playwright-core';
import path from 'node:path';
import {readFileSync} from 'node:fs';
import {execFileSync} from 'node:child_process';

const family='../../integration/FAMILLE-NAXA';
const qualify=family+'/docs/loyable/qualification/';
const read=file=>readFileSync(file,'utf8');
assert.equal(process.env.RUNNER_ENVIRONMENT,'github-hosted');
assert.equal(process.env.PGHOST,process.env.RUNNER_TEMP+'/cinq-duo');
function db(input){
 return execFileSync('psql',['-XAtq','-v','ON_ERROR_STOP=1'],{input,encoding:'utf8'}).trim();
}
const sql=s=>"'"+String(s).replaceAll("'","''")+"'";
const seed=read(qualify+'n4/test.sql').split(' -- Execute payment RPCs')[0]
assert.ok(seed.includes("reference','TEST-01'")&&!seed.includes('end $ly$;'))
db([
 "create role anon; create role authenticated; create role service_role nologin bypassrls; create schema auth; create table auth.users(id uuid primary key);",
 "create function auth.uid() returns uuid language sql stable as $$select null::uuid$$;",
 "create function auth.jwt() returns jsonb language sql stable as $$select '{}'::jsonb$$;",
 ...['n1-auth','n2','n3','n4'].map(level=>read(qualify+level+'/schema.sql')),
 'create table fixture(info jsonb);',seed,read('loyable.sql')
].join('\n'))
const ids=JSON.parse(db('select info from fixture'))
console.log('PASS LOYABLE abonnement à 72 h + 1 s, à 72 h, rappel unique et lu, retrait à expiration, renouvellement sans rétablir l’ancien QR')
console.log('PASS LOYABLE deux paiements 20000 + 30000, dernier rejoué, quittance unique, bailleur et locataire, autre appareil refusé')

// Isoler les quatre fonctions de l'application sans démarrer sa connexion distante.
const src=read(family+'/apps/web/naxa-services/src/main.tsx')
const extract=(from,to)=>{
 const a=src.indexOf('  '+from),b=src.indexOf('  '+to,a+1)
 assert.ok(a>=0&&b>a,from)
 return src.slice(a,b)
}
const commands=[
 extract('async function submitWebBusinessEvent(', 'async function submitModuleOperation('),
 extract('function sharedOperationSiteId(', 'async function createCashRegister('),
 extract('async function createCashSale(', 'async function transitionWebAppointment(')
].join('\n')
const bundle=await build({stdin:{loader:'tsx',resolveDir:process.cwd(),contents:read('ecrans.tsx').replace('/* COMMANDES */',()=>commands)},bundle:true,write:false,nodePaths:[path.resolve('node_modules')]})
const browser=await chromium.launch({executablePath:process.env.CHROME_BIN,headless:true})
const errors=[]
const ly=family+'/apps/web/loyable/public'
let mode='valid'
const readQR=()=>db('select code from ly_auth_landlord_qr where active and ly_bill_active(org_id);')
const owner=[ids.owner,ids.org,ids.device].map(sql).join(',')
async function screen(name){
 const page=await browser.newPage({timezoneId:'Africa/Douala'})
 page.setDefaultTimeout(9000)
 page.on('pageerror',e=>{errors.push(e.message);console.error(e.message)})
 const origin='https://'+name+'.invalid'
 await page.route('**/*',async route=>{
  const req=route.request(),url=new URL(req.url())
  if(url.origin!==origin)return route.abort()
  if(req.resourceType()==='document')return route.fulfill({contentType:'text/html',body:'<meta charset="utf-8"><main id="app"></main>'})
  if(name!=='owner')return route.abort()
  if(['/loyable-logo.jpg','/naxa-sticker-logo.png','/loyable-sticker-v2.png'].includes(url.pathname))return route.fulfill({path:ly+url.pathname})
  if(req.method()!=='POST')return route.abort()
  try{
   const body=req.postDataJSON()
   assert.equal(url.pathname,'/session/'+body.action)
   assert.equal(body.app_code,'loyable')
   if(body.action==='property_receipt'){
    assert.equal(body.lookup_id,ids.lookup)
    const receipt=JSON.parse(db('select ly_property_receipt_read('+owner+','+sql(ids.lookup)+');'))
    if(mode==='wrong')receipt.lookup_id=ids.device
    if(mode==='unpaid'){receipt.paid=20000;receipt.remaining=30000;receipt.period_settled=false}
    return route.fulfill({json:{receipt}})
   }
   assert.ok(['landlord_qr_status','landlord_qr_revoke','landlord_qr_generate'].includes(body.action))
   const op=body.action.slice('landlord_qr_'.length)
   if(op!=='status'){
    const code=db('select ly_auth_landlord_qr_change('+sql(ids.owner)+','+sql(op)+');')
    assert.ok(code)
    if(op==='revoke')return route.abort('connectionreset')
   }
   return route.fulfill({json:{code:readQR()||null,funding_mode:'unconfirmed',sticker_name:null}})
  }catch(e){errors.push(e.message);console.error(e.message);return route.abort()}
 })
 await page.goto(origin+'/'+name)
 await page.addScriptTag({content:bundle.outputFiles[0].text})
 return page
}
const button=(page,name)=>page.getByRole('button',{name,exact:true})
const waitFor=async condition=>{
 for(let i=0;i<80;i++){if(await condition())return;await new Promise(r=>setTimeout(r,75))}
 throw Error('Action non observée')
}
try{
 const page=await screen('owner')
 const qr=page.locator('#vp-landlord-qr')
 await qr.getByText(ids.qr,{exact:false}).waitFor()
 await button(qr,'Désactiver le QR').click()
 await button(qr,'Désactiver le QR').last().click()
 await qr.getByText('Impossible de traiter la demande.').waitFor()
 assert.equal(readQR(),'')
 assert.equal(await qr.locator('img,a[download]').count(),0)
 assert.equal(await qr.getByText(ids.qr,{exact:false}).count(),0)
 await button(qr,'Actualiser').click()
 await button(qr,'Générer mon QR bailleur').click()
 await button(qr,'Désactiver le QR').waitFor()
 assert.ok(readQR()&&readQR()!==ids.qr)
 await qr.getByText(readQR(),{exact:false}).waitFor()
 console.log('PASS LOYABLE révocation avec réponse perdue, masquage puis réactivation par un code différent')

 const archive=page.locator('section').filter({has:page.locator('input')})
 const field=archive.locator('input')
 await field.fill(ids.lookup)
 for(const kind of ['wrong','unpaid','valid']){
  mode=kind
  await button(archive,'Retrouver la quittance').click()
  if(kind!=='valid'){
   await archive.getByRole('alert').waitFor()
   assert.equal(await archive.locator('img').count(),0)
   assert.equal(await archive.locator('button').count(),1)
   await field.fill('')
   await field.fill(ids.lookup)
  }
 }
 await archive.locator('img').waitFor()
 const download=page.waitForEvent('download')
 await button(archive,'Télécharger la quittance (PDF)').click()
 const file=await download
 assert.match(file.suggestedFilename(),/^LOYABLE_Quittance_.*\.pdf$/)
 assert.equal(readFileSync(await file.path()).subarray(0,5).toString(),'%PDF-')
 await field.fill(ids.device)
 assert.equal(await archive.locator('img').count(),0)
 assert.equal(await archive.locator('button').count(),1)
 console.log('PASS LOYABLE PDF de quittance archivée, identifiant étranger et versement partiel refusés, purge au changement')
 await page.close()

 const p=await screen('cash')
 const label=t=>p.getByLabel(t)
 const close=button(p,"Clôturer et calculer l'écart")
 const sale=button(p,'Enregistrer la vente comptant')
 const amount=label('Montant compté à la clôture (FCFA)')
 const stock=label('Article en stock (facultatif)')
 await amount.fill('20000')
 await label('Désignation vendue').fill('Ancienne vente')
 await stock.selectOption('soap')
 assert.equal(await stock.locator('option[value=other]').count(),0)
 await label('Registre à clôturer').selectOption('B')
 assert.equal(await amount.inputValue(),'')
 assert.equal(await label('Désignation vendue').inputValue(),'')
 assert.equal(await stock.inputValue(),'')
 await amount.fill('3500')
 await p.evaluate(()=>window.render(true,2))
 await waitFor(async()=>await amount.inputValue()==='')
 await amount.fill('0.5')
 assert.ok(await close.isDisabled())
 await stock.selectOption('soap')
 await label('Désignation vendue').fill('Nettoyage')
 await label('Total encaissé (FCFA)').fill('3500')
 await label('Quantité sortie').fill('1.25')
 await p.evaluate(()=>window.render(false,2))
 await waitFor(()=>sale.isDisabled())
 await p.evaluate(()=>window.render(true,2))
 await waitFor(()=>sale.isEnabled())
 await p.context().setOffline(true)
 assert.equal(await p.evaluate(()=>navigator.onLine),false)
 await sale.click()
 await waitFor(async()=>await p.evaluate(async()=>(await window.events()).length===1))
 await amount.fill('3500')
 await close.click()
 await waitFor(async()=>await p.evaluate(async()=>(await window.events()).length===2))
 await label('Registre à clôturer').selectOption('A')
 await label('Registre à clôturer').selectOption('B')
 await amount.fill('3500')
 assert.ok(await close.isDisabled()&&await sale.isDisabled())
 assert.equal(await p.evaluate(async()=>(await window.isolated()).length),0)
 const records=await p.evaluate(()=>window.events())
 const payloads=records.map(x=>JSON.parse(x.payload)).sort((a,b)=>a.action_code.localeCompare(b.action_code))
 assert.deepEqual(payloads.map(x=>x.action_code),['cash_session.closed','sale.created'])
 assert.ok(payloads.every(x=>x.site_id==='site-A'&&x.payload.cash_session_id==='B'))
 assert.equal(payloads[0].payload.counted_close_xaf,3500)
 assert.equal(payloads[1].payload.inventory_item_id,'soap')
 assert.equal(payloads[1].payload.stock_quantity,1.25)
 console.log('PASS SERVICES changement de caisse et de révision, article retiré et autre site bloqués, vente et clôture unique en IndexedDB hors ligne')
 await p.context().setOffline(false)
 await p.reload()
 await p.addScriptTag({content:bundle.outputFiles[0].text})
 const [first,again,stale]=await p.evaluate(()=>window.retry())
 assert.equal(first.length,2)
 assert.deepEqual(first,again)
 assert.match(stale,/STALE_QUEUE_LEASE/)
 const resumed=await p.evaluate(()=>window.events())
 assert.equal(resumed.length,2)
 assert.ok(resumed.every(x=>x.state==='acknowledged'))
 console.log('PASS SERVICES rechargement, mêmes événements après expiration de la réservation, ancien accusé refusé, deux confirmations simulées')
 assert.deepEqual(errors,[])
}finally{await browser.close()}

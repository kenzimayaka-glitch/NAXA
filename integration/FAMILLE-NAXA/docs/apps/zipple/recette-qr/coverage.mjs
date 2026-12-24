import {build} from 'esbuild'
import assert from 'node:assert/strict'
import {writeFile} from 'node:fs/promises'
export async function qualify(browser,out){
 const host='http://127.0.0.1:4173'
 const bundle=await build({stdin:{loader:'tsx',resolveDir:process.cwd()+'/apps/web/zipple/src/business',contents:`
 import React from 'react'
 import {createRoot} from 'react-dom/client'
 import {GuestWorkspace} from './GuestWorkspace'
 createRoot(document.getElementById('root')).render(<GuestWorkspace base="" qr={'a'.repeat(64)} collaborationCandidate/>)
 `},bundle:true,write:false,format:'iife',loader:{'.css':'empty'},define:{'process.env.NODE_ENV':'"production"'},plugins:[{name:'isolated-client',setup(b){
 b.onResolve({filter:/client$/},a=>a.importer.endsWith('GuestWorkspace.tsx')?{path:'only',namespace:'mock'}:undefined)
 b.onLoad({filter:/.*/,namespace:'mock'},()=>({contents:'export class BusinessRequestError extends Error{}; export const businessRequest=(_,action,body)=>window.fixture(action,body)'}))
 }}]})
 const results=[],errors=[]
 for(const [key,name,tab,category,post] of [
 ['chef','Ndolé','Atelier du chef','Plats','kitchen'],['snack','Frites','Snack Builder · Comptoir','Accompagnements','snack'],['grill','Poulet braisé','Snack Builder · Grillades','Grillades','kitchen'],['salad','Laitue','Salad Builder','Salades','kitchen'],['bar','Jus naturel','Comptoir virtuel','Boissons','bar'],['table','Riz','Atelier du chef','Plats','kitchen']]){
 const ctx=await browser.newContext({viewport:{width:412,height:915},reducedMotion:'reduce',serviceWorkers:'block'})
 const page=await ctx.newPage()
 page.setDefaultTimeout(6000)
 const steps=[]
 const pass=s=>steps.push(s)
 try{
 const css=((await (await ctx.request.get(host)).text()).match(/<link[^>]+rel="stylesheet"[^>]*>/g)||[]).join('')
 await ctx.route('**/*',r=>r.request().url()===host+'/test'?r.fulfill({contentType:'text/html',body:'<!doctype html><meta charset="utf-8">'+css+'<strong>Recette isolée · aucun débit</strong><div id="root"></div>'}):r.request().url().startsWith(host+'/')?r.continue():r.abort())
 await page.goto(host+'/test')
 await page.addInitScript(({name,key,category,post})=>{
 const option=(component_id,name,delta_xaf,available=true)=>({component_id,name,delta_xaf,available})
 const menu={site_id:'site',table_session_id:'session',site_name:'Recette isolée',table_label:'Table A',channel:'table',space:key==='snack'?'snack_bar':'restaurant',menu:[{id:'sample',name,post,category,sale_unit:'portion',price_xaf:1000,available:true,groups:[{id:'variant',name:'Variante',required:true,options:[option('base','Standard',0),option('large','Grande',200),option('sold','Épuisée',100,false)]},{id:'extra',name:'Supplément',required:false,options:[option('add','Option test',100)]}]}]}
 menu.menu.push({id:'empty',name:'Article indisponible',post,category,sale_unit:'portion',price_xaf:1000,available:false,groups:[]})
 window.sent=[];window.modes=[]
 window.fixture=async(a,b)=>{
 if(a==='guest_open')return {guest_token:'local',menu}
 if(a==='guest_menu')return {data:menu}
 if(a==='guest_collaboration_admission')return {data:{enabled:true,approved:true}}
 if(a==='guest_collaboration_select'){if(b.mode)window.modes.push(b.mode);return {data:{mode:window.modes.at(-1)??null,can_order:!!window.modes.length}}}
 if(a==='guest_order_create'){window.sent.push(b);return {data:{id:'demo',number:1,total_xaf:1200,lines:[],status:'received'}}}
 if(a==='guest_grillad_ticket'){window.consent=b.consent;return {data:{url:'https://grillad.pages.dev/#table='+'b'.repeat(64),expires_at:new Date(Date.now()+60000).toISOString(),partner_count:2}}}
 if(a==='guest_collaboration_bill')return {data:window.sent.length?{enabled:true,mode:window.modes.at(-1),organizer:true,order_count:1,paid_count:0,ordered_total_xaf:1200,own_orders:[{id:'demo',number:1,total_xaf:1200,status:'received',payment_status:'unpaid'}],groups:[]}:{enabled:false}}
 return {data:null}
 }
 },{name,key,category,post})
 await page.reload()
 const button=(where,name)=>where.getByRole('button',{name,exact:true})
 for(const [mode,title] of [['M1','Commander ensemble'],['M2','Commander séparément'],['M3','Commander pour tout le groupe']]){
 await page.evaluate(()=>{window.modes=[];window.sent=[]})
 if(mode!=='M1'){await page.evaluate(()=>{localStorage.clear();sessionStorage.clear()});await page.reload()}
 await page.addScriptTag({content:bundle.outputFiles[0].text})
 await button(page,'Voir la carte').click()
 await page.getByRole('button',{name:new RegExp(title)}).click()
 await page.waitForFunction(m=>window.modes.includes(m),mode)
 if(mode==='M1'){
 const empty=page.locator('#zp-menu-item-empty input[type=number]')
 await empty.waitFor()
 assert.ok(await empty.isDisabled())
 assert.equal(await empty.inputValue(),'0')
 pass('unavailable')
 }
 const exp=page.getByRole('group',{name:'Expériences de la carte'})
 await exp.getByRole('button',{name:new RegExp(tab)}).click()
 const qty=page.locator('#zp-menu-item-sample input[type=number]')
 await qty.fill('1')
 const studio=page.locator('#zp-menu-item-sample .zp-guest-studio')
 await studio.waitFor()
 const opts=studio.locator('.zp-studio-options')
 const choose=text=>opts.getByRole('button',{name:new RegExp(text)})
 const send=button(page,'Confirmer ma commande')
 const amount=async n=>assert.equal((await page.locator('.zp-guest-total strong').innerText()).replace(/\s/g,''),n+'FCFA')
 assert.ok(await send.isDisabled());assert.ok(await choose('Épuisée').isDisabled())
 await choose('Standard').click();await amount(1000)
 await choose('Grande').click();await amount(1200)
 await choose('Option test').click();await amount(1300)
 if(mode==='M1'){
 pass('options')
 const partner=page.getByRole('region',{name:'GrillaD Connect',exact:true})
 assert.equal(await page.evaluate(()=>window.consent),undefined)
 if(key==='snack'){
 assert.equal(await partner.count(),1)
 await partner.getByRole('button',{name:'Autoriser l’accès aux grillades partenaires',exact:true,disabled:false}).click()
 await partner.locator('a[href^="https://grillad.pages.dev/"]').waitFor()
 assert.equal(await partner.locator('a[href^="https://grillad.pages.dev/"]').getAttribute('href'),'https://grillad.pages.dev/#table='+'b'.repeat(64))
 assert.equal(await page.evaluate(()=>window.consent),true)
 }else assert.equal(await partner.count(),0)
 pass('partner')
 await qty.fill('2');await amount(2600)
 await button(page,'Détail').click()
 const basket=page.getByRole('dialog',{name:'Mon panier'})
 await basket.waitFor()
 assert.ok((await basket.innerText()).includes(name))
 if(key==='table')await button(basket,'Voir ma table').click()
 const scene=key==='table'?basket.locator('[data-scene=table]'):studio.locator('.zp-immersive')
 if(key!=='table')await button(basket,'Modifier').click()
 await button(scene,'Explorer en 3D').click()
 const canvas=scene.locator('canvas[data-render-ready=true]')
 await canvas.waitFor()
 assert.ok(Number(await canvas.getAttribute('data-product-volumes'))>0)
 await canvas.scrollIntoViewIfNeeded()
 await page.waitForTimeout(400)
 const initial=await canvas.screenshot({path:out+'/'+key+'-built.png'})
 const action=key==='bar'?'Vue de dessus':'Vue éclatée'
 await button(scene,action).click();await page.waitForTimeout(500)
 assert(!(await canvas.screenshot({path:out+'/'+key+'-changed.png'})).equals(initial))
 await button(scene,key==='bar'?'Perspective':'Réassembler').click();await page.waitForTimeout(500)
 assert((await canvas.screenshot({path:out+'/'+key+'-returned.png'})).equals(initial))
 if(key==='table')await button(basket,'Modifier').click()
 await qty.fill('1');await amount(1300)
 pass('scene')
 }
 await choose('Sans option').click();await amount(1200)
 if(mode==='M1'){
 await exp.getByRole('button',{name:/Toute la carte/}).click()
 await button(page.getByRole('group',{name:'Présentation de la carte'}),'Carte classique').click()
 await amount(1200)
 assert.equal(await page.getByLabel(name+' · Variante',{exact:true}).inputValue(),'large')
 await exp.getByRole('button',{name:new RegExp(tab)}).click()
 await amount(1200);pass('classic')
 }
 await send.click()
 await page.waitForFunction(()=>window.sent.length===1)
 const lines=await page.evaluate(()=>window.sent[0].lines)
 assert.equal(lines.length,1);assert.equal(lines[0].qty,1)
 assert.deepEqual(lines[0].choices,[{group_id:'variant',component_id:'large'}])
 await page.locator('.zp-bill-status').getByText({M1:/Addition commune/,M2:/Addition individuelle/,M3:/Règlement par l’organisateur/}[mode]).waitFor({timeout:12000})
 assert.equal(await page.locator('.zp-bill-status').count(),1)
 await page.locator('.zp-bill-status').screenshot({path:out+'/'+key+'-'+mode+'.png'})
 pass(mode)
 }
 }catch(e){errors.push(key);console.error('CASE_ERROR',key,steps,String(e.message).slice(0,225),e.stack.split('\n').find(x=>x.includes('coverage.mjs')));await page.screenshot({path:out+'/'+key+'-error.png'})}
 finally{results.push({key,steps});await writeFile(out+'/cases.json',JSON.stringify(results,null,2));await ctx.close()}
 }
 assert.deepEqual(errors,[])
}

import {chromium} from 'playwright'
import assert from 'node:assert/strict'
import {studioGuests} from '../web/rtc.mjs'
const guests=[1,2,3].map(seat=>({viewer:'guest'+seat,state:'live',seat,confirmed:true,invited:true,muted:false,video:true}))
const room={name:'Plateau',active:true,id:'room',guests}
assert.deepEqual(studioGuests(room),guests)
for(const diff of [{seat:1},{viewer:'guest1'},{seat:0},{seat:4}]){
 assert.deepEqual(studioGuests({...room,guests:[guests[0],{...guests[1],...diff}]}),[])
}
assert.deepEqual(studioGuests({...room,guests:[...guests,{...guests[0],seat:4}]}),[])
assert.deepEqual(studioGuests({...room,guests:[{...guests[0],invited:false},...guests.slice(1)]}),guests.slice(1))
console.log('Studio snapshots confirmed: 7')
const browser=await chromium.launch()
try{
 const page=await browser.newPage()
 page.setDefaultTimeout(7000)
 await page.route('**/web/config.mjs',route=>route.fulfill({contentType:'text/javascript',body:"export const endpoint='https://mock.invalid',key='test'"}))
 await page.goto('http://127.0.0.1:8123/web/')
 await page.evaluate(async room=>{
  const {mountRegie}=await import('/my-naxa/regie.mjs')
  const root=document.createElement('div')
  document.body.replaceChildren(root)
  const ordinary=window.fetch
  window.confirm=()=>true
  window.commands=[];window.reads=0;window.blockNext=false;window.confirmedClosed=false
  window.fetch=async(url,options)=>{
   if(!String(url).startsWith('https://mock.invalid/'))return ordinary(url,options)
   if(url.endsWith('tv_direct')){window.commands.push(JSON.parse(options.body));return new Response(null,{status:204})}
   if(url.endsWith('tv_signal')){window.reads++;return Response.json({})}
   if(window.blockNext){
    window.blockNext=false
    return new Promise(resolve=>{window.release=()=>resolve(Response.json([room]))})
   }
   return Response.json([window.confirmedClosed?{...room,active:false,guests:[]}:room])
  }
  window.finish=mountRegie(root,async()=>'test')
 },room)
 const refresh=page.getByRole('button',{name:'Actualiser',exact:true})
 const stop=page.getByRole('button',{name:'Arrêt d’urgence'})
 await stop.waitFor()
 await page.waitForFunction(()=>window.reads===3)
 await page.evaluate(()=>{window.blockNext=true})
 await refresh.click()
 await page.waitForFunction(()=>typeof window.release==='function')
 await stop.click()
 await page.getByText('Arrêt non confirmé. Flux local coupé.').waitFor()
 await page.evaluate(async()=>{window.release();await new Promise(r=>setTimeout(r,50))})
 assert.equal(await stop.count(),0)
 assert.equal(await page.evaluate(()=>window.reads),3)
 assert.deepEqual(await page.evaluate(()=>window.commands),[{p_room:'room',p_command:'stop',p_guest:null}])
 await page.evaluate(()=>{window.confirmedClosed=true})
 await refresh.click()
 await page.getByText('Ouvrir les demandes').waitFor()
 await page.evaluate(()=>window.finish())
 assert.equal(await page.locator('video').count(),0)
 console.log('Studio emergency stop: 3 guests, old read rejected, closure confirmed')
}finally{await browser.close()}

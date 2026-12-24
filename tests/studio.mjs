import {chromium} from 'playwright'
import assert from 'node:assert/strict'
const browser=await chromium.launch()
try{
const studio=await browser.newPage()
 await studio.route('**/web/config.mjs',route=>route.fulfill({contentType:'text/javascript',body:"export const endpoint='https://mock.invalid',key='test'"}))
 await studio.goto('http://localhost:8112/web/')
 await studio.evaluate(async()=>{
   const {mountRegie}=await import('/my-naxa/regie.mjs')
   const root=document.createElement('div');document.body.append(root)
   window.commands=[]
   const guests=Array.from({length:4},(_,i)=>({viewer:'guest'+i,state:i<3?'live':'waiting',seat:i+1,confirmed:true,invited:true}))
   const native=window.fetch
   window.fetch=async(url,options)=>{
     if(!String(url).startsWith('https://mock.invalid/'))return native(url,options)
     if(url.endsWith('tv_direct')){
       window.commands.push(JSON.parse(options.body))
       return new Response(null,{status:204})
     }
     return Response.json([{name:'Studio',active:true,id:'room',guests}])
   }
   window.unmount=mountRegie(root,async()=>'test')
 })
 await studio.getByText('Trois places occupées').waitFor({timeout:7000})
 assert.equal(await studio.getByText(/Admettre en/).count(),0)
 await studio.getByText('Couper le micro').first().click()
 await studio.waitForFunction(()=>window.commands.length===1)
 assert.deepEqual(await studio.evaluate(()=>window.commands[0]),{p_room:'room',p_command:'mute',p_guest:'guest0'})
 await studio.evaluate(()=>window.unmount())
 await studio.close()
}finally{await browser.close()}
import {chromium} from 'playwright'
import assert from 'node:assert/strict'
const browser=await chromium.launch()
try{
 const p=await browser.newPage({serviceWorkers:'block'})
 p.setDefaultTimeout(8000)
 await p.route('**/web/config.mjs',r=>r.fulfill({contentType:'text/javascript',body:"export const endpoint='https://fixture.invalid',key='test'"}))
 let permitted=false
 await p.route('https://fixture.invalid/**',r=>r.fulfill({status:permitted?200:403,json:[{active:true,name:'Studio',id:'a',guests:[]}]}))
 await p.goto('http://localhost:8112/web/')
 await p.evaluate(async()=>{
  const {openStudio}=await import('/my-naxa/host.mjs')
  const element=document.createElement('div');element.id='console';document.body.append(element)
  window.events=[]
  window.connect=()=>openStudio(element,{
    session:async()=>({access_token:'fixture',user:{id:'tester'}}),
    onSessionChange:fn=>{window.logout=()=>fn(null);return ()=>{}},
    publish:async(id,stream,signal)=>{
     window.events.push(['start',id,stream.active])
     signal.addEventListener('abort',()=>window.events.push(['abort']))
     return ()=>window.events.push(['stop'])
    }
  })
 })
 assert.equal(await p.evaluate(()=>connect().then(()=>false,()=>true)),true)
 assert.equal(await p.locator('#console button').count(),0)
 permitted=true
 await p.evaluate(async()=>{await connect()})
 await p.getByText('Prévisualiser et mixer').click()
 assert.deepEqual(await p.evaluate(()=>window.events),[])
 await p.getByText('Mettre à l’antenne').click()
 await p.getByText('À l’antenne',{exact:true}).waitFor()
 await p.evaluate(()=>logout())
 assert.deepEqual(await p.evaluate(()=>window.events),[['start','a',true],['abort'],['stop']])
 assert.equal(await p.locator('#console button').count(),0)
}finally{await browser.close()}
import {chromium} from 'playwright'
import assert from 'node:assert/strict'
const browser=await chromium.launch()
try{
 const page=await browser.newPage()
 await page.goto('http://localhost:8111/')
 page.setDefaultTimeout(5000)
 await page.evaluate(async()=>{
  const {chat}=await import('/chat.mjs')
  let entries=[{id:'1',mine:false,state:'visible',body:'<b>Test</b>'}]
  window.events=[]
  const rpc=async(_,args)=>{
   window.events.push(args.p_command)
   if(args.p_command==='block')entries=[]
   if(args.p_command==='post')entries.push({id:'2',body:args.p_body,mine:true,state:'pending'})
   if(args.p_command==='approve')entries[0].state='visible'
   return entries
  }
  window.closeChat=chat(document.querySelector('#chat'),'a',rpc)
  document.querySelector('main').hidden=false
  window.operator=()=>{closeChat();window.closeChat=chat(document.querySelector('#chat'),'a',rpc,0,true)}
 })
 const action=text=>page.getByRole('button',{name:text,exact:true}).click()
 await page.getByText('<b>Test</b>',{exact:true}).waitFor()
 assert.equal(await page.locator('#chat b').count(),0)
 await action('Signaler');await action('Bloquer')
 await page.fill('#chat input','Message')
 await action('Envoyer')
 await page.getByText(/En attente/).waitFor()
 await page.evaluate(()=>window.operator())
 await action('Approuver')
 await page.waitForFunction(()=>events.includes('approve'))
 assert.ok(await page.evaluate(()=>['report','block','post','approve'].every(e=>events.includes(e))))
}finally{await browser.close()}
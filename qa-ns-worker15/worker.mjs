import {chromium} from 'playwright-core'
import {createServer} from 'node:http'
import assert from 'node:assert/strict'
import {readFileSync} from 'node:fs'
import {randomUUID} from 'node:crypto'
const read=f=>readFileSync(f,'utf8')
const browser=await chromium.launch({executablePath:process.env.CHROME,headless:true,args:['--disable-background-networking','--host-resolver-rules=MAP * ~NOTFOUND, EXCLUDE 127.0.0.1']})
try{
for(const tag of ['before','after']){
 const sw=read(tag+'.js').replace('"__NAXA_SHELL_VERSION__"',JSON.stringify(tag)).replace('["__NAXA_BUILD_ASSETS__"]','["/assets/synthetic.js"]')
 const fragment=randomUUID()
 let preview=0,documentLoads=0,leaked=false
 const server=createServer(async(req,res)=>{
    if(req.url.includes(fragment))leaked=true
    const reply=(mime,data)=>{res.writeHead(200,{'content-type':mime+';charset=utf-8','cache-control':'no-store'});res.end(data)}
    if(req.url==='/sw.js')return reply('application/javascript',sw)
    if(req.url==='/')return reply('text/html','<title>Private workspace</title><main>WORKSPACE</main>')
    if(req.url==='/card/'||req.url==='/card/?via=qr'){
       documentLoads++
       return reply('text/html',read('index.html'))
    }
    if(req.url==='/card/card.js')return reply('text/javascript',read('card.js'))
    if(req.url==='/card/card.css')return reply('text/css',read('card.css'))
    if(req.url==='/api/services/card' && req.method==='POST'){
       let s='';for await(const b of req)s+=b
       const body=JSON.parse(s)
       if(body.action==='preview' && body.invite===fragment && body.app==='naxa-services')preview++
       return reply('application/json',JSON.stringify({brand:'Atelier test',program:'Carte',site:'Site test',unit:100,days:1,target:4,revision:1,metric:'points',benefit:'Test'}))
    }
    if(req.url==='/dashboard'){res.writeHead(404);res.end();return}
    return reply('text/plain','synthetic')
 })
 await new Promise(ok=>server.listen(0,'127.0.0.1',ok))
 const origin='http://127.0.0.1:'+server.address().port
 const ctx=await browser.newContext({viewport:{width:360,height:640}})
 try {
   const p=await ctx.newPage()
   p.setDefaultTimeout(8000)
   await p.goto(origin+'/')
   await p.evaluate(async()=>{await navigator.serviceWorker.register('/sw.js');await navigator.serviceWorker.ready})
   await p.waitForFunction(()=>!!navigator.serviceWorker.controller)
   const cardPath='/card/#'+fragment
   await p.goto(origin+cardPath)
   if(tag==='before'){
     assert.equal(await p.title(),'Private workspace')
     assert.equal(documentLoads,0)
     assert.equal(preview,0)
     console.log('PASS reproduced navigation intercepted by old worker')
   }else{
     await p.locator('#agree').waitFor()
     assert.equal(await p.locator('#brand').textContent(),'Atelier test')
     assert(await p.locator('#join').isDisabled())
     assert.equal(await p.locator('main').getByText('WORKSPACE').count(),0)
     await p.goto(origin+'/card/?via=qr#'+fragment)
     await p.locator('#agree').waitFor()
     assert.equal(documentLoads,2)
     assert.equal(preview,2)
     assert(!leaked)
     const entries=await p.evaluate(async()=> (await (await caches.open('naxa-services-shell-after')).keys()).map(r=>new URL(r.url).pathname))
     assert(entries.includes('/')&&!entries.some(k=>k.startsWith('/card')||k.includes('/api/')))
     console.log('PASS public card under installed worker, consent blank, preview twice, no card cached')
     await ctx.setOffline(true)
     await p.goto(origin+'/dashboard')
     assert.equal(await p.title(),'Private workspace')
     console.log('PASS private shell remains available offline')
   }
 }finally{await ctx.close();server.closeAllConnections();server.close()}
}
}finally{await browser.close()}

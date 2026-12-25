import {chromium} from 'playwright'
import assert from 'node:assert/strict'

const browser=await chromium.launch()
try{
 for(const [lang,record,reminder,remove,reload] of [
  [0,'Enregistrement','Rappel','Retirer','Relire l’agenda'],
  [1,'Recording','Reminder','Remove','Reload schedule'],
  [2,'تسجيل','تذكير','حذف','إعادة تحميل الجدول']
 ]){
  const p=await browser.newPage({serviceWorkers:'block',viewport:{width:360,height:780}})
  p.setDefaultTimeout(7000)
  const errors=[]
  p.on('pageerror',e=>errors.push(e.message))
  await p.route('**/web/config.mjs',r=>r.fulfill({contentType:'text/javascript',body:"export const endpoint='https://test.invalid',key='local'"}))
  await p.addInitScript(()=>{
   const every=window.setInterval.bind(window)
   window.setInterval=(fn,ms,...args)=>{
    if(ms===15000){window.recheck=fn;return -1}
    return every(fn,ms,...args)
   }
   const real=window.fetch
   const channel={id:'c',url:'https://media.invalid/channel',kind:'tv',name:'Station',valid_until:'2099-01-01T00:00:00Z'}
   const slot={id:'s',channel:'c',title:'Journal',recordable:true,starts_at:'2040-01-02T11:00:00Z',ends_at:'2040-01-02T12:00:00Z'}
   const grant={id:'c',valid_until:channel.valid_until,free:true,revoked:false,minimum_age:16}
   const profile={id:'user',app_metadata:{tv_policy:{age_limit:17,grants:[grant]}}}
   window.trace={mode:'normal',writes:[],plans:[],checks:0}
   window.fetch=async(url,options)=>{
    if(!String(url).startsWith('https://test.invalid'))return real(url,options)
    const state=window.trace
    if(url.includes('auth/v1/token'))return Response.json({user:profile,access_token:'synthetic'})
    if(url.includes('auth/v1/user')){
     state.checks++
     if(state.mode==='revoked')return new Response(null,{status:401})
     if(state.mode==='child')return Response.json({id:'user',app_metadata:{tv_policy:{age_limit:6,grants:[grant]}}})
     if(state.mode==='licence')return Response.json({id:'user',app_metadata:{tv_policy:{age_limit:17,grants:[{...grant,valid_until:'2040-01-02T11:05:00Z'}]}}})
     if(state.mode==='hold')return new Promise(resolve=>{window.release=()=>resolve(Response.json(profile))})
     return Response.json(profile)
    }
    if(url.includes('tv_catalog'))return Response.json([channel])
    if(url.includes('tv_schedule')){
     if(state.mode==='offline')throw Error()
     if(state.mode==='retimed')return Response.json([{...slot,title:'Matin',starts_at:'2040-01-02T11:30:00Z'}])
     return Response.json([{...slot,recordable:state.mode!=='unavailable'}])
    }
    if(url.includes('tv_agenda')){
     if(options.method==='GET')return Response.json(state.plans)
     if(state.mode==='refusal'){state.refused=true;return new Response(null,{status:409})}
     state.writes.push(options.method)
     if(options.method==='POST'){
      const body=JSON.parse(options.body)
      state.plans.push({...body,title:slot.title,starts_at:slot.starts_at,status:'scheduled'})
     }else state.plans=[]
     // The command committed but its response was lost.
     throw Error('reply lost')
    }
    return Response.json([])
   }
  })
  const button=label=>p.getByRole('button',{name:label,exact:true})
  const mode=value=>p.evaluate(value=>{window.trace.mode=value},value)
  const writes=()=>p.evaluate(()=>window.trace.writes)
  await p.goto('http://127.0.0.1:8123/web/')
  await p.selectOption('select',{index:lang})
  await p.fill('[type=email]','viewer@example.invalid')
  await p.fill('[type=password]','synthetic')
  await p.locator('form button').first().click()
  await p.locator('#guide').click()
  await button(record).waitFor()
  await mode('licence')
  await button(record).click()
  await p.waitForFunction(()=>window.trace.checks===1&&document.querySelector('#planning [role=status]').textContent)
  assert.deepEqual(await writes(),[])
  assert.equal(await p.locator('#planning h3').count(),0)
  await mode('normal')
  const reopen=async()=>{
   await p.locator('#guide').click()
   await p.locator('#guide').click()
   await p.locator('#planning [role=status]').waitFor({state:'attached'})
  }
  // Returning rights are not trusted until the next server recheck.
  await p.evaluate(()=>window.recheck())
  await button(record).waitFor()
  await mode('retimed')
  await button(record).click()
  await p.getByRole('heading',{name:'Matin'}).waitFor()
  assert.deepEqual(await writes(),[])
  await mode('normal')
  await reopen()
  await button(record).waitFor()
  await mode('refusal')
  await button(record).click()
  await p.waitForFunction(()=>window.trace.refused&&document.querySelector('#planning [role=status]').textContent)
  assert.deepEqual(await writes(),[])
  await mode('unavailable')
  await button(record).click()
  await button(record).waitFor({state:'hidden'})
  assert.deepEqual(await writes(),[])
  await mode('offline')
  await button(reminder).click()
  await button(reload).waitFor()
  await mode('normal')
  await button(reload).click()
  await button(record).evaluate(b=>{b.click();b.click()})
  await button(remove+' · '+record).waitFor()
  assert.deepEqual(await writes(),['POST'])
  await p.evaluate(()=>{window.trace.plans[0].title='Ancien titre confidentiel'})
  await reopen()
  await button(remove+' · '+record).waitFor()
  assert.equal((await p.locator('#planning').innerText()).includes('Ancien titre confidentiel'),false)
  await button(remove+' · '+record).click()
  await button(record).waitFor()
  assert.deepEqual(await writes(),['POST','DELETE'])
  await mode('hold')
  await button(reminder).click()
  await p.waitForFunction(()=>typeof window.release==='function')
  await p.locator('#guide').click()
  await p.evaluate(()=>window.release())
  await p.locator('#guide').click()
  await button(record).waitFor()
  await mode('child')
  await button(record).click()
  await button(record).waitFor({state:'hidden'})
  assert.equal(await p.locator('#planning h3').count(),0)
  assert.deepEqual(await writes(),['POST','DELETE'])
  await mode('revoked')
  await p.evaluate(()=>window.recheck())
  assert.equal(await p.locator('#planning').isVisible(),false)
  assert.equal(await p.locator('#planning article').count(),0)
  assert.deepEqual(await writes(),['POST','DELETE'])
  assert.deepEqual(errors,[])
  console.log('PASS agenda expiry, changed programme, stale title, refusal, disabled recording, outage, duplicate tap, lost POST and DELETE replies, closed guide, child profile and revocation',lang)
  await p.close()
 }
}finally{await browser.close()}

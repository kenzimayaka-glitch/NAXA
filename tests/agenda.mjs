import {chromium} from 'playwright'
import assert from 'node:assert/strict'
const browser=await chromium.launch()
try{
 const p=await browser.newPage({viewport:{width:360,height:780},serviceWorkers:'block'})
 p.setDefaultTimeout(7000)
 await p.route('**/config.mjs',r=>r.fulfill({contentType:'text/javascript',body:"export const endpoint='https://mock.invalid',key='test'"}))
 let plans=[],changed=false
 const start=new Date(Date.now()+3600000).toISOString()
 await p.route('https://mock.invalid/**',r=>{
  const req=r.request(),path=new URL(req.url()).pathname.split('/').pop()
  const show={id:'s',channel:'c',title:'Journal',starts_at:start,ends_at:new Date(Date.parse(start)+3600000).toISOString(),recordable:true}
  if(path==='user'&&req.method()==='PUT')changed=req.method()==='PUT'&&req.headers().authorization==='Bearer test'
  if(path==='tv_agenda'){
   if(req.method()==='POST')plans=[{...show,...req.postDataJSON(),status:'scheduled'}]
   if(req.method()==='DELETE')plans=[]
  }
  const payload={user:{id:'user'},verify:{access_token:'test',user:{id:'user'}},tv_catalog:[{name:'Canal local',id:'c',kind:'tv',url:'https://example.invalid',valid_until:'2099-01-01T00:00:00Z'}],tv_agenda:plans,tv_schedule:[show],tv_releases:[]}
  return r.fulfill({json:payload[path]??{}})
 })
 await p.goto(process.env.TV_AGENDA_URL||'http://localhost:8111')
 const click=label=>p.getByRole('button',{name:label,exact:true}).click()
 await click('Créer un compte')
 await p.fill('[type=email]','test@example.org')
 await p.fill('[type=password]','fixture')
 await click('Créer un compte')
 await p.getByText('Consultez votre messagerie').waitFor()
 await click('Mot de passe oublié')
 await click('Envoyer le code')
 await p.fill('#code','123456')
 await p.fill('[type=password]','fixture2')
 await click('Valider')
 await click('Guide et agenda')
 assert.ok(changed)
 await click('Rappel')
 await click('Retirer · Rappel')
 await click('Enregistrement')
 await p.getByText('Retirer · Enregistrement').waitFor()
 assert.equal(plans[0].kind,'record')
 await p.screenshot({path:'agenda.png',fullPage:true})
 await click('Déconnexion')
 assert.equal(await p.locator('article').count(),0)
}finally{await browser.close()}
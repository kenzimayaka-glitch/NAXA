import {chromium} from 'playwright'
import assert from 'node:assert/strict'
const browser=await chromium.launch()
try{
 const p=await browser.newPage({serviceWorkers:'block'})
 p.setDefaultTimeout(6000)
 await p.route('**/config.mjs',r=>r.fulfill({contentType:'text/javascript',body:"export const endpoint='https://mock.invalid',key='test'"}))
 await p.route('https://mock.invalid/**',r=>{
  const path=new URL(r.request().url()).pathname
  if(path==='/apk')return r.fulfill({body:'bad'})
  const notes={new:'nouveau',improved:'rapide',fixed:'fix'}
  const entry={id:'one',kind:'tv',name:'Test TV',url:'https://mock.invalid/media',valid_until:'2099-01-01T00:00:00Z'}
  const json=path.includes('token')?{access_token:'mock',user:{id:'test'}}:path.includes('tv_catalog')?[entry,{...entry,name:'Expiré',valid_until:'2000-01-01T00:00:00Z'}]:[{version_code:3,version_name:'3.0',apk_url:'https://mock.invalid/apk',apk_bytes:3,sha256:'0'.repeat(64),notes:{fr:notes,en:notes,ar:notes}}]
  return r.fulfill({json})
 })
 await p.goto('http://localhost:8111')
 await p.fill('[type=email]','test@example.org')
 await p.fill('[type=password]','local')
 await p.getByText('Connexion',{exact:true}).click()
 await p.getByText('Test TV').waitFor()
 assert.equal(await p.getByText('Expiré').count(),0)
 await p.locator('summary').click()
 await p.getByText('Télécharger',{exact:true}).click()
 await p.getByText('Téléchargement refusé').waitFor()
 await p.getByText('Plus tard').click()
 await p.getByText('Déconnexion').click()
 assert.equal(await p.locator('summary').count(),0)
 await p.getByText('Connexion',{exact:true}).waitFor()
}finally{await browser.close()}
import assert from 'node:assert/strict'
import {build} from 'esbuild'
import {readFileSync} from 'node:fs'
import {chromium} from 'playwright-core'
assert.equal(process.env.RUNNER_ENVIRONMENT,'github-hosted')
const main=readFileSync('../../integration/FAMILLE-NAXA/apps/web/naxa-services/src/main.tsx','utf8')
function isolate(start,end){
 const i=main.indexOf(start),j=main.indexOf(end,i+1)
 assert.ok(i>=0&&j>i,start)
 return main.slice(i,j)
}
const handlers=[
 isolate('function confirmedActivityRevision(','type WebDevice ='),
 isolate('  async function submitWebBusinessEvent(', '  async function createCashRegister('),
 isolate('  async function transitionWebAppointment(', '  async function readB4InventoryQuantity('),
 isolate('  async function createInventoryMovement(', '  async function createSupplier('),
 isolate('  async function createWebWorkOrder(', '  function addLocalEntry(')
].join('\n')
const contents=readFileSync('parcours.ts','utf8').replace('/* HANDLERS */',()=>handlers)
const bundle=await build({stdin:{contents,resolveDir:process.cwd(),loader:'ts'},bundle:true,write:false})
const browser=await chromium.launch({headless:true,executablePath:process.env.CHROME_BIN})
try{
 const page=await browser.newPage({timezoneId:'Africa/Douala'})
 await page.route('**/*',route=>route.request().resourceType()==='document'?route.fulfill({contentType:'text/html',body:'<meta charset="utf-8">'}):route.abort())
 await page.goto('https://services.invalid/activites')
 await page.addScriptTag({content:bundle.outputFiles[0].text})
 await page.context().setOffline(true)
 const profiles=['pressing','coiffure','beaute','couture','parfumerie','reparation','menuiserie','garage','nettoyage','domicile','impression','photo_evenementiel','autre']
 const scopes=[]
 let n=0
 for(const profile of profiles){
  const result=await page.evaluate(name=>window.exercise(name),profile)
  assert.ok(result.commands.length>=13)
  n+=result.commands.length
  scopes.push(result)
  console.log('PASS SERVICES',profile,result.path,result.commands.length,'commandes,',result.blocked,'refus')
 }
 await page.context().setOffline(false)
 await page.reload()
 await page.addScriptTag({content:bundle.outputFiles[0].text})
 for(const r of scopes)assert.deepEqual(await page.evaluate(member=>window.reloadMember(member),r.member),r.commands)
 console.log('PASS SERVICES',profiles.length,'profils métier et',n,'événements retrouvés dans les journaux IndexedDB isolés. Révisions serveur simulées.')
}finally{await browser.close()}

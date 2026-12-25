// Browser-only qualification. The two roles share an in-memory fixture. No real group or payment.
import assert from 'node:assert/strict'
import {build} from 'esbuild'
import {chromium} from 'playwright-core'
const bundle=await build({stdin:{loader:'tsx',resolveDir:process.cwd(),contents:`
 import React from 'react'
 import {createRoot} from 'react-dom/client'
 import {Finance} from './src/Finance'
 const group={id:'group',state:'active',dossier:{name:'Fixture'}}
 const roster=['A','B'].map(member_id=>({member_id,part_no:1,name:member_id}))
 const draw={state:'frozen',roster,contests:[]}
 const cycle={id:'cycle',mode:'random',label:'Cycle',state:'draft',draw_roster:roster,draw_record:draw}
 window.fixture={manager:true,controller:false,actor_id:'clerk',cycles:[cycle]}
 window.events=[]
 async function call(action,payload){
  if(payload.group_id!==group.id)throw Error('wrong group')
  if(action==='b2_snapshot')return structuredClone(window.fixture)
  window.events.push({action,payload})
  if(action==='b2_draw_record'){
   Object.assign(draw,{state:'recorded',recorded_by:'clerk',order:[roster[1],roster[0]]})
  }else if(action==='b2_draw_approve'){
   Object.assign(draw,{state:'official',publication_id:'minutes',approved_by:'reviewer'})
   cycle.draw_history=[{record:structuredClone(draw)}]
   throw Error('lost response')
  }else throw Error('unexpected action')
 }
 createRoot(document.getElementById('test')).render(<Finance groups={[group]} en={window.en} call={call}/>)
`},bundle:true,define:{'import.meta.env.VITE_COTIZ_B2_PROOF_APPROVED':'"false"','process.env.NODE_ENV':'"production"'},write:false})
const browser=await chromium.launch({executablePath:process.env.CHROME_BIN})
try{
 for(const en of [false,true]){
  const page=await browser.newPage({viewport:{width:390,height:840},hasTouch:true})
  page.setDefaultTimeout(7000)
  const errors=[]
  page.on('pageerror',e=>{errors.push(e.message);console.error(e.message)})
  await page.route('**/*',route=>route.abort())
  await page.setContent('<div id="test"></div>')
  await page.evaluate(v=>window.en=v,en)
  await page.addScriptTag({content:bundle.outputFiles[0].text})
  await page.getByTestId('cotiz-finance-group').selectOption('group')
  await page.getByTestId('cotiz-finance-cycle').selectOption('cycle')
  const pane=page.locator('section[aria-label="COTIZ DRAW"]')
  const rank=pane.locator('input[type=number]')
  await rank.nth(0).fill('2');await rank.nth(1).fill('1')
  const date=pane.locator('input[type=date]'),consent=pane.locator('input[type=checkbox]')
  await date.fill('2099-12-01');await pane.locator('form textarea').fill('PV de réunion')
  await consent.check()
  const record=pane.locator('form button')
  assert(await record.isDisabled())
  await date.fill('2024-02-29');assert(!await consent.isChecked())
  await consent.check();await rank.nth(0).fill('1');assert(!await consent.isChecked())
  await rank.nth(0).fill('2');await consent.check()
  await record.tap()
  await pane.getByText(en?/Awaiting approval/:/À valider/).waitFor()
  assert.equal(await page.evaluate(()=>window.events[0].payload.draw_order[0].member_id),'B')
  const refresh=page.getByRole('button',{name:en?'Refresh':'Actualiser',exact:true})
  const review=pane.getByRole('button',{name:en?/Confirm the meeting/:/Confirmer le résultat/})
  await page.evaluate(()=>Object.assign(window.fixture,{manager:false,controller:true}))
  await refresh.tap();assert(await review.isDisabled())
  await page.evaluate(()=>{window.fixture.actor_id='reviewer';window.fixture.cycles[0].draw_record.contests=[{id:'c',actor:'reviewer',state:'pending'}]})
  await refresh.tap();assert(await review.isDisabled())
  await page.evaluate(()=>{window.fixture.cycles[0].draw_record.contests[0].state='resolved';window.fixture.cycles[0].draw_roster=[]})
  await refresh.tap();assert(await review.isDisabled())
  await page.evaluate(()=>{const cycle=window.fixture.cycles[0];cycle.draw_roster=cycle.draw_record.roster})
  await refresh.tap();await review.tap()
  await page.getByText(/lost response/).waitFor()
  assert(await review.isDisabled())
  await refresh.tap()
  const minutes=pane.getByRole('button',{name:en?'Download minutes':'Télécharger le PV',exact:true})
  await minutes.waitFor()
  assert.equal(await review.count(),0)
  assert.equal(await pane.getByText(en?/Previous minutes/:/PV précédent/).count(),0)
  const [download]=await Promise.all([page.waitForEvent('download'),minutes.tap()])
  assert.equal(download.suggestedFilename(),'COTIZ-DRAW-minutes.pdf')
  const chunks=[]
  for await(const chunk of await download.createReadStream())chunks.push(chunk)
  assert.equal(Buffer.concat(chunks).subarray(0,5).toString(),'%PDF-')
  assert.deepEqual(await page.evaluate(()=>window.events.map(e=>e.action)),['b2_draw_record','b2_draw_approve'])
  assert.deepEqual(errors,[])
  await page.close()
  console.log('COTIZ_DRAW_WEB_PASS',en?'EN':'FR','mobile touch, independent approval, changed roster, loss of response, refresh and one PDF')
 }
}finally{await browser.close()}

import {chromium} from 'playwright'
import assert from 'node:assert/strict'
const origin="http://127.0.0.1:4173"
const user="00000000-0000-0000-0000-000000000441",org="10000000-0000-0000-0000-000000000441",site="20000000-0000-0000-0000-000000000441"
const alarm="30000000-0000-0000-0000-000000000441"
const browser=await chromium.launch()
try{
 const ctx=await browser.newContext({serviceWorkers:"block"})
 let writes=0,reads=0,broken=false
 await ctx.route("**/*",async route=>{
  const req=route.request(),u=new URL(req.url())
  if(u.origin===origin)return route.continue()
  const send=(body,status=200)=>route.fulfill({status,contentType:"application/json",headers:{"access-control-allow-origin":"*","access-control-allow-headers":"*","access-control-allow-methods":"GET,POST,OPTIONS"},body:JSON.stringify(body)})
  if(req.method()==="OPTIONS")return send({})
  if(u.pathname==="/auth/v1/token")return send({access_token:"virtual-only",user:{id:user},expires_in:3600})
  if(u.pathname==="/rest/v1/sec_sites")return send([{id:site,organization_id:org,name:"Virtual lab"}])
  const row={id:alarm,site_id:site,organization_id:org,source_state:'intrusion'}
  if(u.pathname==="/rest/v1/sec_alarm_events"){
   const exact=u.searchParams.get("id")==="eq."+alarm
   if(exact)reads++
   if(exact&&broken)return send({},503)
   return send([{...row,triage_state:exact?'escalated':'new'}])
  }
  if(u.pathname==="/rest/v1/rpc/sec_org_report"){
   const {p_start,p_end}=req.postDataJSON()
   return send({organization_id:org,generated_at:p_end,start:p_start,end:p_end,sites:[{organization_id:org,site_id:site,total:3}]})
  }
  if(u.pathname==="/rest/v1/rpc/sec_alarm_action"){
   writes++
   const cmd=req.postDataJSON()
   return send({...row,triage_state:"escalated",actor_id:user,event_id:cmd.p_event,operation:cmd.p_op,alarm_id:alarm,physical_action:false})
  }
  return send({},403)
 })
 const page=await ctx.newPage();page.setDefaultTimeout(9000)
 await page.goto(origin+"/");await page.getByText("Connexion SECURITY",{exact:true}).click();await page.getByLabel("Identifiant de recette (e-mail provisionné)").fill("camera@example.invalid");await page.getByLabel("Mot de passe",{exact:true}).fill("synthetic");await page.getByRole("button",{name:"Connexion",exact:true}).click();await page.getByText("Accès SECURITY confirmé.").waitFor();
 await page.evaluate(()=>{location.hash="/B3.07"})
 const panel=page.getByRole("region",{name:"Alarmes et triage"})
 for(const failed of [false,true]){
  broken=failed
  await panel.getByText("Actualiser les alarmes").click()
  await panel.getByText("Sélectionner 30000000").click()
  await panel.getByLabel("Motif de traitement").fill("Alerte de recette P1")
  await panel.getByText("Escalader en interne").click()
  await panel.getByText(failed?"Suivi non confirmé. Actualisez les alarmes.":"Escalade interne vérifiée.").waitFor()
 }
 assert.equal(reads,2);assert.equal(writes,2)
 await page.evaluate(()=>{location.hash="/B3.02"})
 const report=page.getByRole("region",{name:"Dossiers et indicateurs"})
 await report.getByText("Calculer le rapport").click()
 await report.getByText("Données calculées et autorisées.").waitFor()
 await report.getByText("Exporter le rapport CSV").waitFor()
 console.log("Vigil: confirmed escalation, interrupted follow-up and company report validated")
}finally{await browser.close()}

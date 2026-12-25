import test from "node:test"
import assert from "node:assert/strict"
import {readFileSync} from "node:fs"
import {randomUUID,createHash} from "node:crypto"
import {stripTypeScriptTypes} from "node:module"
assert.equal(process.env.RUNNER_ENVIRONMENT,"github-hosted")
const read=path=>readFileSync("integration/NAXA/src/"+path,"utf8")
const parser=await import("data:text/javascript,"+encodeURIComponent(stripTypeScriptTypes(read("lib/promoteurPaymentSms.ts"))))
const receipt={id:randomUUID(),receipt_number:"NAXA-LIV-20261225-00000001",amount_fcfa:5000,confirmed_at:"2026-12-25T13:00:00Z",canal:"mtn_momo"}
function setup(mode) {
 const client=randomUUID(),id=randomUUID()
 let writes=0,online=false
 const api={
  async rpc(fn,p){
   if(fn==="naxa_business_function")return {data:"client"}
   assert.equal(fn,"naxa_client_declarer_paiement_livraison_v2")
   assert.equal(p.p_client,client);assert.equal(p.p_reservation,id)
   writes++;return {data:true}
  },
  from(table){
   const filters={}
   return {select(){return this},eq(k,v){filters[k]=v;return this},async maybeSingle(){
    if(table==="profiles")return {data:{actif:true,role:"client",age_verified:true}}
    assert.equal(filters.client_id,client)
    if(table==="reservations")return {data:{id,mode:"commande",livraison_confirmee_stock_at:"fixture",commande_statut:"acceptee",paiement_statut:"en_attente",paiement_mode:"mtn_marchand",total:4000,frais_livraison:1000}}
    assert.equal(filters.reservation_id,id)
    if(table==="naxa_delivery_payment_confirmations"){
     if(online)return {data:receipt}
     if(mode==="rejected")throw Error("read interrupted")
     if(mode==="timeout")return {data:null,error:{code:"timeout"}}
     if(typeof mode==="object") return {data:{...receipt,...mode}}
     return {data:null}
    }
    assert.equal(table,"naxa_delivery_payment_records")
    return mode==="bad-state"?{data:{sms_match_status:"financially_confirmed_waiting_pos"}}:{error:{code:"timeout"}}
   }}
  }
 }
 function route(path,verb){
  const source=read("app/api/client/paiements/livraison/"+path+"/route.ts").replace(/^import .*?;\r?\n/gm,"")
  const env={...parser,NextResponse:Response,createHash,supabaseAdmin:()=>api,authenticateSupabaseBearer:async()=>({ok:true,user:{id:client},supabase:api})}
  return Function(...Object.keys(env),stripTypeScriptTypes(source).replace(/^export /gm,"")+"\nreturn "+verb)(...Object.values(env))
 }
 const post=route("share","POST"),get=route("confirmation/[reservationId]","GET")
 return {
   writes:()=>writes,recover:()=>{online=true},
   submit:()=>post({json:async()=>({reservationId:id,canal:"mtn_momo",reference:"REF-TEST-9000",amount:5000})}),
   read:()=>get({headers:new Headers({authorization:"Bearer fixture"})},{params:Promise.resolve({reservationId:id})})
 }
}
for(const mode of ["timeout","rejected","state-timeout","bad-state",{receipt_number:""},{amount_fcfa:0},{confirmed_at:"invalid"},{amount_fcfa:"5000"},{amount_fcfa:4000}]){
 test("declaration committed and receipt read interrupted or inconsistent · "+JSON.stringify(mode),async()=>{
  const s=setup(mode)
  const sent=await s.submit()
  assert.equal(sent.status,202);assert.equal(sent.headers.get("cache-control"),"no-store")
  const partial=await sent.json()
  assert.equal(partial.received,true);assert.equal(partial.requiresRefresh,true)
  assert.equal(partial.status,"awaiting_pair");assert.equal(partial.receiptNumber,undefined)
  if(typeof mode==="object")assert.equal((await s.read()).status,503)
  s.recover()
  for(const r of await Promise.all([s.read(),s.read(),s.read()])){
   assert.equal(r.status,200)
   const state=await r.json()
   assert.equal(state.status,"financially_confirmed_waiting_pos")
   assert.equal(state.confirmation.receiptNumber,receipt.receipt_number)
   assert.equal(state.confirmation.amount,5000)
  }
  assert.equal(s.writes(),1)
 })
}

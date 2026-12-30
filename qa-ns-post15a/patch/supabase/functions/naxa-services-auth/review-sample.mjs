// Only the Services server can supply these ports. No client-specified URL or provider.
import {createPilot,createWorkersAiRanker,policy} from "../../../packages/assistant-gateway/gateway.mjs"
const app="naxa-services"
const codes=policy[app].signals
const local=()=>({status:200,body:{status:"local_only",requiresHumanDecision:true}})
export async function reviewSample(body,bearer,rpc,privateAi=null){
  if(!body || body.app_code!==app || body.action!=="sample_review" || body.consent!==true ||
    Object.keys(body).length!==4 || typeof body.org!=="string" ||
    !/^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/i.test(body.org) ||
    typeof bearer!=="string" || !bearer.trim())return {status:403,body:{status:"denied"}}
  if(!privateAi || typeof privateAi.run!=="function")return local()
  const run=createPilot({
    provider:"workers_ai",
    authorize:async()=>{
      const identity=await rpc(body.org,bearer,false)
      if(identity?.tenant!==body.org || identity.role!=="promoter")return null
      return {...identity,consent:true}
    },
    loadSignals:async ctx=>({app,tenant:ctx.tenant,current:true,classification:"public_or_synthetic",codes:[...codes]}),
    reserveQuota:async ctx=>{
      const reservation=await rpc(body.org,bearer,true)
      return reservation?.reserved===true && reservation.actor===ctx.actor && reservation.tenant===ctx.tenant
    },
    rank:createWorkersAiRanker({ai:privateAi,enabled:true})
  })
  const result=await run({app,operation:"rank_known_signals"})
  if(result.status==="denied")return {status:403,body:{status:"denied"}}
  if(result.status!=="pilot_result")return local()
  return {status:200,body:{status:"pilot_result",order:result.order,requiresHumanDecision:true}}
}

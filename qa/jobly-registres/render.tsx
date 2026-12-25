import React from 'react'
import {createRoot} from 'react-dom/client'
import Billing from './BillingPanel'
import BA from './BaCommissionsPanel'
const root=createRoot(document.getElementById('root'))
const entry={intent_id:'fixture',product:'A',subscription_status:'active',reconciliation_status:'canonical_activation_unverified',tier:'access',recorded_at:'2026-12-03T15:00:00Z'}
let rows=[],pending
window.events=[]
const api={
 billingReconciliation:async(token,app)=>[{...entry,product:app}],
 baCommissions:async(token,app)=>token==='slow'?new Promise(r=>{pending=()=>r([{...entry,product:'Old identity'}])}):[{...entry,product:app}],
 collectionPilotCandidates:async()=>[],
 collectionPendingDeclarations:async()=>[],
 collectionAdminList:async(token)=>{window.events.push('list-'+token);return rows},
 collectionAdminPropose:async(token,p)=>{
   if(token!=='manager')throw Error()
   window.events.push('submit-'+p.p_request)
   if(window.events.filter(e=>e.startsWith('submit-')).length===1)throw Error('timeout')
   rows=[{id:'fixture',beneficiary:p.p_beneficiary,state:'pending_verification'}]
 },
 collectionAdminCancel:async(token,id,reason)=>{
   if(token!=='manager'||id!=='fixture'||reason!=='Cancelled fixture')throw Error()
   window.events.push('cancel')
   rows=[]
 }
}
window.renderPage=([role,token,app])=>root.render(<><Billing {...{api,role,token,app}}/><BA {...{api,token,app}}/></>)
window.late=()=>pending()
window.renderPage(['finance','slow','AA'])

import React from 'react'
import {createRoot} from 'react-dom/client'
import {ReceiptArchive} from '../../integration/FAMILLE-NAXA/apps/web/loyable/src/receipt-panel'
import {LandlordQrPanel} from '../../integration/FAMILLE-NAXA/apps/web/loyable/src/landlord-qr'
import {CashOperationsPage} from '../../integration/FAMILLE-NAXA/apps/web/naxa-services/src/erp/shared-operations'
import {enqueue as enqueueOfflineEvent, acquireDueBatch, listAppEvents, applyServerReceipt} from '../../integration/FAMILLE-NAXA/packages/offline-web/src/index'

const root=createRoot(document.getElementById('app'))
if(location.pathname==='/owner'){
 root.render(<><LandlordQrPanel locale="fr"/><ReceiptArchive locale="fr" quittance/></>)
}else{
 const OFFLINE_APP_ID='naxa-services-web'
 const activeSiteId='site-A'
 const authSession={deviceId:'device',account:{organization_id:'org',member_id:'member',active_site_ids:[activeSiteId]}}
 // L'onglet perd sa session après l'écriture durable, avant tout appel réseau.
 const captureSession=()=>()=>false
 /* COMMANDES */
 const base={siteId:activeSiteId,state:'Confirmé',status:'open',aggregateType:'cash_session',revision:1,createdAt:'',detail:''}
 const entries=['A','B'].map(id=>({...base,id,title:'Caisse '+id}))
 const item={...base,id:'soap',title:'Savon',aggregateType:'inventory_item'}
 function render(available=true,revision=1){
  root.render(<CashOperationsPage entries={entries.map(row=>({...row,revision}))}
   stockEntries={[{...item,id:'other',siteId:'site-B'},...(available?[item]:[])]}
   authenticated canManage busy={false} onCloseSession={closeCashSession} onCreateSale={createCashSale}
   onOpenSession={()=>Promise.reject()} onCreateRegister={()=>Promise.reject()}/>)
 }
 const scope=[OFFLINE_APP_ID,'device','org','member']
 Object.assign(window,{render,events:()=>listAppEvents(...scope),isolated:()=>listAppEvents(...scope.slice(0,3),'other'),
  async retry(){
   const now=Date.now()+100
   const first=await acquireDueBatch(10,now,5000,...scope)
   const second=await acquireDueBatch(10,now+5001,5000,...scope)
   const ack=x=>applyServerReceipt(x.eventId,{event_id:x.eventId,status:'applied'},OFFLINE_APP_ID,x)
   let stale=''
   try{await ack(first[0])}catch(e){stale=e.message}
   for(const x of second)await ack(x)
   return [first.map(x=>x.eventId),second.map(x=>x.eventId),stale]
  }
 })
 render()
}

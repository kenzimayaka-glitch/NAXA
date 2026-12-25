import {getActivityWorkflow,validateActivityFields,canTransitionActivity} from '../../integration/FAMILLE-NAXA/apps/web/naxa-services/src/erp/activity-workflows'
import {enqueue,listAppEvents} from '../../integration/FAMILLE-NAXA/packages/offline-web/src/index'
const OFFLINE_APP_ID='naxa-services-web',deviceId='simulation',org='organisation-synthetique'
const paths={
 pressing:'in_progress ready picked_up',
 coiffure:'approved in_progress quality_check',
 beaute:'approved in_progress quality_check',
 couture:'measurement quote_pending approved in_progress quality_check fitting',
 parfumerie:'quote_pending approved waiting_parts in_progress quality_check',
 reparation:'diagnostic awaiting_approval approved waiting_parts in_progress quality_check',
 menuiserie:'diagnostic quote_pending approved fabrication quality_check installation',
 garage:'diagnostic quote_pending approved waiting_parts in_progress quality_check',
 nettoyage:'approved planning on_site in_progress quality_check',
 domicile:'approved planning on_site in_progress quality_check',
 impression:'proof_ready approved production quality_check',
 photo_evenementiel:'planning shooting post_production quality_check',
 autre:'approved in_progress quality_check'
}
function check(value,msg){if(!value)throw Error(msg)}
window.reloadMember=async member=>(await listAppEvents(OFFLINE_APP_ID,deviceId,org,member)).map(x=>x.eventId).sort()
window.exercise=async profile=>{
 check(!navigator.onLine,'network active')
 const pressing=profile==='pressing'
 const member='member-'+profile,activeSiteId='site-'+profile
 const authSession={deviceId,account:{organization_id:org,member_id:member,activity_profile:profile,active_site_ids:[activeSiteId]}}
 // Arrêt après le dépôt durable, sans envoi. Les révisions ci-dessous simulent les réponses successives.
 const captureSession=()=>()=>false
 const events=[]
 async function enqueueOfflineEvent(item){
  const c=JSON.parse(item.payload)
  check(item.memberId===member&&c.org_id===org&&c.site_id===activeSiteId&&c.payload.site_id===activeSiteId,'scope')
  await enqueue(item)
  events.push({...c,event:item.eventId})
 }
 let active='agenda',draftTitle='Client fictif',draftDetail='Exemple '+profile,draftAmount='7500',draftPhone=''
 let draftDate='2099-01-10T08:00:00Z',draftEndDate='2099-01-10T09:00:00Z'
 /* HANDLERS */
 const last=()=>events.at(-1)
 let blocked=0
 async function refuse(action,reason){
  const before=events.length
  let error
  try{await action()}catch(e){error=e}
  check(error instanceof Error&&reason.test(error.message)&&events.length===before,'expected refusal '+reason+' got '+error)
  blocked++
 }
 // RDV : création, report, confirmation, exécution. Aucune opération supplémentaire après la fin.
 await submitModuleOperation()
 const ap=last().payload
 check(ap.status==='booked'&&ap.assigned_member_id===member,'reservation')
 const entry={id:ap.appointment_id,aggregateType:'appointment',siteId:activeSiteId,status:'booked',revision:1,state:'Confirmé',title:draftTitle}
 await refuse(()=>rescheduleWebAppointment(entry,draftEndDate,draftDate,'Report'),/Dates/)
 await refuse(()=>transitionWebAppointment(entry,'completed','Terminé'),/Transition/)
 await rescheduleWebAppointment(entry,'2099-01-12T09:00:00Z','2099-01-12T10:00:00Z','Décalé')
 check(last().payload.expected_version===1&&last().payload.starts_at==='2099-01-12T09:00:00.000Z','report')
 for(const step of ['confirmed','completed']){
  entry.revision++
  await transitionWebAppointment(entry,step,'Contrôle')
  const p=last().payload
  check(p.to_status===step&&p.expected_version===entry.revision&&p.from_status===entry.status,'agenda')
  entry.status=step
 }
 await refuse(()=>transitionWebAppointment(entry,'cancelled','Annuler'),/Transition/)
 // Les champs obligatoires sont ceux du vrai formulaire de chaque activité.
 if(pressing){
  active='pressing'
  await submitModuleOperation()
  check(last().payload.ticket_number.startsWith('PS-')&&last().payload.total_xaf===7500,'ticket')
 }else{
  const fields=Object.fromEntries(getActivityWorkflow(profile).fields.filter(f=>f.required).map(f=>[
   f.key,f.kind==='select'?f.options[0].value:f.kind==='date'?'2099-02-04':f.kind==='number'?'4':'Essai métier'
  ]))
  const data={customer:draftTitle,title:draftDetail,amountXaf:7500,dueDate:'2099-01-15',fields}
  await refuse(()=>createWebWorkOrder({...data,fields:{}}),/Champs métier/)
  await createWebWorkOrder(data)
  const p=last().payload
  check(p.metadata_json.activity_profile===profile&&p.amount_xaf===7500&&p.status==='received','dossier')
 }
 const row={id:last().aggregate_id,siteId:activeSiteId,recordType:last().aggregate_type,activityProfile:profile,state:'Confirmé',status:'received',revision:1,title:draftTitle,detail:draftDetail}
 const transition=pressing?transitionWebPressing:transitionWebWorkOrder
 const path=paths[profile]+(pressing?'':' ready delivered closed')
 const steps=path.split(' ')
 await refuse(()=>transition(row,steps.at(-1),'Saut'),/Transition/)
 await refuse(()=>transition({...row,siteId:'autre'},steps[0],'Motif'),/point de vente/)
 await refuse(()=>transition({...row,state:'En attente'},steps[0],'Motif'),/confirmation/)
 for(const step of steps){
  await transition(row,step,'Étape validée')
  const event=last()
  check(event.aggregate_id===row.id&&event.payload.expected_version===row.revision&&event.payload.from_status===row.status,'revision')
  check(pressing?event.action_code==='pressing_order.status_changed:'+step:event.payload.to_status===step,'remise')
  row.status=step
  row.revision++
 }
 await refuse(()=>transition(row,steps.at(-1),'Double remise'),/Transition/)
 active='cash';draftTitle='Fournitures';draftDetail='Achat consommables';draftAmount='12.50'
 await refuse(()=>submitModuleOperation(),/montant/)
 draftAmount='1250'
 await submitModuleOperation()
 const expense=last().payload
 check(expense.expense_id===expense.idempotency_key&&expense.amount_xaf===1250,'charge')
 const itemId=crypto.randomUUID()
 const move=(type,quantity)=>createInventoryMovement({itemId,type,quantity,reason:'Inventaire'})
 await refuse(()=>move('loss',-1),/Mouvement/)
 let balance=0
 for(const [type,quantity,expected] of [['in',3.5,3.5],['consumption',1.75,-1.75],['loss',0.5,-0.5],['adjustment',-0.25,-0.25]]){
  await move(type,quantity)
  const p=last().payload
  check(p.quantity_delta===expected&&p.inventory_item_id===itemId&&p.movement_type===type,'stock')
  balance+=p.quantity_delta
 }
 check(balance===1,'balance')
 return {member,commands:events.map(e=>e.event).sort(),path,blocked}
}

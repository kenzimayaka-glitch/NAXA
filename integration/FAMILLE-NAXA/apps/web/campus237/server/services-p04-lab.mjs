import {DatabaseSync} from 'node:sqlite';
import {schoolService} from '../src/school-service.mjs';
import {libraryReservation} from '../src/library-reservation.mjs';
import {prepareBoardingAssignment} from '../src/boarding-assignment.mjs';
import {schoolMealStock} from '../src/meal-stock.mjs';
const deny=reason=>({status:'rejected',reason});
const id=x=>typeof x==='string'&&/^[A-Za-z0-9_.:-]{1,128}$/.test(x);
export function openServicesP04Lab({filename,clock=Date.now,failBeforeCommit=false}={}){
 const db=new DatabaseSync(filename);db.exec('PRAGMA busy_timeout=5000; CREATE TABLE IF NOT EXISTS resources(school TEXT NOT NULL,id TEXT NOT NULL,body TEXT NOT NULL,PRIMARY KEY(school,id)); CREATE TABLE IF NOT EXISTS queues(school TEXT NOT NULL,id TEXT NOT NULL,body TEXT NOT NULL,PRIMARY KEY(school,id)); CREATE TABLE IF NOT EXISTS lodgings(school TEXT NOT NULL,id TEXT NOT NULL,body TEXT NOT NULL,PRIMARY KEY(school,id)); CREATE TABLE IF NOT EXISTS served(school TEXT NOT NULL,meal TEXT NOT NULL,student TEXT NOT NULL,PRIMARY KEY(school,meal,student)); CREATE TABLE IF NOT EXISTS events(school TEXT NOT NULL,id TEXT NOT NULL,PRIMARY KEY(school,id))');
 db.exec('CREATE TABLE IF NOT EXISTS circulation(school TEXT NOT NULL,id TEXT NOT NULL,copy TEXT NOT NULL,body TEXT NOT NULL,PRIMARY KEY(school,id))');
 const atomic=fn=>{db.exec('BEGIN IMMEDIATE');try{const r=fn();if(r.status==='committed'&&failBeforeCommit)throw Error('INJECTED_FAILURE');db.exec(r.status==='committed'?'COMMIT':'ROLLBACK');return r}catch(e){db.exec('ROLLBACK');throw e}};
 const read=(school,ref)=>{const r=db.prepare('SELECT body FROM resources WHERE school=? AND id=?').get(school,ref);return r?JSON.parse(r.body):null};
 const all=(t,s)=>db.prepare('SELECT body FROM '+t+' WHERE school=? ORDER BY rowid').all(s).map(x=>JSON.parse(x.body));
 const allowed=(s,a,e)=>id(s)&&a?.verified===true&&a.schoolId===s&&id(a.id)&&id(e);
 const seen=(s,e)=>db.prepare('SELECT id FROM events WHERE school=? AND id=?').get(s,e);
 const log=(s,e)=>db.prepare('INSERT INTO events VALUES(?,?)').run(s,e);
 const activeHold=q=>q.status==='waiting'||q.status==='allocated';
 const locateHold=({schoolId,actor,reservationId,titleId,studentId})=>{
  if(!allowed(schoolId,actor,reservationId)||actor.role!=='librarian'||!id(titleId)||!id(studentId))return null;
  const queue=all('queues',schoolId).filter(q=>q.titleId===titleId);
  const hold=queue.find(q=>q.id===reservationId&&q.schoolId===schoolId&&q.studentId===studentId);
  return hold?{hold,position:activeHold(hold)?queue.filter(activeHold).findIndex(q=>q.id===hold.id)+1:null}:null;
 };
 const save=(s,r)=>db.prepare('UPDATE resources SET body=? WHERE school=? AND id=?').run(JSON.stringify(r),s,r.id);
 return {
 seed(r){if(!id(r?.schoolId)||!id(r.id))throw Error('FIXTURE');db.prepare('INSERT INTO resources VALUES(?,?,?)').run(r.schoolId,r.id,JSON.stringify(r))},
 reserve({title,student,actor,request}={}){
  if(!allowed(title?.schoolId,actor,request?.id))return deny('SCOPE');return atomic(()=>{const school=title.schoolId;if(seen(school,request.id))return deny('REPLAY');const r=libraryReservation({title,student,actor,request,queue:all('queues',school).filter(q=>q.titleId===title.id),now:clock()});if(r.status!=='ready_for_server_queue')return r;
   db.prepare('INSERT INTO queues VALUES(?,?,?)').run(school,request.id,JSON.stringify({id:request.id,schoolId:school,titleId:title.id,studentId:student.id,status:'waiting'}));log(school,request.id);return {status:'committed',position:r.indicativePosition,allocationConfirmed:false};
  });
 },
 reservationRecord(scope={}){
  const match=locateHold(scope);
  if(!match)return deny('RESERVATION_UNAVAILABLE');
  const {hold,position}=match;
  return {status:'read',reservationId:hold.id,state:hold.status,position};
 },
 cancelReservation(scope={}){
  const {schoolId,actor,eventId}=scope;
  if(!allowed(schoolId,actor,eventId)||actor.role!=='librarian')return deny('SCOPE');
  return atomic(()=>{
   const match=locateHold(scope);
   if(!match)return deny('RESERVATION_UNAVAILABLE');
   if(seen(schoolId,eventId))return deny('REPLAY');
   const {hold}=match;
   if(hold.status!=='waiting')return deny('NOT_WAITING');
   const cancelledAt=clock();
   if(!Number.isSafeInteger(cancelledAt)||cancelledAt<0)return deny('CLOCK');
   const updated={...hold,status:'cancelled',cancelledBy:actor.id,cancelledAt,eventId};
   db.prepare('UPDATE queues SET body=? WHERE school=? AND id=?').run(JSON.stringify(updated),schoolId,hold.id);
   log(schoolId,eventId);
   return {status:'committed',reservationId:hold.id,state:updated.status};
  });
 },
 library({schoolId,actor,student,event}={}){
  if(!allowed(schoolId,actor,event?.id)||!id(event.resourceId))return deny('SCOPE');
  return atomic(()=>{
   if(seen(schoolId,event.id))return deny('REPLAY');
   const resource=read(schoolId,event.resourceId),now=clock();
   if(!Number.isSafeInteger(now)||now<0)return deny('CLOCK');
   const r=schoolService({schoolId,actor,student,resource,event,seenIds:[]});
   if(r.status!=='ready_for_server_transaction'||!['lend_book','return_book','renew_book'].includes(r.action))return deny(r.reason??'ACTION');
   if(!Number.isSafeInteger(resource.version+1))return deny('VERSION');
   if(r.action==='lend_book' && (!id(resource.titleId)||r.dueAt<=now))return deny('LOAN_NOT_AUTHORIZED');
   if(r.action==='renew_book'){
    if(resource.dueAt<=now||r.dueAt<=now)return deny('DUE_DATE');
    if(all('queues',schoolId).some(q=>q.titleId===resource.titleId&&activeHold(q)))return deny('QUEUE_PRIORITY');
   }
   if(r.action==='lend_book'){const first=all('queues',schoolId).find(q=>q.titleId===resource.titleId&&activeHold(q));if(first&&(first.studentId!==student.id||first.status==='allocated'))return deny('QUEUE_PRIORITY');if(first)db.prepare('UPDATE queues SET body=? WHERE school=? AND id=?').run(JSON.stringify({...first,status:'fulfilled'}),schoolId,first.id)}
   const returning=r.action==='return_book';
   const loanId=r.action==='lend_book'?event.id:resource.loanId;
   const next={...resource,version:resource.version+1,status:returning?'available':'on_loan',
    borrowerId:returning?null:student.id,loanId:returning?null:loanId,dueAt:r.dueAt};
   const receipt={schoolId,copy:resource.id,studentId:student.id,action:r.action,actorId:actor.id,
    eventId:event.id,loanId,version:next.version,recordedAt:now,dueAt:returning?resource.dueAt:r.dueAt,
    late:returning&&Number.isSafeInteger(resource.dueAt)&&now>resource.dueAt};
   db.prepare('INSERT INTO circulation VALUES(?,?,?,?)').run(schoolId,event.id,resource.id,JSON.stringify(receipt));
   save(schoolId,next);log(schoolId,event.id);return {status:'committed',state:next.status};
  });
 },
 libraryRecord({schoolId,actor,copy}={}){
  if(!allowed(schoolId,actor,copy)||actor.role!=='librarian')return deny('SCOPE');
  const resource=read(schoolId,copy);
  if(resource?.schoolId!==schoolId||resource.kind!=='book_copy')return deny('COPY');
  const history=db.prepare('SELECT body FROM circulation WHERE school=? AND copy=? ORDER BY rowid')
    .all(schoolId,copy).map(x=>JSON.parse(x.body));
  return {status:'read',resource,overdue:resource.status==='on_loan'&&Number.isSafeInteger(resource.dueAt)&&clock()>resource.dueAt,history};
 },
 boarding({bed,student,actor,request}={}){
  if(!allowed(bed?.schoolId,actor,request?.id))return deny('SCOPE');return atomic(()=>{const school=bed.schoolId;if(seen(school,request.id))return deny('REPLAY');const r=prepareBoardingAssignment({bed,student,actor,request,existing:all('lodgings',school),online:true});if(r.status!=='ready_for_server_transaction')return r;
   db.prepare('INSERT INTO lodgings VALUES(?,?,?)').run(school,request.id,JSON.stringify({...r,id:request.id,status:'confirmed'}));log(school,request.id);return {status:'committed'};
  });
 },
 meal({meal,student,actor,event,recipe,entitlement}={}){
  if(!allowed(meal?.schoolId,actor,event?.id)||!id(student?.id)||!Array.isArray(recipe)||!recipe.length)return deny('SCOPE');return atomic(()=>{const school=meal.schoolId;if(seen(school,event.id)||db.prepare('SELECT meal FROM served WHERE school=? AND meal=? AND student=?').get(school,meal.id,student.id))return deny('REPLAY');
   const ingredients=recipe.map(x=>{const i=read(school,x.itemId);return i&&{...i,itemId:i.id,requiredMilli:x.requiredMilli,recipeVersion:meal.recipeVersion}});
   const r=schoolMealStock({meal,student,actor,event,ingredients,entitlement});if(r.status!=='ready_for_atomic_server_transaction')return r;
   for(const c of r.changes){const i=read(school,c.itemId);save(school,{...i,availableMilli:i.availableMilli-c.debitMilli,version:i.version+1})}
   db.prepare('INSERT INTO served VALUES(?,?,?)').run(school,meal.id,student.id);log(school,event.id);return {status:'committed',served:true,paymentConfirmed:false};
  });
 },inspect(school){return {resources:all('resources',school),queues:all('queues',school),lodgings:all('lodgings',school)}},close(){db.close()}
 }
}

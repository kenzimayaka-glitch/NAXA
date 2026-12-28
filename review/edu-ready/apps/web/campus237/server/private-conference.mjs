import {conferenceDeadline,checkSeat,admittedWindow} from './conference-window.mjs';
// Session-bound one-to-one signalling for an isolated school process. No discovery,
// recording, persistent media or SDP logs. The host alone creates and authorises rooms.
import {randomUUID} from 'node:crypto';
const check=v=>{if(!v)throw Error('ROOM_UNAVAILABLE')};
export function privateConferences({authorise,clock=Date.now}){
 check(typeof authorise==='function');
 const rooms=new Map(), active=new Map();
 function record(r,event){
  const at=clock();
  check(Number.isSafeInteger(at));
  r.history.push(Object.freeze({event,at}));
 }
 function close(room){
  clearTimeout(room.timer);
  rooms.delete(room.id);
  if(active.get(room.key)===room.id)active.delete(room.key);
  room.offer=room.answer=null;
 }
 function create({teacher,student,until}){
  const createdAt=clock();
  until=conferenceDeadline(teacher,student,until,createdAt);
  const duration=until-createdAt;
  check(rooms.size<128&&Number.isSafeInteger(until)&&duration>0&&duration<=7200000);
  check(teacher.role==='teacher'&&student.role==='student'&&student.child&&teacher.school===student.school&&teacher.actor!==student.actor);
  for(const p of [teacher,student])check(['school','actor','session','device','grant','id','epoch','ticket'].every(k=>typeof p[k]==='string'&&p[k].length));
  check(teacher.ticket===student.ticket);
  const key=JSON.stringify([student.school,student.ticket,student.child]);
  check(!active.has(key));
  const room={id:randomUUID(),key,createdAt,lastSample:createdAt,phase:'invited',history:[],hand:false,teacher:Object.freeze({...teacher}),student:Object.freeze({...student}),until,offer:null,answer:null};
  record(room,'invited');active.set(key,room.id);
  room.timer=setTimeout(()=>close(room),duration);
  room.timer.unref();rooms.set(room.id,room);return room.id;
 }
 async function conference(a,s,{room:id,operation,sdp}){
  const room=rooms.get(id);
  check(room&&['teacher','student'].includes(s.role));
  const p=room[s.role];
  checkSeat(p,a,s,clock());
  if(operation==='close'){close(room);return {closed:true}}
  let ok=false;
  try{ok=(await authorise(room.teacher,room.student))===true}finally{if(!ok)close(room)}
  check(ok&&rooms.get(id)===room);
  let window;
  try {window=admittedWindow(room,a,s,clock())}catch(e){close(room);throw e}
  const mentor=s.role==='teacher';
  const panel=()=>({phase:room.phase,hand:room.hand,...window,
    remote:room.phase==='admitted'?(mentor?room.answer:room.offer):null});
  if(operation==='wait'){
   check(!mentor&&['invited','waiting'].includes(room.phase));
   if(room.phase==='invited'){room.phase='waiting';record(room,'waiting')}
   return panel();
  }
  if(operation==='deny'||operation==='exclude'){
   check(mentor&&room.phase===(operation==='deny'?'waiting':'admitted'));
   record(room,operation);close(room);return {closed:true};
  }
  if(operation==='admit'){
   check(mentor&&['waiting','admitted'].includes(room.phase));
   if(room.phase==='waiting'){room.phase='admitted';record(room,'admitted')}
   return panel();
  }
  if(operation==='poll')return panel();
  check(room.phase==='admitted');
  if(operation==='raise'||operation==='lower'){
   check(room.answer&&(operation==='lower'||!mentor));
   room.hand=operation==='raise';return panel();
  }
  if(operation==='connected'){
   check(room.answer);
   const event=s.role+'_connected';
   if(!room.history.some(x=>x.event===event))record(room,event);
   return panel();
  }
  if(operation==='presence'){
   check(mentor);return {observations:room.history.map(x=>({...x})),attendanceValidated:false};
  }
  {
   check(typeof sdp==='string'&&sdp.length<60000&&sdp.startsWith('v=0')&&
    /^a=fingerprint:/m.test(sdp)&&/^m=video /m.test(sdp)&&!/^m=application /m.test(sdp));
   if(mentor)check(operation==='offer'&&!room.offer);
   else check(operation==='answer'&&room.offer&&!room.answer);
   room[operation]=sdp;
  }
  return panel();
 }
 return {create,conference};
}

// A guardian's prior permission is necessary but does not grant them a media seat.
export function authoriseConference(pool){
 return async (mentor,pupil)=>{
  const values=[pupil.school,pupil.ticket,pupil.child];
  const grants=[mentor,pupil].map((p,i)=>{
   const n=values.length;
   values.push(p.actor,p.session,p.device,p.grant,p.id,p.epoch,p.role);
   return 'EXISTS (SELECT 1 FROM edu_register.access g WHERE g.school=d.school AND g.ticket=d.ticket AND '+
     'g.learner=d.learner AND g.revoked_at IS NULL AND g.valid_until>clock_timestamp() AND '+
     "'conference'=ANY(g.actions) AND "+['actor','auth_session','device','app_grant','context_id','epoch','profile']
     .map((k,j)=>'g.'+k+'=$'+(n+j+1)).join(' AND ')+')';
  });
  const r=await pool.query(`SELECT 1 FROM edu_register.dossier d JOIN edu_register.workshop w USING(school,workshop,edition)
    WHERE d.school=$1 AND d.ticket=$2 AND d.learner=$3 AND d.phase IN ('reserved','present')
     AND d.consent AND d.prerequisites AND d.opens_at<=clock_timestamp() AND d.closes_at>clock_timestamp()
     AND w.active AND w.details->>'mode' IN ('remote','hybrid') AND w.details->'priceXaf'='0'::jsonb
     AND `+grants.join(' AND '),values);
  return r.rowCount===1;
 };
}

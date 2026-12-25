import {parentAccess} from '../src/parent-access.mjs';
const permissions={attendance:'attendance',timetable:'timetable',published_grade:'grades',canteen:'canteen'};
const fields={attendance:['state','occurredAt'],timetable:['subjectRef','startsAt','endsAt'],published_grade:['evaluationRef','score','maximum'],canteen:['menuRef','serviceState']};
const scalar=x=>typeof x==='string'&&x.length<=160||typeof x==='number'&&Number.isFinite(x);
const ref=x=>typeof x==='string'&&x.length>0&&x.length<=160;
// The server resolves verified family membership and source routing. No arbitrary child lookup.
export function familyConnectP04({context,children,category,period,now,resolveSources,readSource,refreshContext,clock=()=>now}={}){
 const permission=Object.hasOwn(permissions,category)?permissions[category]:null;
 if(!permission||!Array.isArray(children)||!children.length||children.length>100||!Number.isSafeInteger(now)||now<0||!Number.isSafeInteger(period?.from)||!Number.isSafeInteger(period?.until)||period.from>=period.until||typeof resolveSources!=='function'||typeof readSource!=='function')return {status:'unavailable'};
 // Only a server session resolver may supply refreshed grants. Never switch family mid-read.
 const identity=[context?.actorId,context?.userId,context?.parentId,context?.sessionId];
 function verified(child){
  try{
   const session=refreshContext===undefined?context:refreshContext();
   const at=clock();
   if(!Number.isSafeInteger(at)||at<now||!session||
    identity.some((v,i)=>v!==[session.actorId,session.userId,session.parentId,session.sessionId][i]))return null;
   return parentAccess(session,permission,child,at)?session:null;
  }catch{return null}
 }
 const entries=[],seen=new Set();
 for(const item of children){
  if(!ref(item?.id)||!ref(item.schoolId)||!item.id.trim()||!item.schoolId.trim()||!parentAccess(context,permission,item,now))continue;
  const child=Object.freeze({...item});
  if(!verified(child))return {status:'unavailable'};
  const k=JSON.stringify([child.schoolId,child.id]);if(seen.has(k))continue;seen.add(k);
  let sources;try{sources=resolveSources(child)}catch{return {status:'unavailable'}}if(!Array.isArray(sources))return {status:'unavailable'};
  const data=[],sourceIds=new Set();
  for(const route of sources){
   const source=Object.freeze({...route});
   if(!source||source.verified!==true||source.schoolId!==child.schoolId||typeof source.id!=='string'||!source.id||sourceIds.has(source.id)||!['campus237','external'].includes(source.kind))return {status:'unavailable'};
   sourceIds.add(source.id);
   if(source.status!=='active'){data.push({sourceId:source.id,kind:source.kind,status:'unavailable',records:[]});continue}
   const active=verified(child);if(!active)return {status:'unavailable'};
   let result;try{result=readSource({source,context:active,child,category})}catch{result=null}
   if(!verified(child))return {status:'unavailable'};
   if(result?.status!=='available'||!Array.isArray(result.records)){data.push({sourceId:source.id,kind:source.kind,status:'unavailable',records:[]});continue}
   if(result.records.some(r=>!r||r.schoolId!==child.schoolId||r.studentId!==child.id||r.category!==category||r.providerId!==source.id||!Number.isSafeInteger(r.sourceAt)||!Number.isSafeInteger(r.receivedAt)||r.receivedAt>now||r.sourceAt>r.receivedAt||!['fresh','stale'].includes(r.freshness)))return {status:'unavailable'};
   if(result.records.length>500||result.records.some(r=>r.sourceAt<0||r.receivedAt<0||!r.data||typeof r.data!=='object'||Array.isArray(r.data)||!Object.hasOwn(r.data,fields[category][0])||fields[category].some(k=>Object.hasOwn(r.data,k)&&!scalar(r.data[k]))))return {status:'unavailable'};
   // Never forward raw provider payloads (including hidden identifiers and sensitive fields).
   const records=result.records.filter(r=>r.sourceAt>=period.from&&r.sourceAt<period.until).map(r=>({
    schoolId:r.schoolId,studentId:r.studentId,category:r.category,providerId:r.providerId,sourceAt:r.sourceAt,receivedAt:r.receivedAt,freshness:r.freshness,
    ...(ref(r.sourceRef)?{sourceRef:r.sourceRef}:{}),...(Number.isSafeInteger(r.version)&&r.version>=1?{version:r.version}:{}),
    data:Object.fromEntries(fields[category].filter(k=>Object.hasOwn(r.data,k)).map(k=>[k,r.data[k]]))
   }));
   data.push({sourceId:source.id,kind:source.kind,status:records.length?'available':'no_data',records});
  }
  entries.push({childId:child.id,schoolId:child.schoolId,sources:data});
 }
 // A later sibling/provider may have invalidated an earlier grant.
 if(!entries.every(e=>verified({id:e.childId,schoolId:e.schoolId})))return {status:'unavailable'};
 return {status:'available',entries,additionalParentFee:false};
}

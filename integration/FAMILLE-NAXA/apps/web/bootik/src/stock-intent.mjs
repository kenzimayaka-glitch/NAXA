// The server deduplicates purchase receipts and physical returns by UUID.
// Persist no token, line, quantity, free text or prices. A lost response
// must not turn a repeated form submission into a second stock movement.
const hash=async text=>Array.from(
 new Uint8Array(await crypto.subtle.digest('SHA-256',new TextEncoder().encode(text))),
 b=>b.toString(16).padStart(2,'0')
).join('');
const uuid=/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export async function stockIntent(session,site,activity,kind,payload,baseline,send){
 // A declared cash movement can be attached only once (bk_return_refunds).
 // Its amount stays fixed even when another partial refund clears part of the note.
 const refund=kind==='return-refund';
 if(refund&&(payload?.kind!=='refund'||!uuid.test(payload.return_id)||!uuid.test(payload.movement_id)))throw Error('STOCK_SCOPE');
 const document=refund?payload.movement_id:kind==='purchase-receive'?payload.order_id:payload.sale_id;
 if(session?.app_id!=='BOOTIK'||!['purchase-receive','return-receive','return-refund'].includes(kind)||
    ![session.organization_id,session.member_id,site,activity,document].every(v=>typeof v==='string'&&v.length>0)||
    baseline===null||baseline===undefined||String(baseline).trim()===""||!Number.isFinite(Number(baseline))||Number(baseline)<0)throw Error('STOCK_SCOPE');
 // A refreshed lease must not change the identity of an uncertain operation.
 // The operation() call below the form rechecks current rights and outbox.
 const scope=await hash(JSON.stringify([session.organization_id,session.member_id,site,activity,kind,document]));
 const key='bootik-stock-v1:'+await hash(JSON.stringify([scope,payload]));
 const stamp=await hash(JSON.stringify([scope,Number(baseline)]));
 if(!navigator.locks?.request)throw Error('STOCK_STORAGE');
 return navigator.locks.request('bootik-stock:'+scope,{mode:'exclusive',ifAvailable:true},async lock=>{
  if(!lock)throw Error('STOCK_BUSY');
  // A stale tab must not evade the replay check by changing the quantity,
  // freight or return reason. Scope by the server quantity before the action.
  // New baselines, sites, actors and documents remain independent.
  const gate='bootik-stock-baseline-v1:'+stamp;
  const previous=localStorage.getItem(gate);
  if(previous!==null){
   const entry=JSON.parse(previous);
   if(!entry||!/^bootik-stock-v1:[0-9a-f]{64}$/.test(entry.key)||
      !['pending','confirmed'].includes(entry.state))throw Error('STOCK_STORAGE');
   if(entry.state==='confirmed')throw Error('STOCK_REFRESH');
   if(entry.key!==key)throw Error('STOCK_PENDING');
  }
  const raw=localStorage.getItem(key);
  const old=raw===null?null:JSON.parse(raw);
  if(raw!==null&&(!old||!uuid.test(old.id)||!['pending','confirmed'].includes(old.state)||
      !/^[0-9a-f]{64}$/.test(old.stamp)))throw Error('STOCK_STORAGE');
  if(old?.state==='confirmed'&&old.stamp===stamp)throw Error('STOCK_REFRESH');
  const row=old?.state==='pending'?old:{id:crypto.randomUUID(),stamp,state:'pending'};
  const serialized=JSON.stringify(row);
  const pending=JSON.stringify({key,state:'pending'});
  localStorage.setItem(gate,pending);
  if(localStorage.getItem(gate)!==pending)throw Error('STOCK_STORAGE');
  localStorage.setItem(key,serialized);
  if(localStorage.getItem(key)!==serialized)throw Error('STOCK_STORAGE');
  // Keep pending on disconnection, ambiguous responses and approval requests.
  let result;
  try{
   result=await send(row.id);
  }catch(error){
   // A promoter's explicit refusal closes this request. A fresh application
   // needs a new UUID even when all purchase fields are unchanged.
   const blockedBeforeSend=['SCOPE_DENIED','OFFLINE_LEASE_EXPIRED','OFFLINE_NETWORK_REQUIRED','INVALID_API'].includes(error?.message);
   if((error?.approvalRefused===true||(blockedBeforeSend&&old?.state!=='pending'))&&localStorage.getItem(key)===serialized){
    localStorage.removeItem(key);
    if(localStorage.getItem(gate)===pending)localStorage.removeItem(gate);
    if(row.stamp!==stamp){
     const original='bootik-stock-baseline-v1:'+row.stamp;
     if(localStorage.getItem(original)===pending)localStorage.removeItem(original);
    }
   }
   throw error;
  }
  const received=kind==='purchase-receive'?result?.receipt_id:result?.event_id;
  if(received!==row.id)throw Error('INVALID_RECEIPT');
  if(localStorage.getItem(key)!==serialized)throw Error('STOCK_STORAGE');
  if(localStorage.getItem(gate)!==pending)throw Error('STOCK_STORAGE');
  const confirmed=JSON.stringify({key,state:'confirmed'});
  localStorage.setItem('bootik-stock-baseline-v1:'+row.stamp,confirmed);
  localStorage.setItem(key,JSON.stringify({...row,state:'confirmed'}));
  // A lost response can be replayed after the server quantity already
  // advanced. That newer baseline can still host a distinct partial receipt.
  if(row.stamp!==stamp)localStorage.removeItem(gate);
  return result;
 });
}
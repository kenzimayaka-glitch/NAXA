// The server deduplicates purchase receipts and physical returns by UUID.
// Persist no token, line, quantity, free text or prices. A lost response
// must not turn a repeated form submission into a second stock movement.
const hash=async text=>Array.from(
 new Uint8Array(await crypto.subtle.digest('SHA-256',new TextEncoder().encode(text))),
 b=>b.toString(16).padStart(2,'0')
).join('');
const uuid=/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

export async function stockIntent(session,site,activity,kind,payload,baseline,send){
 const document=kind==='purchase-receive'?payload.order_id:payload.sale_id;
 if(session?.app_id!=='BOOTIK'||!['purchase-receive','return-receive'].includes(kind)||
    ![session.organization_id,session.member_id,site,activity,document].every(v=>typeof v==='string'&&v.length>0)||
    !Number.isFinite(Number(baseline)))throw Error('STOCK_SCOPE');
 // A refreshed lease must not change the identity of an uncertain operation.
 // The operation() call below the form rechecks current rights and outbox.
 const scope=await hash(JSON.stringify([session.organization_id,session.member_id,site,activity,kind,document]));
 const key='bootik-stock-v1:'+await hash(JSON.stringify([scope,payload]));
 const stamp=await hash(JSON.stringify([scope,Number(baseline)]));
 if(!navigator.locks?.request)throw Error('STOCK_STORAGE');
 return navigator.locks.request('bootik-stock:'+scope,{mode:'exclusive',ifAvailable:true},async lock=>{
  if(!lock)throw Error('STOCK_BUSY');
  const raw=localStorage.getItem(key);
  const old=raw===null?null:JSON.parse(raw);
  if(raw!==null&&(!old||!uuid.test(old.id)||!['pending','confirmed'].includes(old.state)||
      !/^[0-9a-f]{64}$/.test(old.stamp)))throw Error('STOCK_STORAGE');
  if(old?.state==='confirmed'&&old.stamp===stamp)throw Error('STOCK_REFRESH');
  const row=old?.state==='pending'?old:{id:crypto.randomUUID(),stamp,state:'pending'};
  const serialized=JSON.stringify(row);
  localStorage.setItem(key,serialized);
  if(localStorage.getItem(key)!==serialized)throw Error('STOCK_STORAGE');
  // Keep pending on disconnection, ambiguous responses and approval requests.
  let result;
  try{
   result=await send(row.id);
  }catch(error){
   // A promoter's explicit refusal closes this request. A fresh application
   // needs a new UUID even when all purchase fields are unchanged.
   if(error?.approvalRefused===true&&localStorage.getItem(key)===serialized)localStorage.removeItem(key);
   throw error;
  }
  const received=kind==='purchase-receive'?result?.receipt_id:result?.event_id;
  if(received!==row.id)throw Error('INVALID_RECEIPT');
  if(localStorage.getItem(key)!==serialized)throw Error('STOCK_STORAGE');
  localStorage.setItem(key,JSON.stringify({...row,state:'confirmed'}));
  return result;
 });
}

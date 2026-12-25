// SUITE. Trusted adapter resolves staff, inventory and tariff rules on each call.
// No room status, fee or membership sent by a device can authorize a booking.
const uuid=v=>typeof v==='string'&&/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/.test(v);
const reply=(code,body={})=>Response.json(body,{status:code,headers:{'cache-control':'no-store'}});
export function createReservationGateway({resolve,inventory,calendar}){
  return async request=>{
    try {
      if(request.method!=='POST')return reply(405);
      const url=new URL(request.url);
      if(url.pathname!=='/api/hotel/reservation'||url.search)return reply(404);
      const bearer=/^Bearer ([^\s,]{1,8192})$/.exec(request.headers.get('authorization')||'');
      if(!bearer)return reply(401);
      if(request.headers.get('content-type')?.split(';')[0].trim()!=='application/json')return reply(415);
      const chunks=[];let size=0;
      for await (const block of request.body??[]) {
        if((size+=block.length)>4096)return reply(413);
        chunks.push(block);
      }
      let p;
      try{p=JSON.parse(Buffer.concat(chunks).toString('utf8'))}catch{return reply(400)}
      if(p?.action==='receipts'){
        const fields=['action','organizationId','siteId','roomId'];
        if(Object.hasOwn(p,'requestId'))fields.push('requestId');
        if(Object.keys(p).length!==fields.length||fields.slice(1).some(k=>!uuid(p[k])))return reply(400);
        const actor=await current();
        if(!actor)return reply(403);
        const {room}=await inventory(actor,p.roomId);
        if(room?.id!==p.roomId||room.organizationId!==p.organizationId||room.siteId!==p.siteId)return reply(403);
        const answer=await calendar.receipts({room,actor,reference:p.requestId});
        const after=await current();
        if(answer.status!=='available'||after?.id!==actor.id||after.role!==actor.role)return reply(403);
        return reply(200,{organizationId:p.organizationId,siteId:p.siteId,roomId:p.roomId,receipts:answer.receipts});
      }
      const confirm=p?.action==='confirm';
      const keys=['action','organizationId','siteId','roomId','arrival','departure','guests'];
      if(confirm)keys.push('requestId','expectedTotal');
      if((!confirm&&p?.action!=='availability')||Object.keys(p).length!==keys.length||
         !keys.every(k=>Object.hasOwn(p,k))||![p.siteId,p.organizationId,p.roomId].every(uuid)||
         !Number.isSafeInteger(p.guests)||p.guests<1||typeof p.arrival!=='string'||typeof p.departure!=='string'||
         (confirm&&(!uuid(p.requestId)||!Number.isSafeInteger(p.expectedTotal)||p.expectedTotal<0)))return reply(400);
      async function current(){
        const actor=await resolve(bearer[1]);
        if(actor?.verified!==true||!uuid(actor.id)||actor.siteId!==p.siteId||
           actor.organizationId!==p.organizationId||!['manager','reception','group_sales'].includes(actor.role))return null;
        return actor;
      }
      const actor=await current();if(!actor)return reply(403);
      const {room,rates}=await inventory(actor,p.roomId);
      if(room?.id!==p.roomId||room.organizationId!==p.organizationId||room.siteId!==p.siteId)return reply(403);
      if((await current())?.id!==actor.id)return reply(403);
      const payload={room,actor,rates,request:{roomId:p.roomId,arrival:p.arrival,departure:p.departure,
        guests:p.guests,offline:false,...(confirm?{id:p.requestId,expectedTotal:p.expectedTotal}:{})}};
      const result=await (confirm?calendar.confirm(payload):calendar.availability(payload));
      if(result.status!==(confirm?'committed':'available'))return reply(409,{status:'unavailable'});
      return reply(200,{...result,organizationId:p.organizationId,siteId:p.siteId,roomId:p.roomId,
          arrival:p.arrival,departure:p.departure,guests:p.guests});
    }catch{return reply(503)}
  };
}

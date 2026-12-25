import {createSessionBroker} from '../../server/session-broker.mjs';

// Reuse the verified public settings from the Kiosko build. No fallback to a foreign project.
const family='https://idupfjbkwjcavyisxteo.supabase.co';
export function onRequest({request,env={}}){
 const origin=new URL(request.url);
 if(origin.protocol!=='https:'||env.VITE_KIOSKO_RPC_ORIGIN!==family||
    !/^sb_publishable_[A-Za-z0-9_-]+$/.test(env.VITE_KIOSKO_PUBLISHABLE_KEY??'')){
  return Response.json({error:'SESSION_NOT_CONFIGURED'},{status:503,headers:{'Cache-Control':'no-store'}});
 }
 const broker=createSessionBroker({
  authOrigin:family,appOrigin:origin.origin,publishableKey:env.VITE_KIOSKO_PUBLISHABLE_KEY
 });
 return broker(request);
}

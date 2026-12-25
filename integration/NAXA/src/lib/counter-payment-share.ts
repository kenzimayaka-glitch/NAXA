import {createHash} from "node:crypto";
import {authenticateSupabaseBearer} from "@/lib/supabase/bearer-auth";
import {supabaseAdmin} from "@/lib/supabase/admin";
import {isPayerSmsEligibleForAutomaticMatch,parsePromoteurPaymentSms} from "@/lib/promoteurPaymentSms";
const reply=(value:object,status=200)=>Response.json(value,{status,headers:{"Cache-Control":"no-store"}});
export async function handleCounterPaymentShare(request:Request){
 try {
  const auth=await authenticateSupabaseBearer(request);
  if(!auth.ok) return reply({error:"Session indisponible."},auth.status);
  const body=await request.json();
  const id=String(body.intentId??"");
  if(!/^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/i.test(id)) return reply({error:"Intention invalide."},400);
  const visible=await auth.supabase.rpc("naxa_counter_qr_status_qa",{p_intent:id});
  if(visible.error||!visible.data||visible.data.id!==id||!Number.isSafeInteger(visible.data.amount)||visible.data.amount<=0) return reply({error:"Intention indisponible."},403);
  const phase=visible.data.status;
  if(!["claimed","payment_started","waiting_merchant","paired_review","settled"].includes(phase)||
     (phase==="settled"&&body.action!=="refresh"))return reply({error:"Intention indisponible. Vérifiez le ticket."},409);
  const db=supabaseAdmin();
  if(body.action==="refresh"){
   const {data,error}=await db.rpc("naxa_counter_qr_refresh_qa",{p_intent:id,p_actor:auth.user.id});
   return error||!["waiting_debit","waiting_merchant","paired_review_not_paid","already_paired_review","settled"].includes(data)?reply({error:"Vérification indisponible."},409):reply({status:data});
  }
  if(body.action!=="share"||body.consent!==true) return reply({error:"Accord de partage requis."},400);
  const channel=body.channel;
  const sms=String(body.smsText??"").trim();
  if((channel!=="mtn_momo"&&channel!=="orange_money")||sms.length<5||sms.length>8000) return reply({error:"SMS incomplet."},400);
  const parsed=parsePromoteurPaymentSms(sms,channel);
  if(!parsed||parsed.amount!==visible.data.amount||!isPayerSmsEligibleForAutomaticMatch(parsed)) return reply({error:"SMS non reconnu. Ne payez pas une seconde fois."},422);
  const debit={...parsed,source:"authenticated_voluntary_sms_share",sha256:createHash("sha256").update(sms).digest("hex")};
  const {data,error}=await db.rpc("naxa_counter_qr_share_qa",{p_intent:id,p_client:auth.user.id,p_debit:debit});
  if(error||!["waiting_merchant","paired_review_not_paid","already_paired_review"].includes(data)) return reply({error:"Vérification manuelle nécessaire. Ne payez pas une seconde fois."},409);
  return reply({status:data},202);
 }catch{return reply({error:"Vérification indisponible."},503)}
}
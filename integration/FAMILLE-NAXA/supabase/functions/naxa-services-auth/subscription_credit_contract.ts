type Channel = "mtn_momo" | "orange_money";
export type CreditProof = {ref:string;amount:number;payer:string;destination:string;occurredAt:string};
export function parseSubscriptionCredit(sms:unknown,channel:Channel,destination:string,capturedAt:string):CreditProof|null {
 if(typeof sms!=="string"||sms.length<12||sms.length>8000)return null;
 const t=sms.normalize("NFD").replace(/\p{Cf}/gu,"").replace(/[\u0300-\u036f]/g,"").toLowerCase().replace(/\s+/g," ").trim();
 // Keep the credit aligned with the payment companion and GrillaD parser.
 if (/\b(?:o[\s.-]*t[\s.-]*p|p[\s.-]*i[\s.-]*n|passcode|password|secret|mot\s+de\s+passe|code\s+(?:(?:de\s+|d['’]\s*)?(?:verification|confirmation|securite|authentification|connexion)|confidentiel|(?:a\s+)?usage\s+unique)|(?:verification|security|authentication|login|confirmation|one[\s-]+time)\s+(?:password|code))\b/u.test(t) ||
     (t.match(/\b(?:financial transaction id|identifiant de transaction financiere|id transaction)\s*:/gu)?.length ?? 0)!==1 ||
     (t.match(/\b(?:you have received|vous avez recu|your payment(?: of)?|votre paiement de|paiement de|payment de)\b/gu)?.length ?? 0)!==1) return null;
 const captured=new Date(capturedAt);if(!Number.isFinite(captured.getTime()))return null;
 let ref:string|undefined, amount:string|undefined,payer:string|undefined,occurredAt=captured.toISOString();
 if(channel==="mtn_momo"){
  const a=t.match(/(?:vous avez recu|you have received) ([0-9][0-9 .,]*)\s*(?:xaf|fcfa)\s*(?:de|from)\s+.+?\(([0-9]{8,15})\)\s+(?:sur votre compte mobile money|to your mobile money account)\s+(?:a|at)\s+(\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2})/);
  if(!a)return null;
  ref=t.match(/(?:financial transaction id|identifiant de transaction financiere)\s*:\s*([a-z0-9-]+)/)?.[1];
  amount=a[1];payer=a[2];const at=new Date(a[3].replace(" ","T")+"+01:00");if(!Number.isFinite(at.getTime())||
    new Date(at.getTime()+3600000).toISOString().slice(0,19)!==a[3].replace(" ","T"))return null;occurredAt=at.toISOString();
 }else if(channel==="orange_money"){
  const a=t.match(/payment de ([0-9]{8,15})\s+.+?\s+par ([0-9]{8,15})\s+.+?\s+reussi[.]?\s+informations detaillees:\s*id transaction:\s*([a-z0-9.]+),\s*montant transaction:\s*([0-9][0-9 .,]*)\s*fcfa/);
  if(!a||a[1].slice(-9)!==destination.slice(-9))return null;
  payer=a[2];ref=a[3];amount=a[4];
 }else return null;
 const normalized=(ref??"").toUpperCase().replace(/[^A-Z0-9]/g,"");
 const whole=amount.trim().replace(/[,.]00$/,"");
 if(!/^(?:[0-9]+|[0-9]{1,3}([ ,.])[0-9]{3}(?:\1[0-9]{3})*)$/.test(whole))return null;
 const number=Number(whole.replace(/\D/g,""));const phone=(payer??"").slice(-9);
 if(normalized.length<6||normalized.length>100||!Number.isSafeInteger(number)||number<=0||number>2147483647||!/^6\d{8}$/.test(phone))return null;
 return {ref:normalized,amount:number,payer:phone,destination,occurredAt};
}

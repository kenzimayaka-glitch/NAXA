type Channel = "mtn_momo" | "orange_money";
export type CreditProof = {ref:string;amount:number;payer:string;destination:string;occurredAt:string};

// XAF is integral. A provider may print .00 or ,00 but the two zeroes are
// never part of the principal. Reject inconsistent grouping and fractions.
function amountXaf(source: string): number | null {
  const text = source.trim();
  const decimal = text.match(/([.,])00$/);
  const whole = decimal ? text.slice(0, -3) : text;
  if (decimal && whole.includes(decimal[1])) return null;
  if (!/^\d+$/.test(whole) && !/^\d{1,3}([ ,.])\d{3}(?:\1\d{3})*$/.test(whole)) return null;
  const amount = Number(whole.replace(/[ ,.]/g, ""));
  return Number.isSafeInteger(amount) && amount > 0 ? amount : null;
}

export function enrolledCreditDevice(
  rows: unknown, deviceId: string, adminId: string, sessionId: string,
): {id: string; channel: Channel; destination: string} | null {
  if (!deviceId || !adminId || !sessionId || !Array.isArray(rows) || rows.length !== 1) return null;
  const row = rows[0];
  if (!row || row.id !== deviceId.toLowerCase() || row.auth_user_id !== adminId ||
      row.session_id !== sessionId || row.active !== true || row.sms_capture_allowed !== true ||
      (row.channel !== "mtn_momo" && row.channel !== "orange_money") ||
      typeof row.destination_reference !== "string" || !/^[A-Z0-9]{4,80}$/.test(row.destination_reference)) return null;
  return {id: row.id, channel: row.channel, destination: row.destination_reference};
}

export function captureResult(value: unknown) {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const {status, intent_id: intent} = value as Record<string, unknown>;
  if (!["pending", "matched", "review", "rejected"].some(s => s === status)) return null;
  if (intent !== null && (typeof intent !== "string" ||
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(intent))) return null;
  if (status === "matched" && !intent) return null;
  return {status, intent_id: intent};
}

export function parseSubscriptionCredit(sms:unknown,channel:Channel,destination:string,capturedAt:string):CreditProof|null {
 if(typeof sms!=="string"||sms.length<12||sms.length>8000)return null;
 const t=sms.normalize("NFD").replace(/[\u0300-\u036f]/g,"").toLowerCase().replace(/\s+/g," ").trim();
 if(!/^[A-Z0-9]{4,80}$/.test(destination))return null;
 // A pasted chain of notifications must not combine a principal with a different reference.
 if((t.match(/vous avez recu|you have received|payment de /g)??[]).length!==1)return null;
 const captured=new Date(capturedAt);if(!Number.isFinite(captured.getTime()))return null;
 let ref:string|undefined, amount:string|undefined,payer:string|undefined,occurredAt=captured.toISOString();
 if(channel==="mtn_momo"){
  const a=t.match(/(?:vous avez recu|you have received) ([0-9][0-9 .,]*)\s*(?:xaf|fcfa)\s*(?:de|from)\s+.+?\(([0-9]{8,15})\)\s+(?:sur votre compte mobile money|to your mobile money account)\s+(?:a|at)\s+(\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2})/);
  if(!a)return null;
  if((t.match(/financial transaction id|identifiant de transaction financiere/g)??[]).length!==1)return null;
  ref=t.match(/(?:financial transaction id|identifiant de transaction financiere)\s*:\s*([a-z0-9-]+)/)?.[1];
  amount=a[1];payer=a[2];const at=new Date(a[3].replace(" ","T")+"+01:00");if(!Number.isFinite(at.getTime()))return null;
  // Round-trip Douala civil time to reject month rollover and 24:00.
  if(new Date(at.getTime()+3600000).toISOString().slice(0,19)!==a[3].replace(" ","T"))return null;
  if(at.getTime()<captured.getTime()-86400000 || at.getTime()>captured.getTime()+300000)return null;
  occurredAt=at.toISOString();
 }else if(channel==="orange_money"){
  const a=t.match(/payment de ([0-9]{8,15})\s+.+?\s+par ([0-9]{8,15})\s+.+?\s+reussi[.]?\s+informations detaillees:\s*id transaction:\s*([a-z0-9.]+),\s*montant transaction:\s*([0-9][0-9 .,]*)\s*fcfa/);
  const merchant=(id:string)=>/^2376\d{8}$/.test(id)?id.slice(3):id;
  if(!a||merchant(a[1])!==merchant(destination)||(t.match(/id transaction\s*:/g)??[]).length!==1)return null;
  payer=a[2];ref=a[3];amount=a[4];
 }else return null;
 const normalized=(ref??"").toUpperCase().replace(/[^A-Z0-9]/g,"");const number=amountXaf(amount??"");const phone=(payer??"").slice(-9);
 if(normalized.length<6||normalized.length>100||number===null||!/^(?:237)?6\d{8}$/.test(payer??"")||!/^6\d{8}$/.test(phone))return null;
 return {ref:normalized,amount:number,payer:phone,destination,occurredAt};
}

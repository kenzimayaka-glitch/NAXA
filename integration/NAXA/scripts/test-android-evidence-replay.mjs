import { readFileSync } from "node:fs";
import { stripTypeScriptTypes } from "node:module";
import { createHash } from "node:crypto";
import assert from "node:assert/strict";
import test from "node:test";

const read = file => readFileSync(new URL("../" + file, import.meta.url), "utf8");
const compile = text => import("data:text/javascript," + encodeURIComponent(stripTypeScriptTypes(text)));
const parser = await compile(read("src/lib/promoteurPaymentSms.ts"));
const {parsePromoteurPaymentSms: parse, isPayerSmsEligibleForAutomaticMatch: eligible} = parser;
const english = amount => "Your payment of " + amount + " XAF to Test (237650123456) was successful at 2026-12-25 15:12:10. Financial Transaction ID: TEST0001";
const french = amount => "Votre paiement de " + amount + " XAF à Test (237650123456) a été finalisé à 2026-12-25 15:12:10. Identifiant de transaction financière : TEST0001";
const credit = amount => "You have received " + amount + " XAF from Test (237650123456) to your mobile money account at 2026-12-25 15:12:10. Financial Transaction ID: TEST0001";
const channel = "mtn_momo";
if (process.env.PRE_CHANGE_PARSER) {
  const before = (await compile(readFileSync(process.env.PRE_CHANGE_PARSER,"utf8"))).parsePromoteurPaymentSms;
  console.log("BEFORE", {
    englishRecognized: !!before(english("5000"), channel),
    reportedAmountFor5000: before(french("5,000.00"),channel)?.amount,
    impossibleDateAccepted: !!before(french("5000").replace("2026-12-25","2026-02-30"),channel)?.occurredAt
  });
}
for (const [name,format] of [["FR",french],["EN",english],["EN without of", n=>english(n).replace(" of "," ")]]) {
  test("Matching payer amount and timestamp in " + name, () => {
    for (const n of ["5,000.00","5 000","5000,00","5 000","5.000,00","5000"]) {
      const parsed = parse(format(n),channel);
      assert.equal(parsed.amount,5000);
      assert.equal(parsed.occurredAt,"2026-12-25T14:12:10.000Z");
      assert.equal(eligible(parsed),true);
      assert.equal(eligible(parsed,{amountManuallyEdited:true}),false);
      assert.equal(parser.validatePromoteurPaymentSms(parsed,{channel,amount:5000},
        {provenance:"authenticated_android",now:new Date("2026-12-25T14:13:00Z")}).eligibleForAutomaticConfirmation,false);
    }
  });
}
test("Malformed or overflowing amounts cannot be matched on either side", () => {
  for (const n of ["0","5,05","2.50","2 44","1,000.000","2147483648","10,0,0"]) {
    for (const f of [french,english,credit]) {
      const p = parse(f(n),channel);
      assert.equal(p?.amount ?? null, null);
      assert.equal(eligible(p),false);
    }
  }
});
test("Invalid calendar and hour, valid leap day", () => {
  for (const at of ["2026-02-30 12:34:56","2026-04-31 12:34:56","2026-12-25 24:00:00"]) {
    const p = parse(english("2500").replace("2026-12-25 15:12:10",at),channel);
    assert.equal(p.occurredAt,null);
    assert.equal(eligible(p),false);
  }
  assert.equal(parse(french("2500").replace("2026-12-25","2024-02-29"),channel).quality,"complete");
});
test("Orange Money grouped amount, malformed grouping and fractional amount", () => {
  const orange = a => parse("Paiement de NAXA réussi par 237690001122 ID transaction: ABC123456, montant: "+a+" FCFA","orange_money");
  assert.equal(orange("5.000,00").amount,5000);
  assert.equal(eligible(orange("2 44")),false);
  assert.equal(eligible(orange("2500,50")),false);
});
test("Amount contradiction and late declaration require review", () => {
  const p = parse(english("2500"),channel);
  for (const [amount,now] of [[2499,"2026-12-25T14:13:00Z"],[2500,"2026-12-26T14:12:11Z"]]) {
    const decision=parser.validatePromoteurPaymentSms(p,{amount,channel},{provenance:"authenticated_android",now:new Date(now)});
    assert.equal(decision.status,"manual_review");
    assert.equal(decision.eligibleForAutomaticConfirmation,false);
  }
});

// Execute the original handlers with synthetic session and storage boundaries only.
function handler(file, method, deps) {
  const src = stripTypeScriptTypes(read(file).replace(/^import .*?;\r?\n/gm,""))
    .replace(/^export /gm,"");
  return Function(...Object.keys(deps),src+"\nreturn "+method)(...Object.values(deps));
}
function setup() {
  const events = new Map(), writes=[];
  const device = {id:"test-device",user_id:"customer",workspace_type:"pharmacie",workspace_id:"site",
    device_token_hash:"fixture",is_active:true,sms_consent_at:"yes"};
  const reservationId = "00000000-0000-4000-a000-000000000001";
  const tables = {
    naxa_payment_notification_devices: device, profiles: {id:"customer",actif:true,role:"client",age_verified:true},
    reservations:{id:reservationId,client_id:"customer",mode:"commande"}
  };
  const state = {down:false, tables, device, events, writes};
  const db = {
    rpc: async name => ({data:name==="naxa_business_function" ? "client" : null}),
    from(table) {
      const filters={};
      return {
        select(){return this},
        eq(key,val){filters[key]=val;return this},
        async maybeSingle(){
          const row=tables[table];
          return {data:row && Object.entries(filters).every(([k,v])=>row[k]===v) ? row : null};
        },
        insert(row){
          writes.push(table);
          assert.equal(table,"naxa_payment_evidence_intake");
          return {select:()=>({single: async ()=>{
            if(state.down)return {error:{code:"offline"}};
            if(events.has(row.source_payload_sha256))return {error:{code:"23505"}};
            const data={...row,id:"evt-1"};events.set(row.source_payload_sha256,data);return {data};
          }})};
        },
        update(row){
          writes.push(table); assert.equal(table,"naxa_payment_notification_devices");
          assert.deepEqual(Object.keys(row).sort(),["last_seen_at","updated_at"]);return this;
        }
      };
    }
  };
  const dependencies = {createHash,NextResponse:Response,supabaseAdmin:()=>db,
    authenticateSupabaseBearer:async()=>({ok:true,user:{id:"customer"},supabase:db}),
    resolvePaymentPharmacyReader:async()=>"site",hashDeviceToken:()=>"fixture",parsePromoteurPaymentSms:parse};
  const post=handler("src/app/api/paiements/android-sms/route.ts","POST",dependencies);
  const get=handler("src/app/api/client/paiements/livraison/confirmation/[reservationId]/route.ts","GET",dependencies);
  const body={deviceId:device.id,deviceToken:"x".repeat(32),canal:channel,smsText:credit("5,000.00"),
    senderOriginAddress:"MobileMoney",smsReceivedAt:new Date().toISOString()};
  const send=()=>post({json:async()=>body});
  const status=()=>get({headers:new Headers({Authorization:"Bearer fixture"})},{params:Promise.resolve({reservationId})});
  return {state,body,send,status,reservationId};
}
test("Failure, retry, exact replay and read-back do not issue a receipt",async()=>{
  const {state,body,send,status}=setup();
  state.down=true;
  assert.equal((await send()).status,503);
  assert.equal(state.events.size,0);
  state.down=false;
  const res=await send();
  assert.equal(res.status,202);
  assert.equal((await res.json()).status,"waiting_for_pair");
  assert.equal((await (await send()).json()).status,"duplicate");
  assert.equal(state.events.size,1);
  const [event]=state.events.values();
  assert.equal(event.direction,"merchant_credit");
  assert.equal(event.amount,5000);
  assert.equal(event.match_status,"manual_review");
  assert.equal(JSON.stringify(event).includes(body.smsText),false);
  assert.deepEqual([...new Set(state.writes)],["naxa_payment_evidence_intake","naxa_payment_notification_devices"]);
  const read=await status();
  assert.equal(read.status,200);
  assert.equal(read.headers.get("cache-control"),"no-store");
  assert.equal((await read.json()).status,"not_submitted");
});
test("Revocation and expired collection window stop the intake",async()=>{
  const {state,body,send}=setup();
  state.device.sms_consent_at=null;
  assert.equal((await send()).status,403);
  state.device.sms_consent_at="ok";
  body.smsReceivedAt=new Date(Date.now()-8*86400000).toISOString();
  assert.equal((await send()).status,400);
  assert.deepEqual(state.writes,[]);
});
test("A receipt must belong to both client and order. POS remains pending.",async()=>{
  const {state,status,reservationId}=setup();
  const row={reservation_id:reservationId,client_id:"customer"};
  state.tables.naxa_delivery_payment_records={...row,sms_match_status:"awaiting_merchant_sms"};
  for(const wrong of [{client_id:"other"},{reservation_id:"other"}]){
    state.tables.naxa_delivery_payment_confirmations={...row,...wrong,receipt_number:"foreign"};
    const actual=await (await status()).json();
    assert.equal(actual.status,"awaiting_merchant_sms");
    assert.equal(actual.confirmation,undefined);
  }
  state.tables.naxa_delivery_payment_confirmations={...row,receipt_number:"TEST-1",amount_fcfa:5000};
  for(let n=0;n<2;n++){
    const current=await (await status()).json();
    assert.equal(current.status,"financially_confirmed_waiting_pos");
    assert.equal(current.confirmation.receiptNumber,"TEST-1");
  }
  assert.deepEqual(state.writes,[]);
});

test("A redelivery with a new phone timestamp remains one credit even with competing requests", async()=>{
  const {state,body,send,status}=setup();
  const now=Date.now();
  body.smsReceivedAt=new Date(now-1000).toISOString();
  const results=await Promise.all([send(),send()]);
  assert.deepEqual(results.map(x=>x.status).sort(),[200,202]);
  body.smsReceivedAt=new Date(now).toISOString();
  assert.equal((await (await send()).json()).status,"duplicate");
  assert.equal(state.events.size,1);
  body.smsText=credit("4999");
  assert.equal((await send()).status,202);
  assert.equal(state.events.size,2); // Disagreement remains visible to the reviewer
  assert.deepEqual([...state.events.values()].map(e=>e.amount),[5000,4999]);
  assert.ok([...state.events.values()].every(e=>e.match_status==="manual_review"));
  assert.equal((await (await status()).json()).status,"not_submitted");
});

test("An exact retry of a pre-upgrade message keeps its old idempotency boundary",async()=>{
  const {state,body,send}=setup();
  const {deviceId,canal:channel,senderOriginAddress:sender,smsReceivedAt,smsText}=body;
  state.tables.naxa_payment_evidence_intake={id:"old",device_id:deviceId,
    source_payload_sha256:createHash("sha256").update(JSON.stringify({deviceId,channel,sender,smsReceivedAt,smsText})).digest("hex")};
  assert.equal((await (await send()).json()).status,"duplicate");
  assert.deepEqual(state.writes,[]);
});

test("Debits, compound credits, private codes and truncated payloads cannot enter credit intake",async()=>{
  const {state,body,send}=setup();
  for (const text of [french("5000"),credit("5000")+" "+credit("5000"),credit("5.25"),
      credit("5000")+" ID Transaction : TEST02", credit("5000")+" O.T.P. 1234",
      credit("5000")+" code de sécurité 1234",credit("5000")+" one-time password 1234"]) {
    body.smsText=text;
    assert.equal((await send()).status,422);
  }
  body.smsText=credit("5000")+"x".repeat(8000);
  assert.equal((await send()).status,400);
  assert.deepEqual(state.writes,[]);
});

test("Independent GrillaD and NAXA+ parsers give the same result for both sides",async()=>{
  const other=await compile(read("../FAMILLE-NAXA/supabase/functions/grillad/naxa-payment-sms.ts"));
  for(const message of [english("5,000.00"),french("5000,00"),credit("5 000,00"),credit("50,01"),
      credit("5")+" "+french("5"),english("5000").replace("2026-12-25","2026-02-30")]){
    assert.deepEqual(other.parsePromoteurPaymentSms(message,channel),parse(message,channel));
  }
  const orange="Paiement de NAXA réussi par 237690001122 ID transaction: ABC123456, montant: 5 000 FCFA";
  assert.equal(parse(orange+" "+orange,"orange_money"),null);
  assert.equal(parse(english("5000")+" "+orange,channel),null);
});

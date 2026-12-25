import {parseSubscriptionCredit} from "./subscription_credit_contract.ts";
function assert(value:unknown,message:string){if(!value)throw new Error(message);}
Deno.test("central capture recognizes complete MTN credit, not debit or short notification",()=>{
 const good="You have received 3,000 XAF from Fixture (237690000071) to your Mobile Money account at 2026-11-25 10:00:00. Financial transaction ID: TX-FIXTURE-123";
 const p=parseSubscriptionCredit(good,"mtn_momo","237690000072","2026-11-25T09:00:01Z");
 assert(p?.amount===3000&&p.ref==="TXFIXTURE123"&&p.payer==="690000071"&&p.occurredAt==="2026-11-25T09:00:00.000Z","MTN credit parsing failed");
 assert(parseSubscriptionCredit("Your payment of 3000 XAF was successful","mtn_momo","237690000072","2026-11-25T09:00:01Z")===null,"Debit accepted as credit");
});
Deno.test("Orange credit must target the enrolled merchant",()=>{
 const good="Payment de 237690000072 NAXA par 237690000071 Fixture reussi. Informations detaillees: ID transaction: AB.CD1234, montant transaction: 3000 FCFA";
 const p=parseSubscriptionCredit(good,"orange_money","237690000072","2026-11-25T09:00:01Z");
 assert(p?.ref==="ABCD1234"&&p.amount===3000,"Orange credit parsing failed");
 assert(parseSubscriptionCredit(good,"orange_money","237690000099","2026-11-25T09:00:01Z")===null,"Wrong beneficiary accepted");
});

Deno.test("FCFA integral on both channels, no mixed messages, codes or impossible dates",()=>{
 const mtn=(s:string)=>"You have received "+s+" XAF from Test (237690000071) to your Mobile Money account at 2026-12-25 10:00:00. Financial transaction ID: TEST-1234";
 const orange=(s:string)=>"Payment de 237690000072 Test par 237690000071 Name reussi. Informations detaillees: ID transaction: AB.CD1234, montant transaction: "+s+" FCFA";
 for(const channel of ['mtn_momo','orange_money'] as const){
  const parse=(s:string)=>parseSubscriptionCredit(s,channel,'237690000072','2026-12-25T09:00:01Z');
  const format=channel==='mtn_momo'?mtn:orange;
  for(const s of ['3,000.00','3 000,00','3000','3.000,00'])assert(parse(format(s))?.amount===3000,'wrong amount');
  for(const s of ['300.01','3 00','0','2147483648'])assert(!parse(format(s)),'invalid amount');
  for(const tail of [' O.T.P. 1234',' ID transaction: TEST1234',' '+orange('3000'),' '+mtn('3000')])assert(!parse(format('3000')+tail),'mixed messages');
 }
 assert(!parseSubscriptionCredit(mtn('3000').replace('2026-12-25','2026-02-30'),'mtn_momo','237690000072','2026-03-02T09:00:01Z'),'invalid calendar');
});

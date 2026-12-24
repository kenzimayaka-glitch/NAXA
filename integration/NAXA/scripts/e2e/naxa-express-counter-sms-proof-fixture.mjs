import assert from "node:assert/strict";
import {createHash} from "node:crypto";
import {parsePromoteurPaymentSms,isPayerSmsEligibleForAutomaticMatch} from "../../src/lib/promoteurPaymentSms.ts";
const date=new Date(Date.now()+3600000).toISOString().slice(0,19).replace("T"," ");
const cases=[
  ["mtn_momo","MobileMoney","qa-mtn-7781",
    `Votre paiement de 5750 XAF à Pharmacie fictive (237600000002) a été finalisé à ${date}. Identifiant de transaction financière : QA-MTN-7781`,
    `Vous avez reçu 5750 XAF de Client fictif (237600000001) sur votre compte Mobile Money à ${date}. Identifiant de transaction financière : QA-MTN-7781`],
  ["orange_money","OrangeMoney","qaom7782",
    "Paiement de Pharmacie fictive réussi par 237600000001 confirmé. ID transaction: QAOM7782, montant: 5750 FCFA",
    "Payment de 237600000002 Pharmacie fictive par 237600000001 Client fictif réussi. Informations détaillées: ID transaction: QAOM7782, Montant transaction: 5750 FCFA"],
];
// Independent, newly parsed SMS pairs for QR claim (not edited structured evidence).
cases.push(...cases.map(([channel,sender,reference,payer,merchant])=>{
  const original=channel==="mtn_momo"?"QA-MTN-7781":"QAOM7782";
  const next=channel==="mtn_momo"?"QR-MTN-123456":"QROM123456";
  return [channel,sender,next.toLowerCase(),payer.replaceAll(original,next),merchant.replaceAll(original,next)];
}));
const all=cases.map(([channel,sender,reference,payer,merchant])=>{
  const debit=parsePromoteurPaymentSms(payer,channel,sender);
  const credit=parsePromoteurPaymentSms(merchant,channel,sender);
  assert.ok(isPayerSmsEligibleForAutomaticMatch(debit),channel+" debit fixture parser did not recognize");
  assert.equal(credit?.direction,"merchant_credit"); assert.equal(credit?.success,true);
  assert.equal(debit.amount,5750); assert.equal(credit.amount,5750);
  assert.equal(debit.reference,reference); assert.equal(credit.reference,reference);
  assert.equal(isPayerSmsEligibleForAutomaticMatch(debit,{amountManuallyEdited:true}),false);
  assert.equal(isPayerSmsEligibleForAutomaticMatch(credit),false);
  return {channel,debit:{...debit,source:"authenticated_voluntary_sms_share",sha256:createHash("sha256").update(payer).digest("hex")},
    credit:{...credit,sha256:createHash("sha256").update(JSON.stringify({sender,merchant,fixture:true})).digest("hex")}};
});
console.log(JSON.stringify(all));

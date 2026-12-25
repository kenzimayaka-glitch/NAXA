// Read-only comparison. Never infer payment, export a buyer name or create an entry.
import {emptyFinanceReplica,projectFinancePage} from './finance-replica.mjs';
import {pullFinance} from './finance-transport.mjs';
import {readCanonical} from './canonical-transport.mjs';
import {deliveredAmount} from './market.mjs';

export async function compareDeliveries({base,scope,token,fetcher,active}) {
  active();
  const remote=await readCanonical(base,token,scope,fetcher);
  let journal=emptyFinanceReplica(scope);
  const seen=new Set();
  for(let i=0;i<50;i++) {
    active();
    const page=await pullFinance(base,token,scope,journal.cursor,fetcher);
    for(const {receipt} of page.events) {
      if(seen.has(receipt.eventId))throw Error('DUPLICATE_FINANCE_EVENT');
      seen.add(receipt.eventId);
    }
    journal=projectFinancePage(journal,page);
    if(!journal)throw Error('INVALID_JOURNAL');
    if(!page.hasMore)break;
    if(i===49)throw Error('JOURNAL_LIMIT');
  }
  active();
  const latest=await readCanonical(base,token,scope,fetcher);
  if(latest.revision!==remote.revision||JSON.stringify(latest.snapshot.outbox)!==JSON.stringify(remote.snapshot.outbox))
    throw Error('MARKET_CHANGED');
  const end=await pullFinance(base,token,scope,journal.cursor,fetcher);
  if(end.events.length)throw Error('JOURNAL_CHANGED');
  active();
  const references=new Map(journal.entries.map(row=>[row.reference.trim().toLowerCase(),row]));
  const deliveries=new Map();
  let matched=0,missing=0,review=0;
  for(const order of remote.snapshot.orders??[]) {
    const amount=deliveredAmount(order);
    if(!amount)continue;
    const parts=order.deliveryParts??[{amountXaf:amount,reference:order.deliveryReference}];
    if(parts.reduce((sum,x)=>sum+x.amountXaf,0)!==amount)throw Error('DELIVERY_AMOUNT');
    for(const line of parts) {
      const ref=line.reference.trim().toLowerCase();
      if(!deliveries.has(ref))deliveries.set(ref,[]);
      deliveries.get(ref).push(line.amountXaf);
    }
  }
  for(const [ref,amounts] of deliveries) {
    const entry=references.get(ref);
    if(amounts.length!==1)review+=amounts.length;
    else if(!entry)missing++;
    else if(entry.nature==='income'&&entry.amountXaf===amounts[0])matched++;
    else review++;
  }
  return {siteId:scope.siteId,revision:remote.revision,cursor:journal.cursor,
    matched,missing,review,verifiedPayment:false,posted:false};
}

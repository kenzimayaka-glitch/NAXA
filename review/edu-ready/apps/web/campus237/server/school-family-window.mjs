// Display only. Eligibility remains a server decision. Recheck on the final
// response, even if a billing lookup crossed midnight in Cameroon.
const live=(value,at)=>Number.isSafeInteger(value) && value>at;
const douala=new Intl.DateTimeFormat('en-GB',{timeZone:'Africa/Douala',year:'numeric',month:'numeric'});
function period(ms) {
  if (!Number.isSafeInteger(ms) || ms<0 || ms>253402300799999) return null;
  const parts=Object.fromEntries(douala.formatToParts(ms).map(({type,value})=>[type,Number(value)]));
  return parts.month>=7 && parts.month<=9 ? parts.year : null;
}
export function displaySubscription(billing,at,expiresAt) {
  if (!billing || !Number.isSafeInteger(billing.serverNow) || billing.serverNow<0 ||
      billing.serverNow>at || !live(billing.validThrough,at) || billing.validThrough<expiresAt) return null;
  if (!live(expiresAt,at) || !Number.isSafeInteger(at) || at<0) return null;
  const {plan,source,until,trialStart}=billing;
  if (source==='summer') {
    const year=period(at);
    if (year===null || !live(until,at) || period(billing.serverNow)!==year || period(until-1)!==year) return null;
  }
  if (source==='free') {
    if (plan!=='free' || until!==null || trialStart!=null) return null;
  } else {
    if (!live(until,at) || until<expiresAt) return null;
    if (source==='trial') {
      if (plan!=='premium' || !Number.isSafeInteger(trialStart) || trialStart<0 ||
          trialStart>billing.serverNow || trialStart+168*3600000!==until) return null;
    } else if (!['paid','summer'].includes(source) || !['access','premium'].includes(plan) ||
               trialStart!=null) return null;
  }
  return {plan,source,until,trialStart:trialStart??null,serverNow:at};
}

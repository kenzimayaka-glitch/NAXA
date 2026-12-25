// Optional B9 facts adapter. Accept only a published calendar with complete, verified coverage.
// Dates and local-day conversion are supplied by the trusted source, never by the device.
import {calculateWorkingPace} from '../bi/working-pace.mjs';
export function targetPeriodFacts(readPeriod){
  if(typeof readPeriod!=='function')throw Error('PERIOD_SOURCE_REQUIRED');
  return async (query,policy)=>{
    const {scope,subjectId,tenantId,type,asOf}=query;
    if(type!=='target'||policy.type!==type||tenantId!==policy.tenantId)throw Error('INVALID_TARGET');
    const assignment=scope.assignmentId===subjectId && policy.scope.assignmentId===subjectId;
    const unit=scope.unitId===subjectId && policy.scope.unitId===subjectId;
    if(assignment===unit||policy.scope.productId!==scope.productId||
      !Object.entries(policy.scope).every(([k,v])=>scope[k]===v))throw Error('INVALID_TARGET_SCOPE');
    const period=await readPeriod(structuredClone(query),{id:policy.policyId,version:policy.version});
    if(!period)return null;
    const {fact,calendar,localDay}=period;
    const pace=calculateWorkingPace({tenantId,subjectId,subjectKind:assignment?'personal':'unit',
      policy,calendar,fact,localDay,asOf});
    if(pace.status!=='OK')return null;
    return {...query,factIds:[pace.coverageId],input:{actual:fact.actual}};
  };
}

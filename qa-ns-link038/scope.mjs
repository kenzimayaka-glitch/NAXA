import {forSession} from './policy.mjs'
import {randomUUID as id} from 'node:crypto'
import assert from 'node:assert/strict'
const org=id(),site=id(),away=id(),actor=id(),program=id()
const session={app_code:'naxa-services',valid:true,require_password_change:false,
 account:{member_id:actor,organization_id:org,active_site_ids:[site],role_code:'promoter'}}
const access={organization_id:org,state:'active',paid_access:true,card_entitlement:true}
const p={org,site,program,enabled:true,code:'points'}
const scope=forSession(session,access,[p,{...p,site:away},{...p,org:id()}])
assert.deepEqual(scope.connected_card_programs,[{site,program,code:'points'}])
assert.deepEqual(scope.principal.grants,[{site,program}])
const denied=x=>{assert.equal(x.principal,null);assert.deepEqual(x.connected_card_programs,[])}
for(const change of [{valid:false},{app_code:'other'},{require_password_change:true},
 {account:{...session.account,role_code:'employee'}},{account:{...session.account,active_site_ids:[away]}}])
 denied(forSession({...session,...change},access,[p]))
for(const change of [{state:'expired'},{paid_access:false},{card_entitlement:'true'},{organization_id:id()}])
 denied(forSession(session,{...access,...change},[p]))
for(const items of [[p,p],[{...p,site:away}],[{...p,enabled:false}],[{...p,org:id()}],[]])
 denied(forSession(session,access,items))
console.log('PASS BRIDGE session + grant mapping: 1 allowed and 14 denied')

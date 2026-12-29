// Server-only. No production provider is configured. Never fall through to ordinary provisioning.
const uuid = /^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$/
const id = x => typeof x === 'string' && uuid.test(x)
const requireOK = ok => { if (!ok) throw Error('LOGISTICS_DENIED') }
const states = {
  request: ['pending'], approve: ['approved'], reserve: ['reserved'],
  status: ['pending','approved','reserved','assigned','accepted','linked','closed'],
  close: ['closed']
}
const product = 'naxa_logistics'
const policy = 'personal_pilot_039'
// actor is established by the existing STAFF guard. The caller supplies no tenant,
// beneficiary, site, credentials, consent, capability, duration or notification option.
export async function logisticsPilot(provider, actor, input) {
  requireOK(provider?.version === 1 && provider.enabled === true &&
    typeof provider.authorize === 'function' && typeof provider.transition === 'function' &&
    typeof provider.read === 'function' && id(actor?.id) && id(actor.session))
  requireOK(input?.app === product && input.version === 1 &&
    Object.keys(input).sort().join(',') === 'action,app,order_id,request_id,version' &&
    id(input.order_id) && id(input.request_id) && typeof input.action === 'string' &&
    Object.hasOwn(states,input.action))
  const {action,order_id,request_id} = input
  const key = Object.freeze({product,policy,order_id,request_id,action,operator:actor.id,session:actor.session})
  // The provider MUST also recheck the authority in the transaction taking the order lock.
  const authority = async () => {
    const g = await provider.authorize(key)
    requireOK(g?.allowed === true && g.synthetic === true && g.product === product &&
      g.policy === policy && g.operator === key.operator && g.session === key.session &&
      g.action === action && g.order_id === order_id && g.request_id === request_id &&
      id(g.tenant) && id(g.subject_ref) && id(g.issuer) && id(g.approver) &&
      g.issuer !== g.approver && g.session_current === true && g.mfa_satisfied === true &&
      g.operator === (action === 'approve' ? g.approver : g.issuer) &&
      g.no_delivery === true && g.isolated === true && g.targeted_shutdown === true &&
      g.auto_close === true && g.single_private_site === true)
    return Object.freeze({...key,tenant:g.tenant,subject_ref:g.subject_ref,issuer:g.issuer,approver:g.approver})
  }
  const scope = await authority()
  // A transport failure is ambiguous. Only status (never an automatic retry) can resolve it.
  if (action !== 'status') await provider.transition(scope)
  const receipt = await provider.read(scope)
  const after = await authority()
  requireOK(Object.keys(scope).every(k => after[k] === scope[k] && receipt?.[k] === scope[k]))
  requireOK(states[action].includes(receipt.state) && receipt.notification_count === 0 &&
    receipt.site_count === (['assigned','accepted','linked'].includes(receipt.state) ? 1 : 0))
  if (receipt.state === 'linked') requireOK(receipt.consent === true && receipt.linked === true)
  if (receipt.state === 'accepted') requireOK(receipt.consent === true)
  if (receipt.state === 'closed') requireOK(receipt.disabled === true && receipt.sessions === 0 &&
    receipt.active_links === 0 && receipt.active_grants === 0)
  return {ok:true,app:product,version:1,request_id,state:receipt.state}
}

import {createSessionBroker} from '../../server/session-broker.mjs';

const family = 'https://idupfjbkwjcavyisxteo.supabase.co';

export async function onRequest({request, env = {}}) {
  try {
    // Keep the server's trusted origin independent of the incoming Host header.
    const authOrigin = env.KIOSKO_SUPABASE_URL || env.VITE_KIOSKO_RPC_ORIGIN;
    const key = env.KIOSKO_PUBLISHABLE_KEY || env.VITE_KIOSKO_PUBLISHABLE_KEY;
    if (authOrigin !== family || (env.VITE_KIOSKO_RPC_ORIGIN && env.VITE_KIOSKO_RPC_ORIGIN !== family)) {
      throw Error('PROJECT_MISMATCH');
    }
    const broker = createSessionBroker({
      authOrigin,
      publishableKey: key,
      appOrigin: env.KIOSKO_WEB_ORIGIN
    });
    return await broker(request);
  } catch {
    return Response.json({error:'SESSION_UNAVAILABLE'}, {
      status:503, headers:{'Cache-Control':'no-store'}
    });
  }
}

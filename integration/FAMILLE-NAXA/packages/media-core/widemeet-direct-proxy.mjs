// Server-only WSS gateway. Bind .server on loopback behind TLS and keep the
// separate LiveKit HTTP API private. Fail closed when any live check is lost.
import {RoomServiceClient} from "livekit-server-sdk";
import {createMediaProxy} from "./signaling-proxy.mjs";
import {createWideMeetDirectAdmission} from "./widemeet-direct-admission.mjs";

export function createWideMeetDirectProxy({upstream,key,secret,supabaseUrl,serviceKey,
    allowedOrigins = new Set(), allowNative = true, onRemoved = () => {}}) {
  if (!/^[A-Za-z0-9_-]{8,128}$/.test(key) || !secret || secret.length < 32) throw Error("Invalid direct SFU credentials");
  const service = new RoomServiceClient(upstream,key,secret);
  const readAdmission = createWideMeetDirectAdmission({supabaseUrl,serviceKey});
  return createMediaProxy({
    upstream,key,secret,allowedOrigins,allowNative,readAdmission,checkEveryMs:500,
    onAdmit:async grant => {
      await service.createRoom({name:grant.room,emptyTimeout:60,maxParticipants:2});
    },
    onRevoke:async grant => {
      try {
        await service.removeParticipant(grant.room,grant.identity);
      } catch (error) {
        // A closed signaling socket may already have removed the participant.
        // Only release the revocation fence after the SFU confirms absence.
        const peers=await service.listParticipants(grant.room);
        if (peers.some(x=>x.identity===grant.identity)) throw error;
      }
      onRemoved(grant.room,grant.identity);
    },
  });
}

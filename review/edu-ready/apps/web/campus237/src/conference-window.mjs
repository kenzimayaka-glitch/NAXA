// The authenticated signalling response and the monotonic time of this
// request are the only inputs. An absolute device date is never compared to
// the server clock. A delayed or missing response cannot extend the lease.
export function conferenceClock(ticks=()=>performance.now()){
 let end=Infinity,heartbeat=Infinity,previous=-1,server=-1,valid=false;
 const reject=()=>{end=0;valid=false;throw Error('ROOM_UNAVAILABLE')};
 function begin(){
   const tick=ticks();
   if(!Number.isFinite(tick)||tick<0||tick<previous||tick>=end||tick>=heartbeat)reject();
   previous=tick;
   return tick;
 }
 function confirm(info,sent){
   const received=begin();
   if(!Number.isFinite(sent)||sent<0||sent>received||received-sent>=8000||
      info?.phase!=='admitted'||!Number.isSafeInteger(info.serverNow)||info.serverNow<0||
      info.serverNow<server||!Number.isSafeInteger(info.until))reject();
   const span=info.until-info.serverNow;
   if(span<=0||span>7200000)reject();
   end=Math.min(end,sent+span);
   server=info.serverNow;
   const wait=Math.floor(Math.min(8000-(received-sent),end-received));
   if(wait<=0)reject();
   heartbeat=received+wait;
   valid=true;
   return wait;
 }
 function current(){
   if(!valid)reject();
   return begin();
 }
 return {begin,confirm,current};
}

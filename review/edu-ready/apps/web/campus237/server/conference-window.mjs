// Private sessions are fixed to both principals, not just the requester.
// The school independently revalidates its grants and consent on each operation.
const requireRoom=valid=>{if(!valid)throw Error('ROOM_UNAVAILABLE')};
export function conferenceDeadline(teacher,student,until,now) {
  const values=[teacher.expiry,student.expiry,teacher.expiresAt,student.expiresAt,until];
  requireRoom(Number.isSafeInteger(now) && now>=0 && values.every(t=>Number.isSafeInteger(t)&&t>now));
  requireRoom(teacher.role==='teacher' && student.role==='student' && teacher.school===student.school &&
    teacher.ticket===student.ticket && typeof student.child==='string' && !!student.child);
  for(const key of ['actor','session','device','grant']) {
    requireRoom(typeof teacher[key]==='string'&&teacher[key]&&typeof student[key]==='string'&&student[key]&&
      teacher[key]!==student[key]);
  }
  requireRoom(until-now<=7200000);
  return Math.min(...values);
}
export function checkSeat(seat,account,context,now) {
  requireRoom(['role','school','actor','epoch','id','child'].every(k=>seat[k]===context[k]) &&
    ['actor','session','device','grant'].every(k=>seat[k]===account[k]) &&
    [context.expiresAt,account.expiry].every(t=>Number.isSafeInteger(t)&&t>now));
}
export function admittedWindow(room,account,context,now) {
  requireRoom(Number.isSafeInteger(now)&&now>=room.createdAt&&now>=room.lastSample);
  const until=Math.min(room.until,context.expiresAt,account.expiry);
  requireRoom(Number.isSafeInteger(until)&&until>now);
  // Once shortened by a fresh grant the room cannot regain time on another poll.
  room.until=until;
  room.lastSample=now;
  return {serverNow:now,until};
}

import assert from "node:assert/strict";
import {readFileSync} from "node:fs";
const files=["apps/web/naxa-services/src/erp/internal-meetings.tsx","apps/web/naxa-services/src/erp/meeting-collaboration.tsx","apps/android/naxa-services/src/main/java/cm/naxa/naxaservices/InternalMeetingsCard.kt","apps/android/naxa-services/src/main/java/cm/naxa/naxaservices/MeetingCollaborationCard.kt"];
for(const path of files)assert.doesNotMatch(readFileSync(path,"utf8"),/MeetingMediaPanel|livekit|request_meeting_recording|recording_requests|MeetingChange\.Recording|allow_screen|allow_mic|screen_allowed|recording_consent|media_grant|transcrib|screenShare/i,path);
assert.match(readFileSync("supabase/functions/naxa-services-meeting-media/index.ts","utf8"),/status:410/);
console.log("PASS NS_RETIRED_MEDIA_STATIC");

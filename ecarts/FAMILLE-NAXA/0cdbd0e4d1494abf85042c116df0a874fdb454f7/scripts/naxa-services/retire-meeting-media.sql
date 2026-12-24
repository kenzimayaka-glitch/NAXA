-- Retire meeting media and recording. Keep historical rows and agenda permissions.
revoke execute on function public.ns_meeting_media_grant(uuid), public.ns_request_meeting_recording(uuid,uuid,text) from public,anon,authenticated,service_role;
revoke all on table public.ns_meeting_recording_requests from public,anon,authenticated;
CREATE OR REPLACE FUNCTION public.ns_moderate_meeting(p_id uuid, p_event uuid, p_target uuid, p_action text)
 RETURNS boolean
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO ''
AS $function$
declare m public.ns_internal_meetings%rowtype; actor uuid;
begin
 select * into m from public.ns_internal_meetings where id=p_id for update;
 if not found or m.status<>'open' or not public.ns_meeting_can_host(p_id) or p_target is null or p_target=m.host_member_id or p_event is null or p_action is null or p_action not in ('lower_hand','allow_chat','deny_chat','exclude') then raise exception 'NS_MEETING_MODERATION_FORBIDDEN';end if;
 actor:=public.ns_current_member_id(m.org_id);
 if exists(select 1 from public.ns_meeting_moderation where id=p_event and meeting_id=p_id and actor_member_id=actor and target_member_id=p_target and action=p_action) then return true;end if;
 update public.ns_internal_meeting_invitees set
 hand_raised_at=case when p_action in ('lower_hand','exclude') then null else hand_raised_at end,
 screen_allowed=false,
 chat_allowed=case when p_action='allow_chat' then true when p_action in ('deny_chat','exclude') then false else chat_allowed end,
 excluded_at=case when p_action='exclude' then clock_timestamp() else excluded_at end
 where meeting_id=p_id and member_id=p_target and excluded_at is null;
 if not found then raise exception 'NS_MEETING_MODERATION_FORBIDDEN';end if;
 insert into public.ns_meeting_moderation(id,meeting_id,actor_member_id,target_member_id,action) values(p_event,p_id,actor,p_target,p_action);
 return true;
end $function$;
CREATE OR REPLACE FUNCTION public.ns_set_meeting_listener(p_id uuid, p_locale text, p_consent boolean DEFAULT NULL::boolean)
 RETURNS boolean
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO ''
AS $function$
declare m public.ns_internal_meetings%rowtype;
begin
 if p_consent is not null or not public.ns_meeting_can_read(p_id) or p_locale is null or p_locale not in ('fr','en','ff-CM','es','it','zh-CN','original') then raise exception 'NS_MEETING_FORBIDDEN_OR_INVALID'; end if;
 select * into m from public.ns_internal_meetings where id=p_id for update;
 if m.status not in ('scheduled','open') then raise exception 'NS_MEETING_STATE_CONFLICT'; end if;
 update public.ns_internal_meeting_invitees set listening_locale=p_locale where meeting_id=p_id and member_id=public.ns_current_member_id(m.org_id);
 return found;
end $function$;
do $test$
begin
 if has_function_privilege('authenticated','public.ns_meeting_media_grant(uuid)','execute') or has_function_privilege('authenticated','public.ns_request_meeting_recording(uuid,uuid,text)','execute') or has_table_privilege('authenticated','public.ns_meeting_recording_requests','select') then raise exception 'NS_RETIRED_ACCESS'; end if;
 if not has_function_privilege('authenticated','public.ns_moderate_meeting(uuid,uuid,uuid,text)','execute') or not has_function_privilege('authenticated','public.ns_set_meeting_listener(uuid,text,boolean)','execute') then raise exception 'NS_AGENDA_PERMISSION';end if;
end $test$;
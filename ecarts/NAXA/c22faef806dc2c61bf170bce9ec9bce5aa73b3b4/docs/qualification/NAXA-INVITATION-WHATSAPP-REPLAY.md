# Invitations WhatsApp : validation métier sur Supabase Replay hébergé

**Résultat : PASS en transaction annulée.** Le 20 décembre 2026, le projet hébergé Replay-2 (pas la production) a exécuté les migrations canoniques `20261220062000_naxa_access_invitations.sql` et `20261220062500_naxa_invitation_existing_staff_domains.sql` du candidat `0f7f1f60` sous un seul `BEGIN`/`ROLLBACK`, sans changer leurs gardes. Les six auxiliaires métier privés existants ont été appelés, sans stub. Émetteur, destinataire et tiers étaient des profils de recette préexistants ; établissement explicitement désigné non commercial.

- Émission Caisse par promoteur habilité et préparation WhatsApp à partir du numéro du dossier.
- Refus du tiers, acceptation par le bon compte, vérification d'une seule affectation Caisse au bon établissement, refus du rejeu.
- Aucun `sent_at` ; aucun appel à un fournisseur. Aucun nouveau compte, message ni rattachement durable.
- Après rollback : fonction d'invitation et table d'invitations toutes deux absentes, comme avant l'exécution.

Les migrations d'origine comportent chacune une enveloppe transactionnelle ; pour reproduire **en Replay seulement**, neutraliser ces enveloppes externes et les exécuter suivies du bloc de contrôle dans un unique lot transactionnel. Précontrôler les droits, les identités de recette, les déclencheurs et les protections du site. Ne jamais lancer cette recette en production et ne publier ni jetons, ni numéros, ni identifiants de témoins.

Cette preuve exécute les règles SQL authentiques en base hébergée, mais ne constitue ni un test du Cloudflare Worker, ni l'ouverture de WhatsApp, ni une expérience réelle après déploiement. La [preuve intégrée HTTP/PostgreSQL](https://github.com/audreymendomo23-netizen/NAXA/actions/runs/50616335441/job/156183910664) est distincte et utilise une base CI jetable. Le déploiement du pilote privé et la recette depuis l'interface hébergée restent ouverts.

## Bloc de contrôle reproductible

Démarrer avec `BEGIN; SET LOCAL lock_timeout='5s'; SET LOCAL statement_timeout='20s';`, appliquer les deux corps canoniques dans l’ordre indiqué en retirant uniquement leurs lignes `begin;` / `commit;`, puis exécuter le bloc suivant dans la même connexion. Le nom du site est une étiquette de fixture ; adapter uniquement à un site de recette explicitement non commercial autorisé. Les comptes de test sont sélectionnés au moment du contrôle et aucune valeur de contact n’est imprimée.

```sql
do $pilot$
declare issuer uuid; site uuid; recipient uuid; outsider uuid; target_email text; body jsonb; ticket uuid; link jsonb; token text; accepted jsonb;
begin
 select p.id,ph.id into strict issuer,site from auth.users u join public.profiles p on p.id=u.id join public.promoteur_pharmacies pp on pp.promoteur_id=p.id and pp.actif join public.pharmacies ph on ph.id=pp.pharmacie_id where p.role='promoteur' and p.actif and u.email like '%@example.invalid' and ph.nom='NAXA E2E — Pharmacie de recette (non commerciale)' and ph.actif;
 select p.id,u.email into recipient,target_email from auth.users u join public.profiles p on p.id=u.id where p.role='client' and p.actif and p.age_verified and p.consent_accepted_at is not null and p.date_of_birth is not null and p.username is not null and p.first_name is not null and p.last_name is not null and p.phone ~ '^(\+237|237)?6[0-9]{8}$' and u.email_confirmed_at is not null and u.email like '%@example.invalid' and not exists(select 1 from public.naxa_professional_assignments a where a.profile_id=p.id and a.pharmacie_id=site) order by p.id limit 1;
 select p.id into outsider from auth.users u join public.profiles p on p.id=u.id where p.role='client' and p.actif and u.email like '%@example.invalid' and p.id<>recipient order by p.id limit 1;
 if recipient is null or outsider is null then raise exception 'TEST_IDENTITY_NOT_READY'; end if;
 perform set_config('request.jwt.claim.sub',issuer::text,true);
 body:=jsonb_build_object('kind','staff','workspace','pharmacy','establishmentId',site,'role','caisse','email',target_email);
 ticket:=(public.naxa_invitation_command('create',body)#>>'{invitation,id}')::uuid;
 link:=public.naxa_invitation_command('whatsapp',jsonb_build_object('id',ticket));
 token:=link->>'token';
 if token is null or length(token)<>64 or link->>'phone' !~ '^2376[0-9]{8}$' then raise exception 'HANDOFF_NOT_READY'; end if;
 perform set_config('request.jwt.claim.sub',outsider::text,true);
 begin perform public.naxa_invitation_command('accept',jsonb_build_object('token',token)); raise exception 'WRONG_ACCOUNT_ACCEPTED';
 exception when insufficient_privilege then null; end;
 perform set_config('request.jwt.claim.sub',recipient::text,true);
 accepted:=public.naxa_invitation_command('accept',jsonb_build_object('token',token));
 if accepted->>'accepted' is distinct from 'true' or (select count(*) from public.naxa_professional_assignments a where a.profile_id=recipient and a.pharmacie_id=site and a.role_code='caisse')<>1 or not exists(select 1 from public.naxa_access_invitations where id=ticket and sent_at is null and accepted_by=recipient) then raise exception 'ACCEPTANCE_NOT_PERSISTED'; end if;
 begin perform public.naxa_invitation_command('accept',jsonb_build_object('token',token)); raise exception 'REPLAY_ACCEPTED';
 exception when insufficient_privilege then null; end;
 raise notice 'INVITATION_WHATSAPP_REPLAY_PASS';
end $pilot$;
rollback;
select to_regprocedure('public.naxa_invitation_command(text,jsonb)') is null as rolled_back, to_regclass('public.naxa_access_invitations') is null as no_invitation_table;
```

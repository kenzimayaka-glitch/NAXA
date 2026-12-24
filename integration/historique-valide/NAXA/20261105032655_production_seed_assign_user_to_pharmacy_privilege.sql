begin;
insert into public.naxa_privileges
  (code,family,description,delegable,governance_only,famille,libelle,niveau_min,niveau_max,governance,active)
values
  ('ASSIGN_USER_TO_PHARMACY','ORGANISATION','Affecter un utilisateur à une pharmacie',
   true,false,'ORGANISATION','Affecter un utilisateur à une pharmacie',1,2,false,true)
on conflict (code) do update set
  family=excluded.family,
  description=excluded.description,
  delegable=excluded.delegable,
  governance_only=false,
  famille=excluded.famille,
  libelle=excluded.libelle,
  niveau_min=excluded.niveau_min,
  niveau_max=excluded.niveau_max,
  governance=false,
  active=true;
commit;
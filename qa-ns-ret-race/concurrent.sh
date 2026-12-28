#!/usr/bin/env bash
set -euo pipefail
test "$GITHUB_REPOSITORY" = kenzimayaka-glitch/NAXA
test "$PGHOST" = "$RUNNER_TEMP"
cd "$RUNNER_TEMP"
db(){ psql -XqAt -v ON_ERROR_STOP=1 services_card_lab "$@"; }
db <<'SQL'
create table inputs as select gen_random_uuid() o, gen_random_uuid() s, gen_random_uuid() p, gen_random_uuid() h, gen_random_uuid() a, gen_random_uuid() src,gen_random_uuid() pay;
insert into ns_customers select h,o,s from inputs;
insert into ns_sales select src,o,s,h,4700,'posted' from inputs;
insert into ns_loyalty_programs select p,o,true from inputs;
insert into ns_payments select pay,o,s,src,null,4700,'confirmed',now() from inputs;
SQL
worker(){
 local who="$1" phase="$2"
 export PGAPPNAME="$who"
 {
   echo "begin; set local lock_timeout='12s';"
   echo "do \$\$begin perform set_config('lab.actor',a::text,true),set_config('lab.site',s::text,true) from inputs; end\$\$;"
   if [[ "$phase" = earn ]]; then
     echo "select card_qa.bind_credit(o,s,p,h,'sale',src,true) from inputs;"
   elif [[ "$who" = deviceA ]]; then
     echo "update ns_payments set status='refunded';"
   else
     echo "update ns_sales set status='voided';"
   fi
   if [[ "$who" = deviceA ]]; then
     echo "\\! touch ready"
     echo "\\! timeout 15 bash -c 'until test -f resume;do sleep 0.05;done'"
   fi
   echo 'commit;'
 } | db > "$who"
}
for mode in earn reverse; do
 worker deviceA "$mode" & a_pid=$!
 for i in {1..120}; do test -f ready && break; sleep .05; done
 test -f ready
 worker deviceB "$mode" & b_pid=$!
 locked=0
 for i in {1..70}; do
   if [[ "$(db -c "select count(*) from pg_stat_activity where application_name='deviceB' and cardinality(pg_blocking_pids(pid))>0")" = 1 ]];then locked=1;break;fi
   sleep .05
 done
 touch resume
 wait "$a_pid"
 wait "$b_pid"
 test "$locked" = 1
 if [[ "$mode" = earn ]];then
   grep -qx t deviceA
   grep -qx f deviceB
   test "$(db -c 'select count(*) from card_qa.credit')" = 1
 fi
 mv ready "ready-$mode"
 mv resume "resume-$mode"
 echo "PASS LOCKED $mode"
done
test "$(db -c 'select count(*)=1 and sum(amount)=4700 from card_qa.correction')" = t
echo PASS-SINGLE-COMPENSATION

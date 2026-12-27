import { captureResult, enrolledCreditDevice, parseSubscriptionCredit } from "./subscription_credit_contract.ts";
import { authorizedActiveSites } from "./scope_contract.ts";

function same(actual: unknown, expected: unknown) {
  if (JSON.stringify(actual) !== JSON.stringify(expected)) throw Error(JSON.stringify({actual, expected}));
}

const captured = "2026-11-25T09:00:01Z";
const destination = "237690000072";
const mtn = (amount: string) =>
  "You have received " + amount + " XAF from Fixture (237690000071) to your Mobile Money account at 2026-11-25 10:00:00. Financial transaction ID: TX-FIXTURE-123";
const orange = (amount: string) =>
  "Payment de 237690000072 NAXA par 237690000071 Fixture reussi. Informations detaillees: ID transaction: AB.CD1234, montant transaction: " + amount + " FCFA";
const read = (sms: string, at = captured) => parseSubscriptionCredit(sms, "mtn_momo", destination, at);
const readOrange = (sms: string) => parseSubscriptionCredit(sms, "orange_money", destination, captured);

Deno.test("Credits preserve whole XAF, including zero decimal display", () => {
  for (const text of ["3000", "3 000", "3.000", "3,000.00", "3.000,00", "3\u202f000,00", "3000.00"]) {
    same(read(mtn(text))?.amount, 3000);
    same(readOrange(orange(text))?.amount, 3000);
  }
  same(read(mtn("1,000,000.00"))?.amount, 1000000);
});
Deno.test("No rounding, concatenation, mixed grouping or unsafe integer", () => {
  for (const text of ["3,01", "3000.50", "3.0", "3.00.00", "1 000,000", "30 00", "0.00", "9007199254740992"]) {
    same(read(mtn(text)), null);
    same(readOrange(orange(text)), null);
  }
});
Deno.test("Reject duplicate credits, appended references and foreign number suffixes", () => {
  same(read(mtn("1000") + "\n" + mtn("3000")), null);
  same(read(mtn("1000") + " Financial transaction ID: SECOND-001"), null);
  same(read(mtn("1000").replace("237690", "999690")), null);
  same(readOrange(orange("3000").replace("237690000072", "999690000072")), null);
  same(readOrange(orange("3000").replace("237690000072", "690000072"))?.payer, "690000071");
});
Deno.test("Douala timestamps reject civil calendar rollover and 24:00", () => {
  same(read(mtn("5000").replace("11-25", "11-31"), "2026-12-01T09:00:01Z"), null);
  same(read(mtn("5000").replace("10:00:00", "24:00:00"), "2026-11-25T23:00:01Z"), null);
  same(read(mtn("5000").replace("2026-11-25", "2028-02-29"), "2028-02-29T09:00:01Z")?.amount, 5000);
});
Deno.test("Match the inclusive capture window of the ingestion procedure", () => {
  same(read(mtn("5000"), "2026-11-25T08:55:00Z")?.amount, 5000);
  same(read(mtn("5000"), "2026-11-25T08:54:59Z"), null);
  same(read(mtn("5000"), "2026-11-26T09:00:00Z")?.amount, 5000);
  same(read(mtn("5000"), "2026-11-26T09:00:01Z"), null);
});
const id = "00000000-0000-4000-8000-000000000010";
const row = {id, auth_user_id:"member-a", session_id:"session-a", active:true, sms_capture_allowed:true,
  channel:"mtn_momo", destination_reference:destination};
const device = (rows: unknown) => enrolledCreditDevice(rows, id, "member-a", "session-a");
Deno.test("Enrollment is unique and tied to device, member, session, capability and channel", () => {
  same(device([row]), {id,channel:"mtn_momo",destination});
  for (const invalid of [{id:"other"}, {auth_user_id:"member-b"}, {session_id:"session-b"}, {active:false},
    {sms_capture_allowed:false}, {channel:"cash"}, {destination_reference:""}]) same(device([{...row,...invalid}]), null);
  for (const rows of [null, [], [null], [row,row]]) same(device(rows), null);
});
Deno.test("Only explicit, complete credit outcome is returned to the terminal", () => {
  for (const status of ["pending","review","rejected"]) same(captureResult({status,intent_id:null}), {status,intent_id:null});
  same(captureResult({status:"matched",intent_id:id,private_note:"private"}), {status:"matched",intent_id:id});
  for (const input of [null, [], {}, {status:"matched",intent_id:null}, {status:"matched",intent_id:"bad"},
    {status:"confirmed",intent_id:id}, {status:"pending"}]) same(captureResult(input), null);
});
const site = {org_id:"A", id:"s1", status:"active"};
const granted = {org_id:"A",member_id:"m",scope_type:"site",site_id:"s1",can_read:true};
const sites = [site, {...site,id:"s2"}, {...site,id:"s3",status:"disabled"}, {...site,id:"s4",org_id:"B"}];
const visible = (permissions:unknown) => authorizedActiveSites("m","A",permissions,sites);
Deno.test("Explicit site reads exclude inactivated and other-organization locations", () => {
  same(visible([granted,granted,{...granted,site_id:"s3"},{...granted,site_id:"s4"}]), ["s1"]);
  same(authorizedActiveSites("m","A",[granted],null), []);
});
Deno.test("No workstation to site elevation or reuse of another member's grant", () => {
  for (const row of [{scope_type:"workstation"}, {org_id:"B"}, {member_id:"other"}, {can_read:false}])
    same(visible([{...granted,...row}]), []);
});
Deno.test("Only a readable org grant expands the list within the active organization", () => {
  const org = {...granted,scope_type:"organization",site_id:null};
  same(visible([org]), ["s1","s2"]);
  for(const other of [{org_id:"B"}, {member_id:"other"}, {can_read:false}]) same(visible([granted,{...org,...other}]), ["s1"]);
});

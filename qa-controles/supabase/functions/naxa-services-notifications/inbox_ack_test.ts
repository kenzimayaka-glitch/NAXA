import { acknowledgeInbox } from "./inbox_ack.ts";

const actor = {
  orgId: "11111111-1111-4111-8111-111111111111",
  memberId: "22222222-2222-4222-8222-222222222222",
};
const id = "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa";
const other = "33333333-3333-4333-8333-333333333333";
const read = { id, status: "read" };
const act = { id, status: "actioned" };

function check(condition: boolean, reason: string) {
  if (!condition) throw new Error(reason);
}

async function rejects(run: () => Promise<unknown>, reason: string) {
  try {
    await run();
  } catch (error) {
    if (error instanceof Error && error.message === reason) return;
    throw error;
  }
  throw new Error("Expected rejection: " + reason);
}

// Simulate only the PostgREST request boundary. The production handler builds
// the actual filters, state transitions, timestamps and response.
class Inbox {
  row: Record<string, string> = { id, org_id: actor.orgId, member_id: actor.memberId, status: "sent" };
  requests = 0;
  patches = 0;
  writes = 0;
  beforeWrite?: () => Promise<void>;

  rest = async (path: string, init?: RequestInit): Promise<unknown> => {
    this.requests++;
    const [table, search] = path.split("?");
    check(table === "ns_notification_inbox", "WRONG_TABLE");
    const query = new URLSearchParams(search);
    const filters = ["id", "org_id", "member_id"];
    for (const key of filters) {
      check(query.getAll(key).length === 1 && !!query.get(key)?.startsWith("eq."), "MISSING_SCOPE_" + key);
    }
    if (init?.method === "PATCH") {
      this.patches++;
      const competingWriter = this.beforeWrite;
      this.beforeWrite = undefined;
      if (competingWriter) await competingWriter();
      check(new Headers(init.headers).get("Prefer") === "return=representation", "MISSING_CONFIRMATION");
      check(["eq.sent", "eq.read"].includes(query.get("status") ?? ""), "UNGUARDED_UPDATE");
      filters.push("status");
    } else {
      check(!init?.method || init.method === "GET", "UNEXPECTED_METHOD");
    }
    if (filters.some((key) => query.get(key) !== "eq." + this.row[key])) return [];
    if (init?.method === "PATCH") {
      const patch = JSON.parse(String(init.body));
      check(Object.keys(patch).every((key) => ["status", "read_at", "actioned_at"].includes(key)), "UNSAFE_FIELDS");
      Object.assign(this.row, patch);
      this.writes++;
    }
    const fields = (query.get("select") ?? "").split(",");
    return [Object.fromEntries(fields.map((key) => [key, this.row[key]]))];
  };
}

Deno.test("first read and first action survive duplicate, late and out-of-order receipts", async () => {
  const db = new Inbox();
  const first = await acknowledgeInbox(db.rest, actor, read);
  check(first?.status === "read" && !!db.row.read_at && !db.row.actioned_at, "READ_NOT_RECORDED");
  db.row.read_at = "2025-01-01T00:00:00.000Z";
  await acknowledgeInbox(db.rest, actor, read);
  const result = await acknowledgeInbox(db.rest, actor, act);
  check(result?.status === "actioned" && !!db.row.actioned_at, "ACTION_NOT_RECORDED");
  check(db.row.read_at === "2025-01-01T00:00:00.000Z", "READ_TIME_REPLACED");
  const snapshot = JSON.stringify(db.row);
  for (const ack of [act, read, act, read]) {
    const replay = await acknowledgeInbox(db.rest, actor, ack);
    check(replay?.status === "actioned", "REPLAY_REGRESSED");
  }
  check(JSON.stringify(db.row) === snapshot && db.patches === 2, "REPLAY_WROTE_AGAIN");
});

Deno.test("a stale read cannot downgrade an action committed by another device", async () => {
  const db = new Inbox();
  db.beforeWrite = async () => {
    await acknowledgeInbox(db.rest, actor, act);
    check(!!db.row.read_at && db.row.read_at === db.row.actioned_at, "DIRECT_ACTION_MISSING_READ");
  };
  const late = await acknowledgeInbox(db.rest, actor, read);
  check(db.patches === 2 && db.writes === 1, "LOST_CONDITIONAL_WRITE");
  check(late?.status === "actioned" && db.row.status === "actioned", "STALE_READ_DOWNGRADED");
});

Deno.test("an action racing a read retries only the remaining transition", async () => {
  const db = new Inbox();
  db.beforeWrite = async () => {
    await acknowledgeInbox(db.rest, actor, read);
    db.row.read_at = "2025-02-03T04:05:06.000Z";
  };
  const result = await acknowledgeInbox(db.rest, actor, act);
  check(db.patches === 3 && db.writes === 2, "ACTION_RETRY_COUNT");
  check(result?.status === "actioned" && db.row.read_at === "2025-02-03T04:05:06.000Z", "FIRST_READ_LOST");
  check(!!db.row.actioned_at, "ACTION_TIME_MISSING");
});

Deno.test("simultaneous identical receipts produce one write", async () => {
  for (const ack of [read, act]) {
    const db = new Inbox();
    const results = await Promise.all([ack, ack].map((body) => acknowledgeInbox(db.rest, actor, body)));
    check(results.every((r) => r?.status === ack.status), "REPLIES_DISAGREE");
    check(db.writes === 1 && db.patches === 2, "DUPLICATE_EFFECT");
  }
});

Deno.test("only the authenticated organisation, member and inbox id can acknowledge a row", async () => {
  const db = new Inbox();
  for (const scope of [{ ...actor, orgId: other }, { ...actor, memberId: other }]) {
    const body = { ...act, org_id: actor.orgId, member_id: actor.memberId };
    check(await acknowledgeInbox(db.rest, scope, body) === null, "FOREIGN_RECEIPT");
  }
  check(await acknowledgeInbox(db.rest, actor, { ...read, id: other }) === null, "WRONG_INBOX_ID");
  check(!db.patches, "FOREIGN_PATCH");
  db.beforeWrite = async () => { db.row.member_id = other; };
  check(await acknowledgeInbox(db.rest, actor, act) === null && !db.writes, "LOST_SCOPE_ACKNOWLEDGED");
});

Deno.test("malformed receipt ids and unsupported states never reach the database", async () => {
  const db = new Inbox();
  for (const body of [{ ...read, id: "-".repeat(36) }, { ...act, id: 42 }, { id, status: "sent" }, { id }]) {
    await rejects(() => acknowledgeInbox(db.rest, actor, body), "INVALID_INBOX_ACKNOWLEDGEMENT");
  }
  check(db.requests === 0, "INVALID_ACK_REACHED_DATABASE");
});

Deno.test("unconfirmed or malformed database writes never produce a success receipt", async () => {
  const db = new Inbox();
  for (const response of [null, [{}], [{ ...db.row, member_id: other }], [{ ...db.row, status: "unknown" }]]) {
    await rejects(() => acknowledgeInbox(async (path, init) => init ? response : await db.rest(path), actor, act),
      "INBOX_RESULT_INVALID");
  }
  await rejects(() => acknowledgeInbox(async (path) => await db.rest(path.split("&status=")[0]), actor, act),
    "INBOX_WRITE_UNCONFIRMED");
  const stuck = new Inbox();
  await rejects(() => acknowledgeInbox(async (path, init) => init ? [] : await stuck.rest(path), actor, act),
    "INBOX_WRITE_UNCONFIRMED");
  check(stuck.requests === 3 && !stuck.writes, "RETRIES_UNBOUNDED");
});

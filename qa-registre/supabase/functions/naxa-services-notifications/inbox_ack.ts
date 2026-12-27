import { inboxTransition, type InboxState } from "./notification_contract.ts";

type Rest = (path: string, init?: RequestInit) => Promise<unknown>;
type Recipient = { orgId: string; memberId: string };
type Receipt = { id: string; status: InboxState };

const uuid = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

// Null means the scoped record is absent. An unreadable database result must
// never be interpreted as a successful acknowledgement or an empty mailbox.
export async function acknowledgeInbox(
  rest: Rest,
  actor: Recipient,
  body: Record<string, unknown>,
): Promise<Receipt | null> {
  const id = typeof body.id === "string" ? body.id.toLowerCase() : "";
  const next = body.status;
  if (!uuid.test(id) || (next !== "read" && next !== "actioned")) {
    throw new Error("INVALID_INBOX_ACKNOWLEDGEMENT");
  }
  const query = new URLSearchParams({
    select: "id,org_id,member_id,status",
    id: "eq." + id,
    org_id: "eq." + actor.orgId,
    member_id: "eq." + actor.memberId,
  });
  const path = "ns_notification_inbox?" + query.toString();

  function receipt(rows: unknown): Receipt | null {
    if (Array.isArray(rows) && rows.length === 0) return null;
    const row = Array.isArray(rows) && rows.length === 1 ? rows[0] : null;
    if (!row || row.id !== id || row.org_id !== actor.orgId || row.member_id !== actor.memberId ||
        !["sent", "read", "actioned"].includes(row.status)) {
      throw new Error("INBOX_RESULT_INVALID");
    }
    return { id, status: row.status };
  }

  // Only sent -> read -> actioned is possible. If a second device wins the
  // conditional update, read its committed state before deciding to advance.
  let current = receipt(await rest(path));
  for (let attempt = 0; attempt < 2; attempt++) {
    if (!current) return null;
    const status = inboxTransition(current.status, next);
    if (status === current.status) return current;

    const now = new Date().toISOString();
    const patch = {
      status,
      ...(current.status === "sent" ? { read_at: now } : {}),
      ...(status === "actioned" ? { actioned_at: now } : {}),
    };
    const saved = receipt(await rest(path + "&status=eq." + current.status, {
      method: "PATCH",
      headers: { Prefer: "return=representation" },
      body: JSON.stringify(patch),
    }));
    if (saved) {
      if (saved.status !== status) throw new Error("INBOX_WRITE_UNCONFIRMED");
      return saved;
    }
    current = receipt(await rest(path));
  }
  if (!current || current.status === inboxTransition(current.status, next)) return current;
  throw new Error("INBOX_WRITE_UNCONFIRMED");
}

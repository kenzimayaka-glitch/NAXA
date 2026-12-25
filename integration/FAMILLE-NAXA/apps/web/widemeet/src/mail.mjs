export const marker = '[WideMeet Mail/1]';
const filePattern = /^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/;
export function pack({ subject, body, file = '' }) {
  if (!subject || subject.length > 120 || subject.trim() !== subject ||
      /[\u0000-\u001f\u007f-\u009f\u2028\u2029\u202a-\u202e\u2066-\u2069]/u.test(subject) ||
      !body || body.trim() !== body || body.includes('\0') || (file && !filePattern.test(file))) {
    throw new Error('INVALID_LETTER');
  }
  const raw = [marker,subject,file,body].join('\n');
  if (raw.length > 2000) throw new Error('LIMIT');
  return raw;
}
export function unpack(raw) {
  if (typeof raw !== 'string' || raw.length > 2000 || !raw.startsWith(marker + '\n')) return null;
  const [,subject,file,...lines] = raw.split('\n');
  const letter = {subject,file,body:lines.join('\n')};
  try { return pack(letter) === raw ? letter : null; } catch { return null; }
}
export function readPage(rows,actor,peer) {
  if (!actor || !peer || actor === peer || !Array.isArray(rows)) throw new Error('SCOPE');
  const ids = new Set();
  return rows.flatMap(row => {
    const outgoing = row.sender_id === actor && row.recipient_id === peer;
    if (!(outgoing || (row.sender_id === peer && row.recipient_id === actor)) ||
        !row.id || ids.has(row.id)) throw new Error('SCOPE');
    ids.add(row.id);
    const letter = unpack(row.body);
    return letter ? [{...row,letter,outgoing}] : [];
  }).reverse();
}
export async function verifyLetter(read, command) {
  const row = (await read()).find(x => x.id === command.message_id);
  if (!row?.outgoing || row.body !== command.body || (row.reply_to ?? null) !== (command.reply_to ?? null))
    throw new Error('NO_RECEIPT');
  return row;
}

type MessageCheck = { ok: true } | { ok: false; reason: string };

export function checkMessage(text: string): MessageCheck {
  const subject = text.split(/\r?\n/, 1)[0] ?? '';
  const prefix = /^P\d{3}\.\d{2}:(?: |$)/.exec(subject)?.[0];
  if (!prefix) return { ok: false, reason: 'Expected a pocket ID in P000.00: format' };
  if (!subject.slice(prefix.length).trim()) return { ok: false, reason: 'Title is empty' };
  if ([...subject].length > 72) return { ok: false, reason: 'First line exceeds 72 characters' };
  return { ok: true };
}

type MessageCheck = { ok: true } | { ok: false; reason: string };

export function checkMessage(text: string): MessageCheck {
  const subject = text.split(/\r?\n/, 1)[0] ?? '';
  if (/^P\d{3}\.\d{2}: \S/.test(subject)) return { ok: true };
  return { ok: false, reason: 'Use P000.00: Title' };
}

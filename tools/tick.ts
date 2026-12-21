type TickResult = { ok: true; text: string } | { ok: false; reason: string };

export function tick(text: string, id: string): TickResult {
  const rows = [...text.matchAll(/^- \[([ xX])\] (P\d{3}\.\d{2})(?= |$)/gm)];
  const target = rows.find((row) => row[2] === id);
  if (!target) return { ok: false, reason: `Unknown pocket ${id}` };
  if (target[1] !== ' ') return { ok: false, reason: `Pocket ${id} is already ticked` };

  const box = target.index + '- ['.length;
  return { ok: true, text: `${text.slice(0, box)}x${text.slice(box + 1)}` };
}

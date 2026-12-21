export function report(tasksText: string, blockedText: string) {
  const done: string[] = [];
  const open: string[] = [];
  const blocked: string[] = [];
  const blockedIds = new Set(blockedText.match(/\bP\d{3}\.\d{2}\b/g) ?? []);

  for (const [, mark, id] of tasksText.matchAll(/^- \[([ xX])\] (P\d{3}\.\d{2})(?=\s|$)/gm)) {
    if (!id) continue;
    if (mark !== ' ') done.push(id);
    else if (blockedIds.has(id)) blocked.push(id);
    else open.push(id);
  }
  return { done, open, blocked };
}

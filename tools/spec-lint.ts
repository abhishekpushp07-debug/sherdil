type Card = { title: string; fields: Map<string, string> };

const requiredFields = ['Goal', 'Read', 'Change', 'Do', 'Check', 'Expect', 'If stuck'];

function checkLabels(problems: string[], id: string, subject: string, title: string): void {
  if (!/\[(SOL|ASTRA|YOU)\]/.test(title)) problems.push(`${id} ${subject} has an invalid or missing tag`);
  if (!/\[T[0-5]\]/.test(title)) problems.push(`${id} ${subject} has an invalid or missing tier`);
}

export function lint(phase: string, text: string): string[] {
  const problems: string[] = [];
  const checklist = new Map<string, string>();
  const cards = new Map<string, Card>();
  let current: Card | undefined;

  for (const line of text.split(/\r?\n/)) {
    const row = /^- \[[ xX]\][ \t]+(P\d{3}\.\d{2})(?=[ \t]|$)(.*)/.exec(line);
    if (row?.[1]) checklist.set(row[1], row[2] ?? '');

    if (/^#{1,6}(?:[ \t]|$)/.test(line)) {
      const heading = /^###[ \t]+(P\d{3}\.\d{2})(?=[ \t]|$)(.*)/.exec(line);
      current = undefined;
      if (heading?.[1]) {
        current = { title: heading[2] ?? '', fields: new Map() };
        cards.set(heading[1], current);
      }
    }
    const field = /^(Goal|Read|Change|Do|Check|Expect|If stuck):(.*)/.exec(line);
    if (current && field?.[1]) current.fields.set(field[1], field[2]?.trim() ?? '');
  }

  const required = Array.from({ length: 25 }, (_, i) => `${phase}.${String(i + 1).padStart(2, '0')}`);
  for (const id of new Set([...required, ...checklist.keys(), ...cards.keys()])) {
    const row = checklist.get(id);
    const card = cards.get(id);
    if (row === undefined && !card) problems.push(`${id} missing checklist line and block`);
    else if (row === undefined) problems.push(`${id} block has no checklist line`);
    else if (!card) problems.push(`${id} checklist line has no block`);

    if (row !== undefined) checkLabels(problems, id, 'checklist line', row);
    if (!card) continue;
    checkLabels(problems, id, 'block', card.title);
    for (const name of requiredFields) {
      if (!card.fields.has(name) || (name !== 'Read' && !card.fields.get(name))) {
        problems.push(`${id} missing ${name} field`);
      }
    }
  }
  return problems;
}

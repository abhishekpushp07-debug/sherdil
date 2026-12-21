import { readFileSync, statSync } from 'node:fs';
import { join } from 'node:path';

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
    if (row?.[1]) {
      if (checklist.has(row[1])) problems.push(`${row[1]} repeated checklist line`);
      else checklist.set(row[1], row[2] ?? '');
    }

    if (/^#{1,6}(?:[ \t]|$)/.test(line)) {
      const heading = /^###[ \t]+(P\d{3}\.\d{2})(?=[ \t]|$)(.*)/.exec(line);
      current = undefined;
      if (heading?.[1]) {
        current = { title: heading[2] ?? '', fields: new Map() };
        if (cards.has(heading[1])) problems.push(`${heading[1]} repeated block`);
        else cards.set(heading[1], current);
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
    for (const name of ['Read', 'Change']) {
      const files = card.fields.get(name)?.split(',').filter((file) => file.trim());
      if (files && files.length > 3) problems.push(`${id} ${name} lists more than three files`);
    }
  }
  return problems;
}

function main(): void {
  const problems: string[] = [];
  for (let n = 1; n <= 100; n++) {
    const phase = `P${String(n).padStart(3, '0')}`;
    const specPath = join('specs', phase, 'spec.md');
    const tasksPath = join('specs', phase, 'tasks.md');
    if (!statSync(specPath, { throwIfNoEntry: false })?.isFile()) problems.push(`${phase} missing ${specPath}`);
    if (!statSync(tasksPath, { throwIfNoEntry: false })?.isFile()) {
      problems.push(`${phase} missing ${tasksPath}`);
      continue;
    }
    for (const problem of lint(phase, readFileSync(tasksPath, 'utf8'))) {
      problems.push(`${problem} (${tasksPath})`);
    }
  }

  if (problems.length === 0) {
    console.log('100 phases OK');
    return;
  }
  for (const problem of problems) console.error(problem);
  process.exitCode = 1;
}

if (import.meta.main) main();

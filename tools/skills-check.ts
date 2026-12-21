import { globSync, readFileSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const expected = ['cheap-tests', 'izzat-check', 'lean-context', 'pocket-runner'];
const directory = fileURLToPath(new URL('../.agents/skills/', import.meta.url));
const discovered = globSync('*/SKILL.md', { cwd: directory }).map(dirname);
const names = [...new Set([...expected, ...discovered])].sort();
const problems: string[] = [];

function field(frontMatter: string[], key: string): string {
  const prefix = key + ':';
  const text = frontMatter.find((line) => line.startsWith(prefix))?.slice(prefix.length).trim() ?? '';
  return text.replace(/^(['"])(.*)\1$/, '$2').trim();
}

for (const name of names) {
  const file = join(name, 'SKILL.md');
  let lines: string[];
  try {
    lines = readFileSync(join(directory, file), 'utf8').split(/\r?\n/);
  } catch {
    problems.push(file + ' is missing or unreadable');
    continue;
  }
  const end = lines.indexOf('---', 1);
  if (lines[0] !== '---' || end === -1) {
    problems.push(file + ' has no front matter');
    continue;
  }

  const frontMatter = lines.slice(1, end);
  if (field(frontMatter, 'name') !== name) problems.push(file + ' must name the skill ' + name);
  if (!field(frontMatter, 'description')) problems.push(file + ' must have a non-empty description');
}

if (problems.length > 0) {
  console.error(problems.join('\n'));
  process.exitCode = 1;
} else {
  console.log(names.length + ' skills OK');
}

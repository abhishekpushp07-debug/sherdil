export type Violation = { path: string; line: number; rule: string };
type Token = { value: string; line: number };

function tokens(text: string): Token[] {
  const result: Token[] = [];
  text.split(/\r\n?|\n|\u2028|\u2029/).forEach((line, i) => {
    for (const value of line.match(/[$_\p{ID_Start}][$\p{ID_Continue}]*|\S/gu) ?? []) {
      result.push({ value, line: i + 1 });
    }
  });
  return result;
}

export function checkSource(path: string, text: string): Violation[] {
  const issues: Violation[] = [];
  const code = tokens(text);
  let angles = 0;
  for (const [i, { value, line }] of code.entries()) {
    const previous = code[i - 1]?.value;
    if (value === '<') angles++;
    if (value === '>') angles = Math.max(0, angles - 1);
    if (value === ';') angles = 0;
    if (value === 'any' && (previous === ':' || previous === 'as' || angles > 0)
      && issues.at(-1)?.line !== line) issues.push({ path, line, rule: 'any' });
  }
  return issues;
}

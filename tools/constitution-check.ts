export type Violation = { path: string; line: number; rule: string };
type Token = { value: string; line: number };

// Keep each quoted literal as one opaque token so that import checks can read its path.
// Template bodies are opaque too, but nested placeholders switch back to code.
function tokens(text: string): Token[] {
  const source = text.replace(/\r\n?|[\u2028\u2029]/g, '\n');
  const code = /\/\/.*|\/\*[\s\S]*?(?:\*\/|$)|"(?:\\[\s\S]|[^"\\\n])*"?|'(?:\\[\s\S]|[^'\\\n])*'?|[$_\p{ID_Start}][$\p{ID_Continue}]*|\s+|./uy;
  const raw = /(?:\\[\s\S]|[^`\\$]|\$(?!\{))+|\$\{|./uy;
  const result: Token[] = [];
  const placeholders: number[] = [];
  let line = 1, depth = 0, template = false;
  for (let i = 0; i < source.length;) {
    const pattern = template ? raw : code;
    pattern.lastIndex = i;
    const value = pattern.exec(source)![0];
    const start = line;
    i += value.length;
    for (const char of value) if (char === '\n') line++;

    if (template) {
      if (value === '${') {
        placeholders.push(depth++);
        template = false;
      } else if (value === '`') template = false;
      else continue;
    } else if (value === '`') template = true;
    else if (value === '{') depth++;
    else if (value === '}') {
      depth--;
      if (depth === placeholders.at(-1)) {
        placeholders.pop();
        template = true;
      }
    } else if (/^(?:\s|\/\/|\/\*)/.test(value)) continue;
    result.push({ value, line: start });
  }
  return result;
}

function declaration(code: Token[], index: number): boolean {
  const next = code[index + 1]?.value ?? '';
  if (!/^[$_\p{ID_Start}]/u.test(next) && !(next === '{' && code[index - 1]?.value === 'default')) return false;
  let start = index;
  while (start > 0 && /^(export|default|declare|abstract|const)$/.test(code[start - 1]!.value)) start--;
  const before = code[start - 1];
  return !before || before.line < code[start]!.line || /^[{};]$/.test(before.value);
}

export function checkSource(path: string, text: string): Violation[] {
  const issues: Violation[] = [];
  const last = new Map<string, number>();
  function report(line: number, rule: string) {
    if (last.get(rule) === line) return;
    last.set(rule, line);
    issues.push({ path, line, rule });
  }
  const core = path.startsWith('src/core/');
  const code = tokens(text);
  let angles = 0;
  for (const [i, { value, line }] of code.entries()) {
    const previous = code[i - 1]?.value;
    if (value === '<') angles++;
    if (value === '>') angles = Math.max(0, angles - 1);
    if (value === ';') angles = 0;
    if (value === 'any' && (previous === ':' || previous === 'as' || angles > 0)) report(line, 'any');
    if ((value === 'class' || value === 'enum') && declaration(code, i)) report(line, value);
    if (!core) continue;
    if (value === 'Date') report(line, 'Date');
    if (value === 'Math') {
      const member = i + (code[i + 1]?.value === '?' ? 2 : 1);
      if (code[member]?.value === '.' && code[member + 1]?.value === 'random') report(line, 'Math.random');
    }
  }
  return issues;
}

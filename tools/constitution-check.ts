import { readdirSync, readFileSync } from 'node:fs';
import { join, relative, sep } from 'node:path';
import { pathToFileURL } from 'node:url';
import { posix } from 'node:path';

export type Violation = { path: string; line: number; rule: string };
type Token = { value: string; line: number };

// Keep each quoted literal as one opaque token so that import checks can read its path.
// Template bodies are opaque too, but nested placeholders switch back to code.
function tokens(text: string, keepTemplateText: boolean): Token[] {
  const source = text.replace(/\r\n?|[\u2028\u2029]/g, '\n');
  const code = /\/\/.*|\/\*[\s\S]*?(?:\*\/|$)|"(?:\\[\s\S]|[^"\\\n])*"?|'(?:\\[\s\S]|[^'\\\n])*'?|`(?:\\[\s\S]|[^`\\$]|\$(?!\{))*`|[$_\p{ID_Start}][$\p{ID_Continue}]*|\s+|./uy;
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
      else {
        // Preserve each interpolated template's visible text as an opaque literal.
        if (keepTemplateText) result.push({ value: '`' + value + '`', line: start });
        continue;
      }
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

function quoted(value: string | undefined): string | undefined {
  if (value && value.length > 1 && /^['"`]/.test(value) && value.at(-1) === value[0]) {
    return value.slice(1, -1);
  }
  return undefined;
}

// Read the original literal token for side effects, dynamic imports, type imports and re-exports.
function specifier(code: Token[], i: number): string | undefined {
  if (code[i - 1]?.value === '.') return;
  const at = (j: number) => code[j]?.value;
  const next = at(i + 1);
  if (at(i) === 'import') {
    if (next === '(') {
      // A computed specifier cannot prove that the imported module stays in core.
      return at(i + 3) === ')' || at(i + 3) === ',' ? quoted(at(i + 2)) ?? '' : '';
    }
    const literal = quoted(next);
    if (literal !== undefined) return literal;
    if (at(i + 2) === '=' && at(i + 3) === 'require' && at(i + 4) === '(') return quoted(at(i + 5));
  }
  let j = i + 1;
  if (at(j) === 'type' && at(j + 1) !== 'from') j++;
  if (at(i) === 'import' && /^[$_\p{ID_Start}]/u.test(at(j) ?? '')) {
    j++;
    if (at(j) === ',') j++;
  }
  if (at(j) === '{') {
    while (j < code.length && at(j) !== '}') j++;
    j++;
  } else if (at(j) === '*') j += at(j + 1) === 'as' ? 3 : 1;
  return at(j) === 'from' ? quoted(at(j + 1)) : undefined;
}

function insideCore(file: string, spec: string): boolean {
  if (!/^\.\.?\//.test(spec) || spec.includes('\\')) return false;
  const target = posix.join(posix.dirname(file), spec.replace(/%2e/gi, '.'));
  if (file.startsWith('src/core2/')) {
    return target.startsWith('src/core2/') || target === 'src/core/rng.ts' || target === 'src/core/geom.ts';
  }
  return target.startsWith('src/core/');
}

function memberName(code: Token[], i: number): string | undefined {
  const dot = i + (code[i + 1]?.value === '?' ? 2 : 1);
  const key = code[dot]?.value === '.' ? dot + 1 : dot;
  if (code[key]?.value === '[' && code[key + 2]?.value === ']') return quoted(code[key + 1]?.value);
  return key !== dot ? code[key]?.value : undefined;
}

const phoneGlobals = new Set(['window', 'document', 'localStorage', 'navigator']);
const technicalNames = new Set(['WebGL', 'WebAudio']);
const dottedKey = /^[A-Za-z][\w-]*(?:\.[\w-]+)+$/;
const valueName = /^value:[A-Za-z][\w-]*(?:\.[\w-]+)*$/;

function technicalLabel(literal: string): boolean {
  const name = literal.trim();
  return technicalNames.has(name) || dottedKey.test(name) || valueName.test(name);
}

// Only the second argument to text and the first to fillText are displayed.
// Separate nested calls to avoid reporting translation keys or style arguments.
function appWords(code: Token[], report: (line: number, rule: string) => void): void {
  const groups: { call: string | undefined; arg: number }[] = [];
  for (const [i, { value, line }] of code.entries()) {
    const previous = code[i - 1]?.value;
    const group = groups.at(-1);
    if (value === '(' || value === '[' || value === '{' || value === '${') {
      const name = previous === '.' && code[i - 2]?.value === '?' ? code[i - 3]?.value : previous;
      if (value === '(' && group && name && /^[(:,?]$/.test(name)) groups.push({ ...group });
      else groups.push({ call: value === '(' ? name : undefined, arg: 0 });
    } else if (value === ')' || value === ']' || value === '}') groups.pop();
    else if (value === ',' && group) group.arg++;

    const literal = quoted(value);
    if (!literal || previous === 'from' || previous === 'import') continue;
    if (group?.call === 'import' || group?.call === 'require') continue;
    const label = (group?.call === 'text' && group.arg === 1) || (group?.call === 'fillText' && group.arg === 0);
    const comparison = previous === '=' || code[i + 1]?.value === '=' || code[i + 1]?.value === '!';
    const checkLabel = label && !comparison && !technicalLabel(literal);
    for (const [offset, part] of literal.split('\n').entries()) {
      if (/\p{Script=Devanagari}/u.test(part) || (checkLabel && /\p{L}{4}/u.test(part))) {
        report(line + offset, 'app-words');
      }
    }
  }
}

// Check comments, display strings and data verbatim, before tokenisation.
// The currency sign can abut a digit. The named terms must stand alone.
const paymentWord = /₹|(?<!\p{ID_Continue})(?:billing|payment|purchase|upi|paywall|rupee)(?!\p{ID_Continue})/iu;

function paymentIssues(path: string, text: string): Violation[] {
  const issues: Violation[] = [];
  if (paymentWord.test(text)) {
    for (const [i, line] of text.split(/\r\n?|[\n\u2028\u2029]/).entries()) {
      if (paymentWord.test(line)) issues.push({ path, line: i + 1, rule: 'payment-words' });
    }
  }
  return issues;
}

export function checkSource(path: string, text: string): Violation[] {
  const issues = paymentIssues(path, text);
  const last = new Map<string, number>();
  function report(line: number, rule: string) {
    if (last.get(rule) === line) return;
    last.set(rule, line);
    issues.push({ path, line, rule });
  }
  const file = posix.normalize(path.replaceAll('\\', '/'));
  const core = file.startsWith('src/core/') || file.startsWith('src/core2/');
  const app = file.startsWith('src/app/') || file.startsWith('src/app2/');
  const forbidEntropy = file.startsWith('src/') && file !== 'src/platform/entropy.ts';
  const forbidClock = app || file.startsWith('src/web/');
  // The prototype still uses document until phases 11–30 replace its entry point.
  const forbidPhone = file.startsWith('src/') && !file.startsWith('src/platform/')
    && !file.startsWith('src/render/') && file !== 'src/web/main.ts';
  const code = tokens(text, app);
  if (app) appWords(code, report);
  let angles = 0;
  for (const [i, { value, line }] of code.entries()) {
    const previous = code[i - 1]?.value;
    if (value === '<') angles++;
    if (value === '>') angles = Math.max(0, angles - 1);
    if (value === ';') angles = 0;
    if (value === 'any' && (previous === ':' || previous === 'as' || angles > 0)) report(line, 'any');
    if ((value === 'class' || value === 'enum') && declaration(code, i)) report(line, value);
    if (forbidEntropy && value === 'crypto' && memberName(code, i) === 'getRandomValues') report(line, 'crypto.getRandomValues');
    if (forbidClock && value === 'Date' && memberName(code, i) === 'now') report(line, 'Date.now');
    if (forbidPhone && phoneGlobals.has(value)) report(line, value);
    if (!core) continue;
    if ((value === 'fxStep' || value === 'fxNew' || value === 'fxWatch') &&
        (code[i + 1]?.value === '(' || (code[i + 1]?.value === '?' && code[i + 2]?.value === '.' &&
          code[i + 3]?.value === '('))) report(line, 'core-effects');
    if (value === 'import' || value === 'export') {
      const spec = specifier(code, i);
      if (spec !== undefined && !insideCore(file, spec)) {
        const path = posix.join(posix.dirname(file), spec.replace(/%2e/gi, '.'));
        report(line, path.startsWith('src/render/') ? 'core-render' : 'core-import');
      }
    }
    // Use simulation ticks in place of new Date(), Date.now() or performance.now().
    if (value === 'Date' || value === 'performance') report(line, value);
    if (value === 'Math') {
      const member = memberName(code, i);
      if (member === 'random' || member === 'hypot') report(line, `Math.${member}`);
    }
  }
  return issues;
}

function main(folders: string[]): void {
  const issues: Violation[] = [];
  for (const folder of folders) {
    for (const entry of readdirSync(folder, { recursive: true, withFileTypes: true })) {
      if (!entry.isFile()) continue;
      const file = join(entry.parentPath, entry.name);
      const path = relative(process.cwd(), file).split(sep).join('/');
      const scan = entry.name.endsWith('.ts') ? checkSource : paymentIssues;
      issues.push(...scan(path, readFileSync(file, 'utf8')));
    }
  }
  if (!issues.length) {
    console.log('constitution OK');
    return;
  }
  for (const problem of issues.sort((a, b) => a.path.localeCompare(b.path) || a.line - b.line)) {
    console.error(`${problem.path}:${problem.line}: ${problem.rule}`);
  }
  process.exitCode = 1;
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) main(process.argv[2] ? process.argv.slice(2) : ['src', 'design']);

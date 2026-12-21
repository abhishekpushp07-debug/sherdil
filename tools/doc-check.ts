import { readFileSync } from 'node:fs';
import { pathToFileURL } from 'node:url';

export function missingDocs(text: string): string[] {
  const lines = text.split(/\r?\n/);
  const missing: string[] = [];
  for (const [index, line] of lines.entries()) {
    const name = /^\s*export\s+type\s+([A-Za-z_$][\w$]*)\s*[=<]/.exec(line)?.[1];
    const previous = lines[index - 1] ?? '';
    if (name && !/^\s*\/\*\*.*\*\/\s*$/.test(previous)) missing.push(name);
  }
  return missing;
}

function main(): void {
  const types = readFileSync(new URL('../src/core/types.ts', import.meta.url), 'utf8');
  const missing = missingDocs(types);
  if (missing.length === 0) {
    console.log('docs OK');
    return;
  }
  console.log(`${missing.length} undocumented ${missing.length === 1 ? 'type' : 'types'}`);
  console.log(missing.join('\n'));
  process.exitCode = 1;
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) main();

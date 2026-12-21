import { globSync, readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

export function findFaults(text: string): string[] {
  const faults: string[] = [];
  const lines = text.split('\n');
  lines.forEach((line, i) => {
    if (line.includes('\t')) faults.push(`${i + 1}: tab character`);
    if (line.endsWith('\r')) faults.push(`${i + 1}: CRLF line ending`);
  });
  if (text && !text.endsWith('\n')) faults.push(`${lines.length}: missing final newline`);
  return faults;
}

function main(): void {
  let count = 0;
  for (const file of globSync('{src,test,tools}/**/*.{ts,json}').sort()) {
    for (const fault of findFaults(readFileSync(file, 'utf8'))) {
      console.error(`${file}:${fault}`);
      count++;
    }
  }
  if (count === 0) console.log('Style OK');
  else process.exitCode = 1;
}

if (process.argv[1] === fileURLToPath(import.meta.url)) main();

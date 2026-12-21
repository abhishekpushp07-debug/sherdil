import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

type MessageCheck = { ok: true } | { ok: false; reason: string };

export function checkMessage(text: string): MessageCheck {
  const subject = text.split(/\r?\n/, 1)[0] ?? '';
  const prefix = /^P\d{3}\.\d{2}:(?: |$)/.exec(subject)?.[0];
  if (!prefix) return { ok: false, reason: 'Expected a pocket ID in P000.00: format' };
  if (!subject.slice(prefix.length).trim()) return { ok: false, reason: 'Title is empty' };
  if ([...subject].length > 72) return { ok: false, reason: 'First line exceeds 72 characters' };
  return { ok: true };
}

function main(): void {
  let message = process.argv[2];
  if (message === undefined) {
    try {
      message = execFileSync('git', ['log', '-1', '--format=%s'], { encoding: 'utf8', stdio: ['ignore', 'pipe', 'ignore'] });
    } catch {
      console.error('Could not read the latest Git commit subject');
      process.exitCode = 1;
      return;
    }
  }

  const result = checkMessage(message);
  if (result.ok) console.log('OK');
  else {
    console.error(result.reason);
    process.exitCode = 1;
  }
}

if (process.argv[1] === fileURLToPath(import.meta.url)) main();

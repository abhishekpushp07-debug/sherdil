import { spawnSync } from 'node:child_process';

const [, , pattern] = process.argv;
if (!pattern || process.argv.length !== 3) {
  console.error('Usage: npm run test:one -- "<name pattern>"');
  process.exit(2);
}

const { error, status } = spawnSync(process.execPath, [
  '--test', '--test-name-pattern', pattern, 'test/core.test.ts', 'test/app/**/*.test.ts',
], { stdio: 'inherit' });
if (error) throw error;
process.exitCode = status ?? 1;

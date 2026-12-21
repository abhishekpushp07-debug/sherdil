import { run } from 'node:test';
import { spec } from 'node:test/reporters';

const [, , pattern] = process.argv;
if (!pattern || process.argv.length !== 3) {
  console.error('Usage: npm run test:one -- "<name pattern>"');
  process.exit(2);
}

// In a shared process Node can count matching tests without counting empty test files.
run({
  testNamePatterns: pattern,
  globPatterns: ['test/core.test.ts', 'test/app/**/*.test.ts'],
  isolation: 'none',
}).on('test:summary', ({ success, counts }) => {
  if (!success || counts.passed === 0) process.exitCode = 1;
  if (success && counts.passed === 0) console.error(`No runnable test matches: ${pattern}`);
}).compose(spec).pipe(process.stdout);

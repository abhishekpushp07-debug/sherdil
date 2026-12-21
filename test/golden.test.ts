// SLOW (about 10 s): replays all 20 missions. Run it only when a file under src/core changed, and at every phase gate.
// The golden file is written by `node tools/export.ts`. If a change to the rules is intended, re-run that and say so in the commit.
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { MISSIONS } from '../src/core/data/missions.ts';
import { fingerprint, runMission } from '../src/core/run.ts';

test('golden: all 20 missions on seed 1999 end with the recorded fingerprint', () => {
  const golden = JSON.parse(readFileSync(new URL('./golden.json', import.meta.url), 'utf8')) as Record<string, string>;
  for (const m of MISSIONS) assert.equal(fingerprint(runMission(m.id, 1999).world), golden[m.id], `mission ${m.id}`);
});

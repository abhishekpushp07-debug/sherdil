import assert from 'node:assert/strict';
import { test } from 'node:test';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { fingerprint } from '../../src/core/run.ts';
import { createWorld } from '../../src/core/sim.ts';

const fresh = () => createWorld(missionById(3), 1999, expectedLoadout(3));

test('fingerprint: counts saathi', () => {
  const a = fresh(), b = fresh();
  assert.equal(fingerprint(a), fingerprint(b));
  b.saathi.push({ kind: 'rifle', pos: { ...b.p.pos }, cd: 0 });
  assert.notEqual(fingerprint(a), fingerprint(b));
});

test('fingerprint: counts enemies', () => {
  const a = fresh(), b = fresh();
  assert.equal(fingerprint(a), fingerprint(b));
  assert.ok(b.enemies.pop());
  assert.notEqual(fingerprint(a), fingerprint(b));
  assert.deepEqual(fingerprint(b).split(':').slice(-2), [String(b.saathi.length), String(b.enemies.length)]);
});

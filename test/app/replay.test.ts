import assert from 'node:assert/strict';
import { test } from 'node:test';
import { newLog } from '../../src/core/replay.ts';
import type { PassiveId, SaathiKind, WeaponId } from '../../src/core/types.ts';

test('replay: a new log is empty', () => {
  const weapons: WeaponId[] = ['insas'];
  const passives: PassiveId[] = [];
  const saathi: SaathiKind[] = [];
  const loadout = { weapons, passives, saathi };
  const log = newLog(2, 1999, loadout);
  assert.deepEqual(log, {
    v: 1, mission: 2, seed: 1999, loadout: { weapons: ['insas'], passives: [], saathi: [] },
    end: 0, entries: [],
  });
  assert.notEqual(log.loadout, loadout);
  assert.notEqual(log.entries, newLog(2, 1999, loadout).entries);
  weapons.push('lmg');
  passives.push('helmet');
  saathi.push('rifle');
  assert.deepEqual(log.loadout, { weapons: ['insas'], passives: [], saathi: [] });
  assert.throws(() => newLog(2, Infinity, loadout), /seed/);
  assert.throws(() => newLog(NaN, 1999, loadout), /mission/);
});

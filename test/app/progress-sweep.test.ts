import assert from 'node:assert/strict';
import { test } from 'node:test';
import { applyResult, totalStars, type Unlock } from '../../src/app/progress.ts';
import { newSave } from '../../src/app/save.ts';
import type { RunResult } from '../../src/core/types.ts';

function win(mission: number, stars = 1): RunResult {
  return { mission, stars, seed: 42, won: true, seconds: 120, kills: 12, damageTaken: 35, hpLeft: 65, level: 2, leaks: 0 };
}

test('progress: campaign at one star follows the owner list', () => {
  const expected: readonly (readonly Unlock[])[] = [
    [{ kind: 'weapon', id: 'lmg' }],
    [{ kind: 'weapon', id: 'grenade' }],
    [{ kind: 'weapon', id: 'mortar' }],
    [{ kind: 'saathi', id: 'rifle' }],
    [{ kind: 'saathi', id: 'marksman' }],
    [{ kind: 'weapon', id: 'bayonet' }, { kind: 'weapon', id: 'sniper' }],
    [{ kind: 'weapon', id: 'bofors' }],
    [{ kind: 'passive', id: 'jacket' }],
    [{ kind: 'saathi', id: 'gunner' }, { kind: 'saathi', id: 'medic' }],
    [{ kind: 'mode', id: 'endless' }, { kind: 'passive', id: 'helmet' }],
  ];

  let save = newSave();
  for (const [index, unlocks] of expected.entries()) {
    const mission = index + 1;
    const result = applyResult(save, win(mission));
    save = result.save;
    assert.deepEqual(result.unlocked, unlocks, `mission ${mission} unlocks`);
    assert.equal(save.stars[mission], 1);
  }
});

test('progress: campaign part two adds only dawai', () => {
  let save = newSave();
  for (let mission = 1; mission <= 10; mission++) save = applyResult(save, win(mission)).save;

  for (let mission = 11; mission <= 20; mission++) {
    const result = applyResult(save, win(mission));
    save = result.save;
    const expected = mission === 14 ? [{ kind: 'passive', id: 'dawai' }] : [];
    assert.deepEqual(result.unlocked, expected, `mission ${mission} unlocks`);
    assert.equal(totalStars(save), mission, `total after mission ${mission}`);
  }
});

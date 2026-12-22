import assert from 'node:assert/strict';
import { test } from 'node:test';

test('range2: measured rate is near the rule', async t => {
  const { measure, guns, distances } = await import('../../tools/range2.ts');
  assert.deepEqual(guns, ['pistol', 'smg', 'shotgun', 'insas', 'ak', 'carbine', 'lmg', 'dmr', 'sniper']);
  assert.deepEqual(distances('insas'), [22.5, 45, 77.5]);
  assert.deepEqual(distances('sniper'), [80, 160, 240]);

  const insas = measure('insas', 45, 1000, 4000);
  assert.equal(insas.shots, 4000);
  assert.ok(insas.totalShots > insas.shots);
  assert.equal(insas.hitRate, insas.hits / insas.shots);
  assert.ok(insas.hitRate >= 0.66 && insas.hitRate <= 0.78);
  assert.equal(insas.capped, 0);

  const shotgun = measure('shotgun', 3, 2000);
  assert.equal(shotgun.trials, 2000);
  assert.equal(shotgun.hits, 2000);
  assert.ok(shotgun.shots > shotgun.hits);
  assert.equal(shotgun.capped, 0);
  assert.ok(shotgun.ttkSeconds >= 0.25 && shotgun.ttkSeconds <= 0.5);
  // Each fresh shotgun trial has eight settle ticks and a 24-tick wait per miss.
  assert.ok(Math.abs(shotgun.ttkSeconds - (8 + 24 * (shotgun.shots - 2000) / 2000) / 30) < 1e-10);

  const far = measure('insas', 110, 100);
  assert.ok(far.hitRate > 0 && far.hitRate < insas.hitRate);
  assert.equal(far.capped, 0);
  assert.deepEqual(measure('insas', 110, 100), far);
  const unreachable = measure('insas', 127, 2);
  assert.equal(unreachable.capped, 2);
  assert.equal(unreachable.shots, 0);
  assert.equal(unreachable.ttkSeconds, 60);
  assert.throws(() => measure('insas', 45, 0), RangeError);
  assert.throws(() => measure('insas', -1, 10), RangeError);
  assert.throws(() => measure('rocket', 45, 1), RangeError);
  t.diagnostic(`INSAS hits ${insas.hits}/${insas.shots}, at 110 m ${far.hits}/${far.shots}. Shotgun trials ${shotgun.trials}, shots ${shotgun.shots}, mean ${shotgun.ttkSeconds} s.`);
});

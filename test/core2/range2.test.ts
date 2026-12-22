import assert from 'node:assert/strict';
import { test } from 'node:test';

test('range2: trials never run dry', async () => {
  const { measure, distances } = await import('../../tools/range2.ts');
  for (const weapon of ['lmg', 'pistol'] as const) {
    const trials = 8;
    const result = measure(weapon, distances(weapon).at(-1)!, trials);
    assert.equal(result.kills, trials, weapon);
    assert.equal(result.capped, 0, weapon);
    assert.ok(result.ttkSeconds > 0 && result.ttkSeconds < 60, weapon);
    assert.ok(result.totalShots >= result.hits && result.hits >= trials, weapon);
    assert.equal(result.loadedRounds, 10_000 * trials, weapon);
    assert.equal(result.roundsSpent, result.totalShots, weapon);
    assert.equal(result.dryEvents, 0, weapon);
    assert.equal(result.reloadEvents, 0, weapon);
  }
});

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

test('range2: a wrong damage fails the check', async t => {
  const { readFileSync } = await import('node:fs');
  const { compare, expected, measure, guns, distances } = await import('../../tools/range2.ts');
  const table: Parameters<typeof compare>[0] = JSON.parse(
    readFileSync(new URL('../../design2/weapons.json', import.meta.url), 'utf8'),
  );
  const shotgun = expected(table.find(w => w.id === 'shotgun')!, 3);
  assert.ok(Math.abs(shotgun.hitRate - 0.92) < 1e-12);
  assert.ok(Math.abs(shotgun.ttkSeconds - (8 + 24 * 0.08 / 0.92) / 30) < 1e-12);
  const insas = table.find(w => w.id === 'insas')!;
  assert.ok(expected(insas, 126.5).hitRate > 0);
  assert.deepEqual(expected(insas, 126.5), expected(insas, 110));
  assert.deepEqual(expected(insas, 126.50000000000001), { hitRate: 0, ttkSeconds: 60 });

  const rows = guns.flatMap(weapon => distances(weapon).map(metres => ({
    weapon, metres, ...measure(weapon, metres, 1000),
  })));
  assert.equal(rows.length, 27);
  assert.deepEqual(compare(table, rows), []);
  const wrong = table.map(w => w.id === 'insas' ? { ...w, dmg: w.dmg / 2 } : w);
  const failures = compare(wrong, rows);
  assert.ok(failures.some(line => /insas 45 m ttk_s .*expected .*measured/.test(line)));
  assert.ok(failures.every(line => line.startsWith('insas ')));

  const badRate = rows.map(row => row.weapon === 'insas' && row.metres === 45 ? { ...row, hitRate: 0 } : row);
  const rateErrors = compare(table, badRate);
  assert.equal(rateErrors.length, 1);
  assert.match(rateErrors[0]!, /insas 45 m hit% .*expected .*measured/);
  assert.ok(compare(table, []).length > 0);
  assert.ok(compare([], rows).length > 0);
  assert.ok(compare(table, rows.slice(1)).length > 0);
  assert.ok(compare(table, [...rows, rows[0]!]).length > 0);
  for (const invalid of [{ hitRate: NaN }, { ttkSeconds: Infinity }]) {
    assert.ok(compare(table, [{ ...rows[0]!, ...invalid }, ...rows.slice(1)]).length > 0);
  }
  // A single sniper trial yields 0 or 1/N hits per shot, never within 10% of 0.6075.
  const { spawnSync } = await import('node:child_process');
  const { fileURLToPath } = await import('node:url');
  const tool = fileURLToPath(new URL('../../tools/range2.ts', import.meta.url));
  const check = spawnSync(process.execPath, [tool, 'sniper', '1', '--check'], { encoding: 'utf8' });
  assert.equal(check.status, 1);
  assert.match(check.stderr, /sniper 240 m hit% expected .*measured/);
  t.diagnostic(failures.join(' | '));
});

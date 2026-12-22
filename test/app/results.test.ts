import assert from 'node:assert/strict';
import { test } from 'node:test';
import { coinsShown, newBest, newStarBonus, resultView, rewardLine, starCues, starsShown, statRows, shortName, topWeapons } from '../../src/app/results.ts';
import { tipKey } from '../../src/app/result-loss.ts';
import { ENDLESS, missionById } from '../../src/core/data/missions.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import type { HurtBy, RunResult } from '../../src/core/types.ts';

const won: Readonly<RunResult> = {
  mission: 1, seed: 1, won: true, seconds: 65, kills: 350,
  damageTaken: 27, hpLeft: 73, level: 4, leaks: 0, stars: 3,
};

test('results: a won run gives a won view', () => {
  const stats = { mission: 1, seconds: 65, kills: 350, damageTaken: 27 };
  assert.deepEqual(resultView(won, 140), { kind: 'won', ...stats, stars: 3, coins: 140 });
  assert.deepEqual(resultView(won), { kind: 'won', ...stats, stars: 3, coins: 0 });
  assert.deepEqual(resultView({ ...won, won: false, stars: 0 }, 140), { kind: 'lost', ...stats });
});

function checkDamageTip(source: HurtBy): void {
  const key = tipKey({ touch: 0, bullet: 0, sniper: 0, shell: 0, rock: 0, [source]: 40 });
  assert.equal(key, `tip.${source}`);
  const row = STRINGS[key];
  assert.equal(row?.length, 3);
  assert.ok(row?.every(line => line.trim().length > 0));
}

test('results: sipahi tip', () => checkDamageTip('touch'));
test('results: tez tip', () => checkDamageTip('touch'));
test('results: bhaari tip', () => checkDamageTip('touch'));
test('results: bunker tip', () => checkDamageTip('bullet'));
test('results: sniper tip', () => checkDamageTip('sniper'));
test('results: top tip', () => checkDamageTip('shell'));
test('results: drone tip', () => checkDamageTip('shell'));
test('results: boss tip', () => checkDamageTip('bullet'));

test('results: stars appear 0.4 s apart', () => {
  assert.deepEqual([-1, 0, 0.399, 0.4, 0.7999999999, 1.2, 3].map(time => starsShown(3, time)),
    [0, 0, 0, 1, 2, 3, 3]);
  assert.equal(starsShown(2, 10), 2);
  assert.equal(starsShown(0, 10), 0);
  assert.equal(starsShown(4, 10), 3);
});

test('results: each new star cues one rising tone', () => {
  assert.deepEqual(starCues(0, 1), [{ step: 0 }]);
  assert.deepEqual(starCues(1, 3), [{ step: 1 }, { step: 2 }]);
  assert.deepEqual(starCues(2, 2), []);
  assert.deepEqual(starCues(3, 1), []);
  assert.deepEqual(starCues(-1, 9), [{ step: 0 }, { step: 1 }, { step: 2 }]);
});

test('results: win stats show kills, time and health lost', () => {
  assert.deepEqual(statRows(resultView({ ...won, kills: 1234 })), [
    { key: 'result.kills', value: '1,234' },
    { key: 'result.time', value: '1:05' },
    { key: 'result.hurt', value: '27' },
  ]);
});

test('results: coins count up and stop at the total', () => {
  assert.equal(coinsShown(100, 2, -1), 0);
  assert.equal(coinsShown(100, 2, 0.8), 0);
  assert.equal(coinsShown(100, 2, 1.2), 50);
  assert.equal(coinsShown(100, 2, 1.6), 100);
  assert.equal(coinsShown(100, 2, 10), 100);
  assert.equal(coinsShown(55, 0, 0.4), 27);
  assert.equal(coinsShown(55.9, 0, 10), 55);
  assert.equal(coinsShown(-1, 0, 10), 0);
});

test('results: coin count takes 0.8 s and a tap skips it', () => {
  const coins = 1250;
  const lastStar = 1.2;
  assert.equal(coinsShown(coins, 3, lastStar - 0.001), 0);
  assert.equal(coinsShown(coins, 3, lastStar + 0.4), 625);
  assert.equal(coinsShown(coins, 3, lastStar + 0.799), 1248);
  assert.equal(coinsShown(coins, 3, lastStar + 0.8), coins);
  assert.equal(coinsShown(coins, 3, 0, true), coins);
  assert.equal(coinsShown(-1, 3, 0, true), 0);
});

test('results: reward line shows only on a first win', () => {
  const examples = [
    [1, ['card.name.lmg']], [8, ['card.name.jacket']], [9, ['card.name.saathi.gunner', 'card.name.saathi.medic']],
    [10, ['menu.endless']],
  ] as const;
  for (const [id, expected] of examples) {
    const line = rewardLine(missionById(id).reward, false);
    assert.deepEqual(line, expected);
    assert.ok(line);
    for (const key of line) {
      const row = STRINGS[key];
      assert.equal(row?.length, 3, key);
      assert.ok(row?.every(word => word.trim().length > 0), key);
    }
  }
  assert.equal(rewardLine(missionById(11).reward, false), null);
  assert.equal(rewardLine(missionById(1).reward, true), null);
});

test('results: a new best beats the saved time or kills', () => {
  assert.equal(newBest(null, won), 'kills');
  assert.equal(newBest({ seconds: 0, kills: 390 }, won), 'kills');
  assert.equal(newBest({ seconds: 180, kills: 340 }, won), 'kills');
  assert.equal(newBest({ seconds: 180, kills: 340 }, { ...won, mission: 6, won: false }), 'kills');
  assert.equal(newBest({ seconds: 180, kills: 360 }, won), null);
  assert.equal(newBest({ seconds: 180, kills: 350 }, won), null);

  const delivery = { ...won, mission: 2 };
  assert.equal(newBest(undefined, delivery), 'seconds');
  assert.equal(newBest({ seconds: 70, kills: 340 }, delivery), 'seconds');
  assert.equal(newBest({ seconds: 60, kills: 340 }, delivery), null);
  assert.equal(newBest({ seconds: 70, kills: 340 }, { ...delivery, won: false }), null);
  assert.equal(newBest(undefined, { ...won, mission: ENDLESS.id, won: false }), null);
});

test('results: only new stars show a bonus of 50 each', () => {
  assert.deepEqual(newStarBonus(1, 3), { count: 2, coins: 100 });
  assert.deepEqual(newStarBonus(0, 1), { count: 1, coins: 50 });
  assert.deepEqual(newStarBonus(0, 3), { count: 3, coins: 150 });
  assert.deepEqual(newStarBonus(3, 3), { count: 0, coins: 0 });
  assert.deepEqual(newStarBonus(2, 1), { count: 0, coins: 0 });
  assert.deepEqual(newStarBonus(2, 7), { count: 1, coins: 50 });
});

test('results: weapon damage lists the top three', () => {
  const tally = Object.freeze({ insas: 63.7, lmg: 63.8, sniper: 612, grenade: 63.7, mortar: 0 });
  assert.deepEqual(topWeapons(tally), [
    { key: 'card.sniper', value: 612 }, { key: 'card.lmg', value: 64 }, { key: 'card.insas', value: 64 },
  ]);
  assert.deepEqual(topWeapons({ insas: 0, lmg: -2, mortar: NaN }), []);
  assert.deepEqual(topWeapons({ insas: 47.1 }), [{ key: 'card.insas', value: 47 }]);
  assert.equal(shortName('INSAS: straight fire, fast'), 'INSAS');
  assert.equal(shortName('लाइट मशीन गन : शॉट'), 'लाइट मशीन गन');
  assert.equal(shortName('LMG'), 'LMG');
});

import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import table from '../../design/medals.json' with { type: 'json' };
import { todayIst } from '../../src/platform/clock.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld, seconds } from '../../src/core/sim.ts';
import {
  award, awardClaim, check, countRun, factsFromWorld, MEDAL_IDS, medalMissions, medalProgress, MEDALS,
  newTracker, runFacts, settleMedals, track,
} from '../../src/app/medals.ts';
import { decodeSave, newSave, validate } from '../../src/app/save.ts';

test('medals table: 46 unique ids and positive coins', () => {
  assert.equal(MEDALS.length, 46);
  assert.equal(new Set(MEDAL_IDS).size, 46);
  assert.deepEqual(MEDAL_IDS, table.map(row => row.id));
  assert.deepEqual(MEDALS, table);
  for (const { name, how, coins } of MEDALS) {
    assert.ok(name.trim() && how.trim());
    assert.ok(Number.isSafeInteger(coins) && coins > 0);
  }
});

test('medals save: an old save loads with empty star lists', () => {
  const original = { ...newSave(), stars: { 3: 3 }, coins: 215 };
  const legacy = { ...original, marks: undefined };
  const loaded = decodeSave(JSON.stringify(legacy));
  assert.equal(loaded.kind, 'ok');
  assert.deepEqual(loaded.save, original);
  const empty = { quickMissions: [], healthyMissions: [] };
  assert.deepEqual(medalMissions(loaded.save), empty);
  assert.deepEqual(medalMissions(validate(legacy, original.updatedAt)), empty);
  const marks = {
    12: { quick: true, healthy: true }, 2: { quick: false, healthy: true },
    21: { quick: true, healthy: true }, 4: { quick: true, healthy: 'bad' },
  };
  const valid = validate({ ...legacy, marks }, original.updatedAt);
  assert.deepEqual(medalMissions(valid), { quickMissions: [12], healthyMissions: [2,12] });
});

test('medals count: the same mission is recorded only once', () => {
  const save = newSave();
  save.totals.kills = save.totals.byKind.tez = 9;
  const before = structuredClone(save);
  const win = runFacts({ mission: 4, won: true, quick: true, kills: 10, byKind: { tez: 10 } });
  const first = countRun(save, win);
  assert.deepEqual(save, before);
  assert.deepEqual(medalMissions(first), { quickMissions: [4], healthyMissions: [] });
  const improved = countRun(first, runFacts({ mission: 4, won: true, healthy: true }));
  assert.deepEqual(medalMissions(improved), { quickMissions: [4], healthyMissions: [4] });
  assert.deepEqual(improved.totals, before.totals);
  assert.deepEqual(countRun(improved, win), improved);
  assert.deepEqual(countRun(save, { ...win, won: false }), before);
  assert.deepEqual(countRun(save, { ...win, mission: 21 }), before);
  assert.deepEqual(countRun(save, { kind: 'claim' }), before);
  assert.deepEqual(countRun(save, { kind: 'tribute' }), before);
});

test('medals tracker: a hurt counts only while carrying', () => {
  const start = newTracker();
  const events = [
    { type: 'hurt', amount: 11 }, { type: 'pickup', kind: 'dawai' },
    { type: 'hurt', amount: 3 }, { type: 'pickup', kind: 'roshni' },
  ] as const;
  const free = track(start, events, false);
  assert.deepEqual(free, { carryHits: 0, roshniPickups: 1 });
  assert.deepEqual(track(free, events, true), { carryHits: 2, roshniPickups: 2 });
  assert.deepEqual(free, { carryHits: 0, roshniPickups: 1 });
  assert.deepEqual(start, { carryHits: 0, roshniPickups: 0 });
  assert.equal(track(start, [], true), start);
});

test('medals facts: copies kills, hurt sources and weapon levels', () => {
  const world = createWorld(missionById(1), 1999, expectedLoadout(1));
  world.status = 'won';
  world.tick = 4;
  world.stats.kills = world.stats.byKind.tez = world.m.par.kills + 1;
  world.stats.hurtBy.rock = 1;
  world.stats.damageTaken = .4;
  world.p.hp = 10.2;
  world.goal.leaks = 2;
  world.p.weapons.insas = 8;
  world.saathi.push({ kind: 'rifle', pos: { ...world.p.pos }, cd: 0 });
  world.saathiLevel = 3;
  const today = '2026-07-26';
  const facts = factsFromWorld(world, { carryHits: 2, roshniPickups: 1 }, today);
  assert.deepEqual(facts, runFacts({
    mission: 1, won: true, kills: world.stats.kills, seconds: seconds(world), today,
    byKind: { tez: world.stats.kills }, hurtBy: { rock: 1 }, damageTaken: .4, hpLeft: 10.2,
    quick: true, healthy: true, stars: 3, leaks: 2, weapons: { insas: 8 },
    saathi: ['rifle'], saathiLevel: 3, carryHits: 2, roshniPickups: 1,
  }));
  world.stats.byKind.tez = world.stats.hurtBy.rock = world.p.weapons.insas = 0;
  world.saathi.length = 0;
  assert.equal(facts.byKind.tez, facts.kills);
  assert.equal(facts.hurtBy.rock, 1);
  assert.equal(facts.weapons.insas, 8);
  assert.deepEqual(facts.saathi, ['rifle']);
});

for (const [id, mission] of [
  ['pehli_jeet', 1], ['sher_choti', 10], ['tilak', 20], ['do_kandhe', 14],
] as const) {
  test(`medals wins: ${id} earned`, () => {
    const save = newSave(), facts = runFacts({ won: true, mission });
    assert.ok(check(save, facts).includes(id));
    assert.deepEqual(save.medals, {});
    save.medals[id] = '2026-01-01';
    assert.ok(!check(save, facts).includes(id));
    assert.equal(save.medals[id], '2026-01-01');
  });
  test(`medals wins: ${id} not yet`, () => {
    const save = newSave();
    assert.ok(!check(save, runFacts({ mission })).includes(id));
    assert.ok(!check(save, { kind: 'tribute' }).includes(id));
    if (mission !== 1) assert.ok(!check(save, runFacts({ mission: 1, won: true })).includes(id));
  });
}

for (const [id, required] of [
  ['taare_15', 15], ['taare_30', 30], ['taare_45', 45], ['taare_60', 60],
] as const) {
  const save = newSave();
  for (let n = 1; n <= required / 3; n++) save.stars[n] = 3;
  test(`medals taare: ${id} earned`, () => {
    assert.ok(check(save, runFacts()).includes(id));
    assert.ok(!check(save, { kind: 'claim' }).includes(id));
  });
  test(`medals taare: ${id} not yet`, () => {
    const short = { ...save, stars: { ...save.stars, 1: 2, 21: 3 } };
    assert.ok(!check(short, runFacts({ won: true, stars: 2 })).includes(id));
  });
}

for (const [id, target, single] of [
  ['dher_100', 100, false], ['dher_1000', 1000, false], ['dher_5000', 5000, false],
  ['dher_20000', 20000, false], ['dher_run_500', 500, true], ['dher_run_1000', 1000, true],
] as const) {
  function reached(n: number) {
    const save = newSave();
    save.totals.kills = single ? 20000 : n;
    return check(save, runFacts({ kills: single ? n : 1 })).includes(id);
  }
  test(`medals dher: ${id} earned`, () => assert.ok(reached(target)));
  test(`medals dher: ${id} not yet`, () => assert.ok(!reached(target - 1)));
}

for (const [id, kind, target] of [
  ['bunker_20', 'bunker', 20], ['sniper_50', 'sniper', 50], ['top_30', 'top', 30],
  ['drone_100', 'drone', 100], ['bhaari_100', 'bhaari', 100], ['tez_300', 'tez', 300],
  ['boss_5', 'boss', 5],
] as const) {
  function reached(n: number) {
    const save = newSave();
    save.totals.byKind.sipahi = 1000;
    save.totals.byKind[kind] = n;
    return check(save, runFacts({ byKind: { [kind]: 1 } })).includes(id);
  }
  test(`medals kind: ${id} earned`, () => assert.ok(reached(target)));
  test(`medals kind: ${id} not yet`, () => assert.ok(!reached(target - 1)));
}

test('medals health: bina_kharonch earned', () => {
  assert.ok(check(newSave(), runFacts({ won: true, damageTaken: 0 })).includes('bina_kharonch'));
});

test('medals health: bina_kharonch not yet', () => {
  assert.ok(!check(newSave(), runFacts({ won: true, damageTaken: .1 })).includes('bina_kharonch'));
  assert.ok(!check(newSave(), runFacts({ damageTaken: 0 })).includes('bina_kharonch'));
});

test('medals health: ek_saans earned', () => {
  assert.ok(check(newSave(), runFacts({ won: true, hpLeft: 10 })).includes('ek_saans'));
});

test('medals health: ek_saans not yet', () => {
  assert.ok(!check(newSave(), runFacts({ won: true, hpLeft: 10.1 })).includes('ek_saans'));
  assert.ok(!check(newSave(), runFacts({ hpLeft: 0 })).includes('ek_saans'));
});

for (const id of ['sehatmand_10', 'tezi_10', 'teen_taare_10'] as const) {
  function qualifying(missions: number) {
    const save = newSave();
    for (let i = 1; i <= 20; i++) {
      save.marks[i] = {
        quick: id !== 'tezi_10' || i <= missions,
        healthy: id !== 'sehatmand_10' || i <= missions,
      };
      save.stars[i] = id === 'teen_taare_10' && i > missions ? 2 : 3;
    }
    return save;
  }
  test(`medals stars: ${id} earned`, () => {
    assert.ok(check(qualifying(10), runFacts()).includes(id));
  });
  test(`medals stars: ${id} not yet`, () => {
    const save = qualifying(9);
    save.marks[21] = { healthy: true, quick: true };
    save.stars[21] = 3;
    const repeat = runFacts({ mission: 1, won: true, quick: true, healthy: true, stars: 3 });
    assert.ok(!check(countRun(save, repeat), repeat).includes(id));
  });
}

test('medals weapon: insas_8 earned', () => {
  assert.ok(check(newSave(), runFacts({ weapons: { insas: 8 } })).includes('insas_8'));
});

test('medals weapon: insas_8 not yet', () => {
  assert.ok(!check(newSave(), runFacts({ weapons: { insas: 7, lmg: 8 } })).includes('insas_8'));
});

test('medals weapon: teen_ustaad earned', () => {
  const weapons = { bayonet: 8, sniper: 8, grenade: 8 };
  assert.ok(check(newSave(), runFacts({ weapons })).includes('teen_ustaad'));
});

test('medals weapon: teen_ustaad not yet', () => {
  const weapons = { insas: 8, lmg: 8, mortar: 7 };
  assert.ok(!check(newSave(), runFacts({ weapons })).includes('teen_ustaad'));
});

test('medals weapon: sirf_insas earned', () => {
  assert.ok(check(newSave(), runFacts({ won: true })).includes('sirf_insas'));
});

test('medals weapon: sirf_insas not yet', () => {
  const other = runFacts({ won: true, weapons: { bayonet: 1 } });
  assert.ok(!check(newSave(), other).includes('sirf_insas'));
  assert.ok(!check(newSave(), runFacts()).includes('sirf_insas'));
});

test('medals toli: poori_toli earned', () => {
  const facts = runFacts({ saathi: ['gunner', 'medic', 'rifle', 'marksman'] });
  const save = newSave();
  assert.ok(check(save, facts).includes('poori_toli'));
  save.medals.poori_toli = '2026-01-02';
  assert.ok(!check(save, facts).includes('poori_toli'));
});

test('medals toli: poori_toli not yet', () => {
  const facts = runFacts({ saathi: ['gunner', 'rifle', 'rifle', 'marksman'] });
  assert.ok(!check(newSave(), facts).includes('poori_toli'));
});

test('medals toli: toli_5 earned', () => {
  assert.ok(check(newSave(), runFacts({ saathi: ['medic'], saathiLevel: 5 })).includes('toli_5'));
});

test('medals toli: toli_5 not yet', () => {
  assert.ok(!check(newSave(), runFacts({ saathiLevel: 5 })).includes('toli_5'));
  assert.ok(!check(newSave(), runFacts({ saathi: ['medic'], saathiLevel: 4 })).includes('toli_5'));
});

test('medals toli: akela earned', () => {
  assert.ok(check(newSave(), runFacts({ mission: 5, won: true })).includes('akela'));
});

test('medals toli: akela not yet', () => {
  assert.ok(!check(newSave(), runFacts({ mission: 4, won: true })).includes('akela'));
  assert.ok(!check(newSave(), runFacts({ mission: 5, won: true, saathi: ['medic'] })).includes('akela'));
  assert.ok(!check(newSave(), runFacts({ mission: 5 })).includes('akela'));
});

for (const [id, missions, fault] of [
  ['kandha', [4], { carryHits: 1 }],
  ['pul_band', [6,16], { leaks: 1 }],
  ['patthar_se_bache', [9,19], { hurtBy: { rock: 1 } }],
  ['andhere_ka_raja', [5], { roshniPickups: 1 }],
  ['ghere_se_bahar', [7], { hurtBy: { shell: 1 } }],
] as const) {
  test(`medals challenge: ${id} earned`, () => {
    for (const mission of missions) {
      const facts = runFacts({ mission, won: true, hurtBy: { bullet: 3 } });
      assert.ok(check(newSave(), facts).includes(id));
    }
  });
  test(`medals challenge: ${id} not yet`, () => {
    const save = newSave();
    for (const mission of missions) {
      assert.ok(!check(save, runFacts({ mission, won: true, ...fault })).includes(id));
      assert.ok(!check(save, runFacts({ mission })).includes(id));
    }
    assert.ok(!check(save, runFacts({ mission: 21, won: true })).includes(id));
  });
}

for (const [id, target] of [['endless_5', 300], ['endless_10', 600], ['endless_20', 1200]] as const) {
  test(`medals endless: ${id} earned`, () => {
    assert.ok(check(newSave(), runFacts({ mission: 21, seconds: target })).includes(id));
  });
  test(`medals endless: ${id} not yet`, () => {
    assert.ok(!check(newSave(), runFacts({ mission: 21, seconds: target - 1/30 })).includes(id));
    assert.ok(!check(newSave(), runFacts({ mission: 20, seconds: target })).includes(id));
  });
}

for (const [id, needed] of [['roz_7', 7], ['roz_30', 30]] as const) {
  test(`medals other: ${id} earned`, () => {
    const save = newSave();
    save.daily.claims = needed;
    assert.ok(check(save, { kind: 'claim' }).includes(id));
    assert.ok(!check(save, runFacts()).includes(id));
  });
  test(`medals other: ${id} not yet`, () => {
    const save = newSave();
    save.daily.claims = needed - 1;
    assert.ok(!check(save, { kind: 'claim' }).includes(id));
  });
}

test('medals other: shraddhanjali earned', () => {
  assert.deepEqual(check(newSave(), { kind: 'tribute' }), ['shraddhanjali']);
});

test('medals other: shraddhanjali not yet', () => {
  assert.ok(!check(newSave(), { kind: 'claim' }).includes('shraddhanjali'));
  assert.ok(!check(newSave(), runFacts({ won: true })).includes('shraddhanjali'));
});

for (const [id, month, day] of [
  ['azaadi', 8, 15], ['gantantra', 1, 26], ['vijay_diwas', 7, 26],
] as const) {
  const midnight = Date.UTC(2026, month - 1, day - 1, 18, 30);
  test(`medals date: ${id} earned`, () => {
    assert.ok(check(newSave(), runFacts({ today: todayIst(midnight) })).includes(id));
  });
  test(`medals date: ${id} not yet`, () => {
    assert.ok(!check(newSave(), runFacts({ today: todayIst(midnight - 1) })).includes(id));
  });
}

test('medals date: every id has a rule', () => {
  const save = newSave();
  save.daily.claims = 30;
  save.totals.kills = 20000;
  for (const kind of Object.keys(save.totals.byKind) as (keyof typeof save.totals.byKind)[]) {
    save.totals.byKind[kind] = 500;
  }
  for (let i = 1; i <= 20; i++) {
    save.stars[i] = 3;
    save.marks[i] = { quick: true, healthy: true };
  }
  const days = ['2026-08-15', '2026-01-26', '2026-07-26'];
  const won = [4,5,6,7,9,10,14,20].flatMap((mission, i) =>
    check(save, runFacts({ mission, won: true, today: days[i%3]!, damageTaken: 0, hpLeft: 100 })));
  const endless = runFacts({
    mission: 21, seconds: 1200, kills: 1000, weapons: { insas: 8, lmg: 8, mortar: 8 },
    saathi: ['gunner', 'medic', 'rifle', 'marksman'], saathiLevel: 5,
  });
  const observed = new Set([
    ...won, ...check(save, endless), ...check(save, runFacts({ mission: 1, won: true, hpLeft: 9 })),
    ...check(save, { kind: 'claim' }), ...check(save, { kind: 'tribute' }),
  ]);
  assert.deepEqual(observed, new Set(MEDAL_IDS));
});

test('medals pay: the same medal is never paid twice', () => {
  const save = newSave(), today = '2026-08-15';
  save.medals = { pehli_jeet: '2026-02-12', legacy: '2025-06-03' };
  save.coins = 77;
  const before = structuredClone(save);
  const facts = runFacts({
    mission: 10, today, won: true, damageTaken: 40, hpLeft: 60, saathi: ['medic'], weapons: { lmg: 1 },
  });
  const first = award(save, facts, today);
  assert.deepEqual(save, before);
  assert.deepEqual(first.earned, ['sher_choti', 'azaadi']);
  const coins = save.coins + table.find(m => m.id === 'sher_choti')!.coins
    + table.find(m => m.id === 'azaadi')!.coins;
  assert.deepEqual(first.save, { ...save, coins, medals: { ...save.medals, sher_choti: today, azaadi: today } });
  const again = award(first.save, { ...facts, today: '2027-08-15' }, '2027-08-15');
  assert.equal(again.save, first.save);
  assert.deepEqual(again.earned, []);
  const full = { ...save, coins: Number.MAX_SAFE_INTEGER };
  assert.deepEqual(award(full, facts, today), { save: full, earned: [] });
  assert.deepEqual(award(save, facts, '2026-02-31'), { save, earned: [] });
});

test('medals wiring: run end counts then awards', () => {
  const save = newSave(), today = '2026-05-06';
  for (let i = 1; i <= 9; i++) save.marks[i] = { quick: true, healthy: true };
  save.daily.claims = 7;
  const facts = runFacts({ mission: 10, won: true, quick: true, healthy: true, today });
  const result = settleMedals(save, facts);
  assert.equal(save.marks[10], undefined);
  assert.deepEqual(result.save.marks[10], { quick: true, healthy: true });
  assert.equal(result.save.medals.tezi_10, today);
  assert.equal(result.save.medals.sehatmand_10, today);
  assert.equal(result.save.medals.roz_7, undefined);
  assert.equal(settleMedals(result.save, facts).save, result.save);
  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.match(main, /function start\([^]*?medalTracker = newTracker\(\)/);
  const playTick = main.split('\nfunction playTick(')[1]?.split('\n}\n')[0]?.replace(/\s+/g, ' ');
  assert.ok(playTick?.includes([
    'const carrying = world.p.carrying > 0;',
    'if (recorder) record(recorder, world, input);',
    "if (perf && was === 'playing') {",
    'const active = world;',
    'const before = active.tick;',
    'perf.tickMs = timed(perf.tickMs, perfClock, () => step(active, input), true);',
    'perf.ticks += active.tick - before;',
    '} else step(world, input);',
    'if (stressRun) stressTick(world);',
    'else medalTracker = track(medalTracker, world.events, carrying);',
  ].join(' ')), 'Read carrying before simulation and track medal events after simulation outside stress runs');
  const finish = main.slice(main.indexOf('function finishRun('), main.indexOf('function finishCredits('));
  assert.match(finish, /endMission\([^]*?settleMedals\(save, factsFromWorld\(world, medalTracker, systemClock\(\)\.today\(\)\)\)[^]*?persist\(\)/);
  assert.equal(finish.match(/\bpersist\(\)/g)?.length, 1);
  assert.match(main, /function leaveTribute\([^]*?touch\([^]*?award\(save, \{ kind: 'tribute' \}[^]*?tribute\.earned\.length[^]*?uiSound\(liveSfx, 'medal'\)/);
  const daily = awardClaim(result.save, today);
  assert.deepEqual(daily.earned, ['roz_7']);
  assert.equal(awardClaim(daily.save, today).save, daily.save);
});

test('medals progress: kills and stars are capped at need', () => {
  const save = newSave();
  save.totals.kills = 741;
  save.totals.byKind.drone = 42;
  save.medals.boss_5 = '2025-10-01';
  save.daily.claims = 11;
  for (let i = 1; i <= 6; i++) {
    save.stars[i] = 3;
    save.marks[i] = { quick: i <= 4, healthy: i <= 2 };
  }
  assert.equal(MEDAL_IDS.filter(id => medalProgress(save, id)).length, 20);
  assert.deepEqual(medalProgress(save, 'dher_100'), { have: 100, need: 100 });
  assert.deepEqual(medalProgress(save, 'dher_1000'), { have: 741, need: 1000 });
  assert.deepEqual(medalProgress(save, 'taare_15'), { have: 15, need: 15 });
  assert.deepEqual(medalProgress(save, 'taare_60'), { have: 18, need: 60 });
  assert.deepEqual(medalProgress(save, 'drone_100'), { have: 42, need: 100 });
  assert.deepEqual(medalProgress(save, 'boss_5'), { have: 5, need: 5 });
  assert.deepEqual(medalProgress(save, 'tezi_10'), { have: 4, need: 10 });
  assert.deepEqual(medalProgress(save, 'sehatmand_10'), { have: 2, need: 10 });
  assert.deepEqual(medalProgress(save, 'teen_taare_10'), { have: 6, need: 10 });
  assert.deepEqual(medalProgress(save, 'roz_30'), { have: 11, need: 30 });
  assert.equal(medalProgress(save, 'dher_run_500'), null);
});

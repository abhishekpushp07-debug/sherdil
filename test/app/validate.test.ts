import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { MAX_WEAPON_LEVEL, WEAPONS } from '../../src/core/data/arsenal.ts';
import { ENEMIES } from '../../src/core/data/enemies.ts';
import { ENDLESS, MISSIONS, STAR_UNLOCKS } from '../../src/core/data/missions.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import type { MissionDef, WeaponDef, WeaponLevel } from '../../src/core/types.ts';
import {
  checkDesign, checkEnemies, checkMissions, checkRewards, checkStrings, checkUnlocks, checkWeapons,
  formatProblem, loadDenyWords, validateAll, type Problem,
} from '../../tools/validate-data.ts';

test('validate: star unlocks are reachable', () => {
  const missions = [...MISSIONS, ENDLESS];
  assert.deepEqual(checkUnlocks(STAR_UNLOCKS, missions), []);
  const unlock = STAR_UNLOCKS[0]!;
  const maximum = MISSIONS.length * 3;
  assert.deepEqual(checkUnlocks([{ ...unlock, stars: maximum }], missions), []);

  const cases = [
    [[{ ...unlock, stars: maximum + 1 }], maximum + 1, /maximum of 60/],
    [[{ ...unlock, stars: 0 }], 0, /positive whole number/],
    [[{ ...unlock, stars: 10 }, unlock], unlock.stars, /greater than 10/],
  ] as const;
  for (const [unlocks, stars, message] of cases) {
    const problems = checkUnlocks(unlocks, missions);
    assert.equal(problems.length, 1);
    assert.equal(problems[0]?.id, stars);
    assert.match(problems[0]!.message, message);
  }
});

test('validate: reward chain matches the owner list', () => {
  assert.deepEqual(checkRewards(MISSIONS), []);
  const broken = MISSIONS.map((mission): MissionDef => {
    if (mission.id === 1) return { ...mission, reward: { kind: 'weapon', id: 'sniper' } };
    if (mission.id === 9) return { ...mission, reward: { kind: 'saathi', kinds: ['gunner'] } };
    return mission;
  });
  const problems = checkRewards(broken);
  assert.deepEqual(problems.map((problem) => problem.id), [1, 9]);
  assert.match(problems[0]!.message, /expected weapon lmg, found weapon sniper/);
  assert.match(problems[1]!.message, /expected saathi \["gunner","medic"\], found saathi \["gunner"\]/);
});

test('validate: star rewards and coin rewards', () => {
  const missions = [...MISSIONS, ENDLESS];
  assert.deepEqual(checkRewards(missions, STAR_UNLOCKS), []);
  const broken = missions.map((mission): MissionDef => {
    if (mission.id === 11) return { ...mission, reward: { kind: 'weapon', id: 'sniper' } };
    if (mission.id === 12) return { ...mission, reward: { kind: 'coins', amount: 0 } };
    return mission;
  });
  const unlocks: typeof STAR_UNLOCKS = [
    { stars: 6, reward: { kind: 'weapon', id: 'mortar' } },
    ...STAR_UNLOCKS.slice(1),
    { stars: 20, reward: { kind: 'weapon', id: 'sniper' } },
  ];
  const problems = checkRewards(broken, unlocks);
  assert.deepEqual(problems.map((problem) => [problem.table, problem.id]), [
    ['mission rewards', 11], ['mission rewards', 12], ['star rewards', 6], ['star rewards', 20],
  ]);
  assert.match(problems[0]!.message, /positive coin reward, found weapon sniper/);
  assert.match(problems[1]!.message, /positive coin reward, found 0 coins/);
  assert.match(problems[2]!.message, /expected weapon sniper, found weapon mortar/);
  assert.match(problems[3]!.message, /unexpected reward weapon sniper/);
});

test('validate: strings have three texts', () => {
  assert.deepEqual(checkStrings(STRINGS), []);
  const problems = checkStrings({
    ...STRINGS,
    'test.short': ['One', 'दो'],
    'test.blank': ['One', ' \t\n ', 'Three'],
    'test.notText': ['One', 2, 'Three'],
    'test.notRow': null,
  });
  assert.deepEqual(problems.map((problem) => problem.id), ['test.short', 'test.blank', 'test.notText', 'test.notRow']);
  assert.match(problems[0]!.message, /expected 3 language entries, found 2/);
  assert.match(problems[1]!.message, /language 2 must contain non-empty text/);
  assert.match(problems[2]!.message, /language 2 must contain non-empty text/);
  assert.match(problems[3]!.message, /expected an array of 3 language entries/);
});

test('validate: deny list loads', () => {
  const words = loadDenyWords();
  assert.ok(words.length >= 20);
  assert.equal(new Set(words).size, words.length);
  for (const word of words) {
    assert.match(word, /^[\p{L}\p{M}]+$/u);
    assert.equal(word, word.toLowerCase());
  }
  for (const allowed of ['india', 'insas', 'bofors']) assert.ok(!words.includes(allowed));
});

test('validate: denied words are reported', () => {
  assert.deepEqual(checkStrings(STRINGS, loadDenyWords()), []);
  const denied = ['vorkali', 'भूंजिका'];
  const problems = checkStrings({
    ...STRINGS,
    'test.denied': ['(Vorkali!) ke baad', 'यह भूंजिका है।', 'Vorkalika and भूंजिकापुर are longer.'],
  }, denied);
  assert.deepEqual(problems, [
    { table: 'strings', id: 'test.denied', message: 'language 1 contains denied word "Vorkali"' },
    { table: 'strings', id: 'test.denied', message: 'language 2 contains denied word "भूंजिका"' },
  ]);
});

function readDesign(file: string): unknown {
  return JSON.parse(readFileSync(new URL(`../../design/${file}`, import.meta.url), 'utf8'));
}

function designList(file: string): readonly unknown[] {
  const rows = readDesign(file);
  assert.ok(Array.isArray(rows));
  return rows;
}

function patchDesignRow(rows: readonly unknown[], index: number, changes: Readonly<Record<string, unknown>>): unknown[] {
  const row = rows[index];
  assert.ok(row && typeof row === 'object' && !Array.isArray(row));
  return rows.map((entry, i) => i === index ? { ...row, ...changes } : entry);
}

test('validate: design lists have their fields', () => {
  const cases = [
    ['animations.json', { exactly: '' }, ['exactly']],
    ['boards.json', { value: null }, ['value']],
    ['music.json', { bpm: 0, notes: 'A', layers: '' }, ['layers', 'bpm', 'notes']],
  ] as const;
  for (const [file, changes, fields] of cases) {
    const rows = designList(file);
    assert.deepEqual(checkDesign(file, rows), []);
    const problems = checkDesign(file, patchDesignRow(rows, 0, changes));
    assert.deepEqual(problems.map((problem) => [problem.table, problem.id, problem.message.split(' ')[0]]),
      fields.map((field) => [file, 1, field]));
  }
  assert.equal(checkDesign('music.json', {})[0]?.id, 'file');
  assert.equal(checkDesign('animations.json', [null])[0]?.id, 1);
});

test('validate: rewards and shop are sound', () => {
  const daily = designList('daily.json');
  assert.deepEqual(checkDesign('daily.json', daily), []);
  const dailyProblems = checkDesign('daily.json', patchDesignRow(daily, 6, { day: 8, coins: 0 }));
  assert.deepEqual(dailyProblems.map((problem) => problem.id), [7, 7]);
  assert.match(dailyProblems[0]!.message, /expected day 7, found 8/);
  assert.match(dailyProblems[1]!.message, /must award 700 coins/);
  assert.equal(checkDesign('daily.json', daily.slice(1)).at(-1)?.id, 'file');

  const medals = designList('medals.json');
  assert.deepEqual(checkDesign('medals.json', medals), []);
  const medalProblems = checkDesign('medals.json', [...patchDesignRow(medals, 0, { coins: -1 }), medals[0]]);
  assert.deepEqual(medalProblems.map((problem) => problem.id), [1, medals.length + 1]);
  assert.match(medalProblems[0]!.message, /coins must be non-negative/);
  assert.match(medalProblems[1]!.message, /id .* repeats/);

  const shop = readDesign('shop.json');
  assert.ok(shop && typeof shop === 'object' && 'uniforms' in shop && 'guns' in shop && 'helmets' in shop);
  assert.deepEqual(checkDesign('shop.json', shop), []);
  for (const group of ['uniforms', 'guns', 'helmets'] as const) {
    const groupRows: unknown = shop[group];
    assert.ok(Array.isArray(groupRows));
    const rows: readonly unknown[] = groupRows;
    const problems = checkDesign('shop.json', { ...shop, [group]: [...patchDesignRow(rows, 0, { coins: -1, stars: -1 }), rows[0]] });
    assert.deepEqual(problems.map((problem) => problem.id), [`${group} 1`, `${group} 1`, `${group} ${rows.length + 1}`]);
    assert.match(problems[0]!.message, /coins must be non-negative/);
    assert.match(problems[1]!.message, /stars must be non-negative/);
    assert.match(problems[2]!.message, /id .* repeats/);
  }
});

test('validate: screen boxes are on screen', () => {
  const screens = designList('screens.json');
  assert.deepEqual(checkDesign('screens.json', screens), []);
  const screen = screens[0];
  assert.ok(screen && typeof screen === 'object' && 'elements' in screen && Array.isArray(screen.elements));
  const sourceElements: readonly unknown[] = screen.elements;
  const element = sourceElements[0];
  assert.ok(element && typeof element === 'object');
  const edge = { ...element, kind: 'panel', x: 700, y: 1260, w: 20, h: 20 };
  const elements = [
    edge, { ...edge, w: 21 }, { ...edge, h: 21 }, { ...edge, x: -1 },
    { ...edge, h: -1 }, { ...edge, kind: 'overlay' }, { ...edge, y: null },
  ];
  const broken = [...patchDesignRow(screens, 0, { elements }), { ...screen, elements: null }];
  const problems = checkDesign('screens.json', broken);
  assert.deepEqual(problems.map((problem) => problem.id), [1, 1, 1, 1, 1, 1, screens.length + 1, screens.length + 1]);
  assert.match(problems[0]!.message, /element 2 box .* outside 720 by 1280/);
  assert.match(problems[1]!.message, /element 3 box .* outside 720 by 1280/);
  assert.match(problems[2]!.message, /element 4 box .* outside 720 by 1280/);
  assert.match(problems[3]!.message, /element 5 box .* outside 720 by 1280/);
  assert.match(problems[4]!.message, /element 6 has an unsupported kind/);
  assert.match(problems[5]!.message, /element 7 box must have finite coordinates and size/);
  assert.match(problems[6]!.message, /id .* repeats/);
  assert.match(problems[7]!.message, /elements must be a list/);
});

test('validate: sound recipes are sound', () => {
  const file = 'sfx.json';
  const sounds = designList(file);
  assert.deepEqual(checkDesign(file, sounds), []);
  const firstChanged = patchDesignRow(sounds, 0, { from: undefined, secs: 0, maxPerSecond: 0, gain: 1.5 });
  const broken = [...patchDesignRow(firstChanged, 1, { gain: 0 }), sounds[0]];
  const problems = checkDesign(file, broken);
  assert.deepEqual(problems.map((problem) => [problem.id, problem.message.split(' ')[0]]), [
    [1, 'from'], [1, 'secs'], [1, 'maxPerSecond'], [1, 'gain'], [2, 'gain'], [sounds.length + 1, 'name'],
  ]);
  assert.match(problems.at(-1)!.message, /name .* repeats/);
});

test('validate: clean data has no problems', () => {
  assert.deepEqual(validateAll(), []);

  const problem: Problem = { table: 'missions', id: 2, message: 'start lies\noutside the map' };
  assert.equal(formatProblem(problem), 'missions[2]: start lies outside the map');
});

test('validate: weapons have eight levels', () => {
  assert.deepEqual(checkWeapons(WEAPONS), []);
  const broken = {
    ...WEAPONS,
    insas: { ...WEAPONS.insas, levels: WEAPONS.insas.levels.slice(1) },
    lmg: { ...WEAPONS.lmg, levels: [...WEAPONS.lmg.levels, WEAPONS.lmg.levels.at(-1)!] },
  };
  assert.deepEqual(checkWeapons(broken), [
    { table: 'weapons', id: 'insas', message: `expected ${MAX_WEAPON_LEVEL} levels, found 7` },
    { table: 'weapons', id: 'lmg', message: `expected ${MAX_WEAPON_LEVEL} levels, found 9` },
  ]);
});

test('validate: weapon stats are monotone', () => {
  assert.deepEqual(checkWeapons(WEAPONS), []);
  const cases: readonly [WeaponDef, keyof WeaponLevel, Partial<WeaponLevel>][] = [
    [WEAPONS.insas, 'damage', { damage: 0 }],
    [WEAPONS.lmg, 'count', { count: 1 }],
    [WEAPONS.bayonet, 'area', { area: 0 }],
    [WEAPONS.sniper, 'pierce', { pierce: 0 }],
    [WEAPONS.bofors, 'cooldown', { cooldown: 100 }],
  ];
  for (const [weapon, stat, change] of cases) {
    const levels = weapon.levels.map((level, i) => i === 1 ? { ...level, ...change } : level);
    const problems = checkWeapons({ ...WEAPONS, [weapon.id]: { ...weapon, levels } });
    assert.equal(problems.length, 1, stat);
    assert.equal(problems[0]?.id, weapon.id);
    assert.match(problems[0]!.message, new RegExp(`${weapon.id} level 2 ${stat}`));
  }
});

test('validate: enemies have hp and radius', () => {
  assert.deepEqual(checkEnemies(ENEMIES), []);
  const broken = {
    ...ENEMIES,
    sipahi: { ...ENEMIES.sipahi, hp: 0 },
    tez: { ...ENEMIES.tez, radius: -1 },
    bhaari: { ...ENEMIES.bhaari, speed: -1 },
    sniper: { ...ENEMIES.sniper, hp: Infinity },
    drone: { ...ENEMIES.drone, radius: NaN },
  };
  const problems = checkEnemies(broken);
  assert.deepEqual(problems.map((p) => p.id), ['sipahi', 'tez', 'bhaari', 'sniper', 'drone']);
  assert.deepEqual(problems.map((p) => p.message.split(' ')[0]), ['hp', 'radius', 'speed', 'hp', 'radius']);
});

test('validate: start is inside the map', () => {
  assert.deepEqual(checkMissions([...MISSIONS, ENDLESS]), []);
  const mission = MISSIONS[0]!;
  assert.deepEqual(checkMissions([
    { ...mission, start: { x: 0, y: 0 } },
    { ...ENDLESS, start: { x: ENDLESS.size.w, y: ENDLESS.size.h } },
  ]), []);
  const problems = checkMissions([
    { ...mission, start: { ...mission.start, x: -1 } },
    { ...ENDLESS, start: { ...ENDLESS.start, y: ENDLESS.size.h + 1 } },
  ]);
  assert.deepEqual(problems.map((p) => p.id), [mission.id, ENDLESS.id]);
  assert.ok(problems.every((p) => p.table === 'missions' && p.message.startsWith('start')));
});

test('validate: obstacles are inside the map', () => {
  assert.deepEqual(checkMissions([...MISSIONS, ENDLESS]), []);
  const mission = MISSIONS[0]!;
  const obstacle = { ...mission.obstacles[0]!, pos: { x: mission.size.w, y: 0 } };
  assert.deepEqual(checkMissions([{ ...mission, obstacles: [obstacle] }]), []);

  const outside = { ...obstacle, pos: { x: mission.size.w + 1, y: 0 } };
  const problems = checkMissions([{ ...mission, obstacles: [obstacle, outside] }]);
  assert.deepEqual(problems, [{
    table: 'missions', id: mission.id, message: `obstacle 2 centre (${outside.pos.x}, 0) lies outside the map`,
  }]);
});

test('validate: waves have from below to', () => {
  assert.deepEqual(checkMissions([...MISSIONS, ENDLESS]), []);
  const mission = MISSIONS[0]!;
  const first = mission.waves[0]!;
  const waves = [
    { ...first, from: first.to },
    { ...mission.waves[1]!, every: 0 },
    { ...mission.waves[2]!, batch: 0 },
  ];
  const problems = checkMissions([{ ...mission, waves }]);
  assert.deepEqual(problems.map((p) => p.id), [mission.id, mission.id, mission.id]);
  assert.deepEqual(problems.map((p) => p.message.split(' ').slice(0, 3).join(' ')), [
    'wave 1 from', 'wave 2 every', 'wave 3 batch',
  ]);
});

test('validate: drops are sorted by time', () => {
  assert.deepEqual(checkMissions([...MISSIONS, ENDLESS]), []);
  const mission = MISSIONS[0]!;
  const drop = mission.drops[0]!;
  assert.deepEqual(checkMissions([{ ...mission, drops: [drop, drop] }]), []);

  const problems = checkMissions([{
    ...mission,
    drops: [{ ...drop, t: -1 }, drop, { ...drop, t: drop.t - 1 }],
    radio: [...mission.radio].reverse(),
  }]);
  assert.deepEqual(problems.map((p) => p.id), [mission.id, mission.id, mission.id]);
  assert.deepEqual(problems.map((p) => p.message.split(' ').slice(0, 3).join(' ')), [
    'drop 1 time', 'drop 3 time', 'radio 2 time',
  ]);
});

test('validate: radio keys exist in all languages', () => {
  assert.deepEqual(checkMissions([...MISSIONS, ENDLESS], STRINGS), []);
  const mission = MISSIONS[0]!;
  const missing = 'm1.fixture.missing';
  const line = mission.radio[1]!;
  const row = STRINGS[line.key]!;
  const strings: typeof STRINGS = { ...STRINGS, [line.key]: [row[0], '   ', row[2]] };
  const problems = checkMissions([{
    ...mission, radio: [{ ...mission.radio[0]!, key: missing }, line],
  }], strings);
  assert.deepEqual(problems, [
    { table: 'missions', id: mission.id, message: `radio key ${missing} is missing from strings` },
    { table: 'missions', id: mission.id, message: `radio key ${line.key} has a blank translation in slot 2` },
  ]);
});

test('validate: par values are positive', () => {
  assert.deepEqual(checkMissions([...MISSIONS, ENDLESS]), []);
  const mission = MISSIONS[0]!;
  const par = { seconds: 0, kills: -1, hpLoss: 0 };
  const problems = checkMissions([{ ...mission, par }, ENDLESS]);
  assert.deepEqual(problems.map((p) => p.id), [mission.id, mission.id, mission.id]);
  assert.deepEqual(problems.map((p) => p.message.split(' ').slice(0, 2).join(' ')), [
    'par seconds', 'par kills', 'par hpLoss',
  ]);
});

test('validate: placed things are inside the map', () => {
  assert.deepEqual(checkMissions([...MISSIONS, ENDLESS]), []);
  const [supply, delivery, destroy, rescue, , hold, , , climb] = MISSIONS;
  assert.ok(supply && delivery?.objective.kind === 'deliver' && destroy && rescue?.objective.kind === 'rescue');
  assert.ok(hold?.objective.kind === 'hold' && climb?.objective.kind === 'climb');
  const outside = { x: -1, y: 0 };
  const zone = hold.objective.zone;
  const broken: MissionDef[] = [
    { ...supply, boxes: [{ ...supply.boxes[0]!, pos: outside }] },
    { ...delivery, objective: { ...delivery.objective, stops: [outside] } },
    { ...destroy, placed: [{ ...destroy.placed[0]!, pos: outside }] },
    { ...rescue, objective: { ...rescue.objective, casualties: [outside], base: outside } },
    { ...hold, objective: { ...hold.objective, zone: { ...zone, x: hold.size.w - zone.w + 1 } } },
    { ...climb, objective: { ...climb.objective, summitY: climb.size.h + 1 } },
  ];
  const expected = [
    [supply.id, 'box 1'], [delivery.id, 'delivery stop 1'], [destroy.id, 'placed enemy 1'],
    [rescue.id, 'casualty 1'], [rescue.id, 'rescue base'], [hold.id, 'hold zone'], [climb.id, 'summit'],
  ] as const;
  const problems = checkMissions(broken);
  assert.deepEqual(problems.map((p) => p.id), expected.map(([id]) => id));
  for (const [index, [, label]] of expected.entries()) assert.ok(problems[index]?.message.startsWith(label));
});

test('validate: which asks for it', () => {
  const checks = (...paths: string[]) => execFileSync(process.execPath, ['tools/which-tests.ts', ...paths],
    { encoding: 'utf8' }).trim().split(/\r?\n/);
  const files = ['src/core/data/strings.ts', 'design/music.json', 'docs/DENY_WORDS.txt'];
  for (const path of files) assert.ok(checks(path).includes('npm run validate'), path);
  assert.equal(checks(...files).filter(line => line === 'npm run validate').length, 1);
  assert.ok(!checks('docs/COMMANDS.md').includes('npm run validate'));
});

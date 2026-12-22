import assert from 'node:assert/strict';
import { test } from 'node:test';
import { NEUTRAL } from '../../src/core2/bot2.ts';
import { fingerprint2 } from '../../src/core2/fingerprint.ts';
import type { InputLog2 } from '../../src/core2/replay.ts';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import { step2, SYSTEMS } from '../../src/core2/step.ts';
import type { Input2, Soldier, World2 } from '../../src/core2/types.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('replay: a log replays to the same fingerprint', async (t) => {
  const { record2, playLog2 } = await import('../../src/core2/replay.ts');
  const scenario = SCENARIOS.range();
  const seed = 7;
  const world = createWorld2(scenario, seed);
  const [foe] = world.foes;
  assert.ok(foe);
  const idle: Input2 = { mx: 0, my: 0, sprint: false, stance: null, holdFire: false, tap: null };
  const east: Input2 = { ...idle, mx: 0.5 };
  const tap: Input2 = { ...east, tap: foe.id };
  const crouch: Input2 = { ...tap, stance: 'crouch' };
  const sprint: Input2 = { ...crouch, sprint: true };
  const hold: Input2 = { ...sprint, holdFire: true };
  const north: Input2 = { ...hold, mx: 0, my: -0.75 };
  const releaseTap: Input2 = { ...north, tap: null };
  const entries: InputLog2['entries'] = [
    [25, east], [75, tap], [125, crouch], [175, sprint],
    [225, hold], [275, north], [450, releaseTap], [525, idle],
  ];
  let log: InputLog2 = { v: 1, scenario: scenario.id, seed, end: 0, entries: [] };
  const controls = { ...idle };
  const expected: Input2[] = [];
  let cursor = 0;
  for (let tick = 0; tick < 600; tick++) {
    const entry = entries[cursor];
    if (entry?.[0] === tick) {
      Object.assign(controls, entry[1]);
      cursor++;
    }
    if (tick === 300) log = JSON.parse(JSON.stringify(log));
    expected.push({ ...controls });
    const input = tick === 10 ? { ...controls, mx: NaN, my: Infinity } : controls;
    record2(log, world, input);
    step2(world, input);
  }
  controls.mx = 1;
  controls.tap = foe.id;
  assert.deepEqual(log, { v: 1, scenario: scenario.id, seed, end: 600, entries });

  const applied: Input2[] = [];
  const move = SYSTEMS.find(({ name }) => name === 'move');
  assert.ok(move);
  const { run } = move;
  t.mock.method(move, 'run', (state: World2, input: Input2) => {
    applied.push({ ...input });
    return run(state, input);
  });
  const roundTrip: InputLog2 = JSON.parse(JSON.stringify(log));
  const replayed = playLog2(roundTrip, scenario);
  assert.equal(replayed.tick, 600);
  assert.deepEqual(applied, expected);
  assert.deepEqual(replayed, world);
  assert.equal(fingerprint2(replayed), fingerprint2(world));
  assert.deepEqual(roundTrip, log);
  assert.throws(() => playLog2(log, { ...scenario, id: 'different' }), /scenario/i);
  assert.throws(() => playLog2({ ...log, end: Infinity }, scenario), /end tick/i);

  const damage = SYSTEMS.find(({ name }) => name === 'damage');
  assert.ok(damage);
  t.mock.method(damage, 'run', (state: World2) => { state.soldier.hp = 0; });
  const terminal = playLog2(log, scenario);
  assert.equal(terminal.tick, 1);
  assert.equal(terminal.status, 'lost');
});

test('replay: sprint and stance replay the same', async () => {
  const { record2, playLog2 } = await import('../../src/core2/replay.ts');
  const scenario = SCENARIOS.range();
  const seed = 7;
  const world = createWorld2(scenario, seed);
  const [foe] = world.foes;
  assert.ok(foe);

  const changes: [number, Partial<Input2>][] = [
    [0, { mx: 1 }], [6, { mx: 0 }], [10, { mx: 1 }], [14, { mx: 0.5 }],
    [16, { sprint: true }], [18, { mx: 0.8 }], [22, { stance: 'crouch' }], [23, { stance: null }],
    [30, { holdFire: true }], [31, { tap: foe.id }], [32, { my: -0.5 }],
    [33, { stance: 'prone' }], [34, { stance: null }], [55, { stance: 'stand' }], [56, { stance: null }],
  ];
  const log: InputLog2 = { v: 1, scenario: scenario.id, seed, end: 0, entries: [] };
  const expected: InputLog2['entries'] = [];
  const input = { ...NEUTRAL };
  let cursor = 0;
  for (let tick = 0; tick < 60; tick++) {
    const change = changes[cursor];
    if (change?.[0] === tick) {
      Object.assign(input, change[1]);
      expected.push([tick, { ...input }]);
      cursor++;
    }
    record2(log, world, input);
    step2(world, input);
    if (tick === 10 || tick === 18) {
      assert.equal(world.soldier.gait, 'sprint');
      assert.ok((world.soldier.stamina ?? Infinity) < 100);
    }
    if (tick === 29) assert.equal(world.soldier.stance, 'crouch');
    if (tick === 50) assert.equal(world.soldier.stance, 'prone');
  }
  assert.equal(world.tick, 60);
  assert.equal(log.end, 60);
  assert.deepEqual(log.entries, expected);
  assert.equal(log.entries.length, changes.length);
  assert.deepEqual(world.soldier.change, { to: 'stand', ticksLeft: 13 });
  assert.ok((world.soldier.stepDistance ?? 0) > 0);

  const replay = playLog2(JSON.parse(JSON.stringify(log)), scenario);
  assert.deepEqual(replay, world);
  const original = fingerprint2(world);
  assert.equal(fingerprint2(replay), original);
  const mutations: Partial<Soldier>[] = [
    { stamina: 75 }, { lockTicks: 1 }, { gait: 'still' }, { stance: 'crouch' },
    { change: null }, { change: { to: 'crouch', ticksLeft: 13 } }, { change: { to: 'stand', ticksLeft: 12 } },
    { lastFullTick: world.tick }, { tapArmed: true }, { stepDistance: 0 }, { tiredPending: true },
    { action: 'climb' }, { load: 0.81 }, { heavy: true },
  ];
  for (const mutation of mutations) {
    assert.notEqual(fingerprint2({ ...world, soldier: { ...world.soldier, ...mutation } }), original,
      JSON.stringify(mutation));
  }
  const reordered = { ...world, soldier: { ...world.soldier, change: { ticksLeft: 13, to: 'stand' as const } } };
  assert.equal(fingerprint2(reordered), original);
});

test('replay: mode-only changes keep sparse snapshots', async (t) => {
  const { record2, playLog2 } = await import('../../src/core2/replay.ts');
  const scenario = SCENARIOS.range();
  const world = createWorld2(scenario, 7);
  const log: InputLog2 = { v: 1, scenario: scenario.id, seed: 7, end: 0, entries: [] };
  const auto: Input2 = { ...NEUTRAL, mode: 'auto' };
  const east: Input2 = { ...NEUTRAL, mx: 0.5 };
  const inputs: Input2[] = [
    NEUTRAL, { ...NEUTRAL, mode: null }, auto, auto, { ...NEUTRAL, mode: 'single' },
    { ...NEUTRAL, mode: null }, NEUTRAL, east,
  ];
  for (const input of inputs) {
    record2(log, world, input);
    step2(world, input);
  }
  auto.mode = 'burst';
  assert.equal(Object.hasOwn(NEUTRAL, 'mode'), false);
  assert.equal(log.end, inputs.length);
  assert.deepEqual(log.entries, [
    [2, { ...NEUTRAL, mode: 'auto' }],
    [4, { ...NEUTRAL, mode: 'single' }],
    [5, NEUTRAL],
    [7, east],
  ]);

  const applied: Input2['mode'][] = [];
  const move = SYSTEMS.find(({ name }) => name === 'move');
  assert.ok(move);
  const { run } = move;
  t.mock.method(move, 'run', (state: World2, input: Input2) => {
    applied.push(input.mode);
    return run(state, input);
  });

  const roundTrip: InputLog2 = JSON.parse(JSON.stringify(log));
  assert.deepEqual(playLog2(roundTrip, scenario), world);
  assert.deepEqual(applied, [undefined, undefined, 'auto', 'auto', 'single', undefined, undefined, undefined]);
});

test('replay: firing state survives a recorded run', async () => {
  const { record2, playLog2 } = await import('../../src/core2/replay.ts');
  const scenario = SCENARIOS.range();
  const world = createWorld2(scenario, 7);
  const { soldier } = world;
  const [foe, second] = world.foes;
  assert.ok(foe && second);
  const log: InputLog2 = { v: 1, scenario: scenario.id, seed: 7, end: 0, entries: [] };
  let shots = 0;
  for (let tick = 0; tick < 18; tick++) {
    const input: Input2 = {
      ...NEUTRAL, tap: foe.id, mode: tick < 12 ? 'single' : 'burst',
      holdFire: tick < 12, mx: tick === 17 ? 0.4 : 0,
    };
    record2(log, world, input);
    step2(world, input);
    shots += world.events.filter(({ type }) => type === 'shot').length;
  }

  const { aim, gun, tapped, vel } = soldier;
  assert.ok(aim && gun && tapped && vel);
  assert.ok(shots > 0 && gun.bloom > 0 && vel.x !== 0);
  assert.equal(gun.shotsFired, shots);
  assert.equal(gun.mode, 'burst');
  assert.equal(aim.target, foe.id);
  assert.equal(tapped.id, foe.id);
  assert.deepEqual(log.entries.map(([, { mode }]) => mode), ['single', 'burst', 'burst']);
  const replayed = playLog2(JSON.parse(JSON.stringify(log)), scenario);
  assert.equal(replayed.tick, 18);
  assert.deepEqual(replayed, world);
  const fingerprint = fingerprint2(world);
  assert.equal(fingerprint2(replayed), fingerprint);

  const changed = (name: string, patch: Partial<Soldier>) => {
    assert.notEqual(fingerprint2({ ...world, soldier: { ...soldier, ...patch } }), fingerprint, name);
  };
  for (const [name, patch] of [
    ['id', { id: 'ak' }], ['mode', { mode: 'single' }], ['bloom', { bloom: gun.bloom + 0.01 }],
    ['cooldown', { cooldown: gun.cooldown + 0.01 }], ['bloomIdleTicks', { bloomIdleTicks: 99 }],
    ['burstShots', { burstShots: 99 }], ['shotsFired', { shotsFired: shots + 1 }],
  ] as const) changed(`gun.${name}`, { gun: { ...gun, ...patch } });
  changed('gun removed', { gun: null });

  for (const [name, patch] of [
    ['target', { target: second.id }], ['settle', { settle: 1 }], ['settleTarget', { settleTarget: second.id }],
    ['settleWeapon', { settleWeapon: 'ak' }], ['settleTick', { settleTick: 0 }],
  ] as const) changed(`aim.${name}`, { aim: { ...aim, ...patch } });
  const sparseAim = { ...aim };
  delete sparseAim.settleTick;
  changed('omitted settle tick', { aim: sparseAim });
  changed('tapped removed', { tapped: null });
  changed('tapped.id', { tapped: { ...tapped, id: second.id } });
  changed('tapped.hiddenTicks', { tapped: { ...tapped, hiddenTicks: 1 } });
  changed('lastAimTap', { lastAimTap: null });
  changed('soldier.vel.x', { vel: { ...vel, x: 0 } });
  changed('soldier.vel.y', { vel: { ...vel, y: 0.000001 } });
  assert.notEqual(fingerprint2({ ...world, foes: [{ ...foe, vel: { x: 1, y: 2 } }, ...world.foes.slice(1)] }),
    fingerprint, 'foe velocity with the field initially omitted');

  const reversed = <T extends object>(object: T): T => Object.fromEntries(Object.entries(object).reverse()) as T;
  const reordered = { ...soldier, gun: reversed(gun), aim: reversed(aim), tapped: reversed(tapped), vel: reversed(vel) };
  assert.equal(fingerprint2({ ...world, soldier: reordered }), fingerprint);
  assert.ok(world.visible.length > 0);
  assert.equal(fingerprint2({ ...world, visible: [] }), fingerprint);
});

test('replay: swap changes keep sparse snapshots', async (t) => {
  const { record2, playLog2 } = await import('../../src/core2/replay.ts');
  const scenario = SCENARIOS.range();
  const world = createWorld2(scenario, 7);
  const log: InputLog2 = { v: 1, scenario: scenario.id, seed: 7, end: 0, entries: [] };
  const side: Input2 = { ...NEUTRAL, swap: 'side' };
  const single: Input2 = { ...NEUTRAL, mode: 'single' };
  const inputs: Input2[] = [
    NEUTRAL, { ...NEUTRAL, swap: null }, side, side,
    { ...side, ...single }, { ...single, swap: 'khukri' }, { ...single, swap: null }, single,
    { ...NEUTRAL, mode: null }, NEUTRAL,
  ];
  for (const input of inputs) {
    record2(log, world, input);
    step2(world, input);
  }
  side.swap = 'long0';
  assert.equal(log.end, inputs.length);
  assert.deepEqual(log.entries, [
    [2, { ...NEUTRAL, swap: 'side' }],
    [4, { ...single, swap: 'side' }],
    [5, { ...single, swap: 'khukri' }],
    [6, single],
    [8, NEUTRAL],
  ]);
  assert.equal(Object.hasOwn(NEUTRAL, 'swap'), false);

  const applied: [Input2['swap'], Input2['mode']][] = [];
  const move = SYSTEMS.find(({ name }) => name === 'move');
  assert.ok(move);
  const { run } = move;
  t.mock.method(move, 'run', (state: World2, input: Input2) => {
    applied.push([input.swap, input.mode]);
    return run(state, input);
  });
  const roundTrip: InputLog2 = JSON.parse(JSON.stringify(log));
  assert.deepEqual(playLog2(roundTrip, scenario), world);
  assert.deepEqual(applied, [
    [undefined, undefined], [undefined, undefined], ['side', undefined], ['side', undefined],
    ['side', 'single'], ['khukri', 'single'], [undefined, 'single'], [undefined, 'single'],
    [undefined, undefined], [undefined, undefined],
  ]);
  assert.deepEqual(roundTrip, log);
});

test('replay: reload presses and releases keep sparse snapshots', async (t) => {
  const { record2, playLog2 } = await import('../../src/core2/replay.ts');
  const scenario = SCENARIOS.range();
  const world = createWorld2(scenario, 7);
  const log: InputLog2 = { v: 1, scenario: scenario.id, seed: 7, end: 0, entries: [] };
  const press: Input2 = { ...NEUTRAL, reload: true };
  const release: Input2 = { ...NEUTRAL, reload: false };
  const inputs = [NEUTRAL, release, press, press, release, NEUTRAL, press, NEUTRAL];

  for (const input of inputs) {
    record2(log, world, input);
    step2(world, input);
  }
  press.reload = false;
  assert.equal(log.end, inputs.length);
  assert.deepEqual(log.entries, [
    [2, { ...NEUTRAL, reload: true }], [4, NEUTRAL],
    [6, { ...NEUTRAL, reload: true }], [7, NEUTRAL],
  ]);
  assert.equal(Object.hasOwn(NEUTRAL, 'reload'), false);

  const applied: Input2['reload'][] = [];
  const move = SYSTEMS.find(({ name }) => name === 'move');
  assert.ok(move);
  const { run } = move;
  t.mock.method(move, 'run', (state: World2, input: Input2) => {
    applied.push(input.reload);
    return run(state, input);
  });

  const roundTrip: InputLog2 = JSON.parse(JSON.stringify(log));
  assert.deepEqual(playLog2(roundTrip, scenario), world);
  assert.deepEqual(applied, [undefined, undefined, true, true, undefined, undefined, true, undefined]);
  assert.deepEqual(roundTrip, log);
});

test('replay: drop presses and releases keep sparse snapshots', async (t) => {
  const { record2, playLog2 } = await import('../../src/core2/replay.ts');
  const scenario = SCENARIOS.range();
  const world = createWorld2(scenario, 7);
  const log: InputLog2 = { v: 1, scenario: scenario.id, seed: 7, end: 0, entries: [] };
  const controls: Input2 = { ...NEUTRAL, mode: 'single', swap: 'side', reload: true };
  const press: Input2 = { ...controls, drop: true };
  const inputs: Input2[] = [
    NEUTRAL, { ...NEUTRAL, drop: false }, controls, press, press, { ...controls, drop: false }, controls,
    { ...press, reload: false }, { ...NEUTRAL, drop: true }, NEUTRAL,
  ];

  for (const input of inputs) {
    record2(log, world, input);
    step2(world, input);
  }
  press.drop = false;
  assert.equal(log.end, inputs.length);
  assert.deepEqual(log.entries, [
    [2, controls], [3, { ...controls, drop: true }], [5, controls],
    [7, { ...NEUTRAL, mode: 'single', swap: 'side', drop: true }], [8, { ...NEUTRAL, drop: true }], [9, NEUTRAL],
  ]);
  assert.equal(Object.hasOwn(NEUTRAL, 'drop'), false);

  const applied: Input2[] = [];
  const move = SYSTEMS.find(({ name }) => name === 'move');
  assert.ok(move);
  const { run } = move;
  t.mock.method(move, 'run', (state: World2, input: Input2) => {
    applied.push({ ...input });
    return run(state, input);
  });
  const roundTrip: InputLog2 = JSON.parse(JSON.stringify(log));
  assert.deepEqual(playLog2(roundTrip, scenario), world);
  assert.deepEqual(applied, [
    NEUTRAL, NEUTRAL, controls, { ...controls, drop: true }, { ...controls, drop: true }, controls, controls,
    { ...NEUTRAL, mode: 'single', swap: 'side', drop: true }, { ...NEUTRAL, drop: true }, NEUTRAL,
  ]);
  assert.deepEqual(roundTrip, log);
});

test('replay: take keeps the requested item id', async (t) => {
  const { record2, playLog2 } = await import('../../src/core2/replay.ts');
  const { TAKE_DISTANCE2 } = await import('../../src/core2/data/index.ts');
  assert.equal(TAKE_DISTANCE2, 2);
  const scenario = SCENARIOS.range();
  const [near, farther] = scenario.items;
  assert.ok(near && farther);
  const start = scenario.soldier;
  near.pos = { x: start.x + 1, y: start.y };
  farther.pos = { x: start.x + TAKE_DISTANCE2, y: start.y };
  const world = createWorld2(scenario, 7);
  assert.ok(near.pos.x < farther.pos.x);
  const log: InputLog2 = { v: 1, scenario: scenario.id, seed: 7, end: 0, entries: [] };
  const request: Input2 = { ...NEUTRAL, take: farther.id };
  const chooseNear: Input2 = { ...NEUTRAL, take: near.id };
  const inputs: Input2[] = [
    NEUTRAL, { ...NEUTRAL, take: null }, request, request, chooseNear,
    { ...chooseNear, mode: 'single' }, { ...NEUTRAL, mode: 'single', take: null },
    { ...NEUTRAL, mode: 'single' }, NEUTRAL,
  ];

  for (const input of inputs) {
    record2(log, world, input);
    step2(world, input);
  }
  request.take = near.id;
  assert.equal(log.end, inputs.length);
  assert.deepEqual(log.entries, [
    [2, { ...NEUTRAL, take: farther.id }], [4, chooseNear], [5, { ...chooseNear, mode: 'single' }],
    [6, { ...NEUTRAL, mode: 'single' }], [8, NEUTRAL],
  ]);
  assert.equal(Object.hasOwn(NEUTRAL, 'take'), false);

  const applied: [Input2['take'], Input2['mode']][] = [];
  const move = SYSTEMS.find(({ name }) => name === 'move');
  assert.ok(move);
  const { run } = move;
  t.mock.method(move, 'run', (state: World2, input: Input2) => {
    applied.push([input.take, input.mode]);
    return run(state, input);
  });

  const roundTrip: InputLog2 = JSON.parse(JSON.stringify(log));
  assert.deepEqual(playLog2(roundTrip, scenario), world);
  assert.deepEqual(applied, [
    [undefined, undefined], [undefined, undefined], [farther.id, undefined], [farther.id, undefined],
    [near.id, undefined], [near.id, 'single'], [undefined, 'single'], [undefined, 'single'], [undefined, undefined],
  ]);
  assert.deepEqual(roundTrip, log);
});

test('replay: swaps and reloads replay the same', async () => {
  const { record2, playLog2 } = await import('../../src/core2/replay.ts');
  const base = SCENARIOS.range();
  const [foe] = base.foes;
  assert.ok(foe);
  const scenario = { ...base, cover: [], foes: [foe] };
  const world = createWorld2(scenario, 7, { difficulty: 'commando', settings: { autoReload: true, autoSidearm: true } });
  const log: InputLog2 = { v: 1, scenario: scenario.id, seed: 7, end: 0, entries: [] };
  const tick = (controls: Partial<Input2> = {}) => {
    const input = { ...NEUTRAL, holdFire: true, ...controls };
    record2(log, world, input);
    step2(world, input);
  };
  const events = () => world.events.map(({ type }) => type);
  const { soldier } = world;

  tick({ mode: 'single' });
  for (let i = 1; i < 11; i++) tick();
  assert.equal(soldier.gun?.mode, 'single');
  tick({ holdFire: false });
  assert.ok(events().includes('shot'));
  assert.equal(soldier.gun?.mag, 19);

  tick({ reload: true });
  assert.deepEqual(events(), ['reload_start']);
  const reloading = structuredClone(world);
  for (let i = 1; i < 72; i++) tick();
  assert.deepEqual(events(), ['reload_done']);
  assert.equal(soldier.gun?.mag, 21);
  assert.equal(soldier.ammo?.['5.56'], 88);

  tick({ swap: 'side' });
  const swapping = structuredClone(world);
  assert.deepEqual(swapping.soldier.action, { k: 'swap', to: 'side', ticksLeft: 11 });
  for (let i = 1; i < 12; i++) tick();
  assert.equal(soldier.hand, 'side');
  assert.equal(soldier.stowed?.long0?.mag, 21);
  for (let i = 1; i < 6; i++) tick();
  tick({ holdFire: false });
  assert.ok(events().includes('shot'));
  assert.equal(soldier.gun?.mag, 12);

  const expectedId = world.nextId;
  tick({ drop: true });
  const dropped = world.items.at(-1);
  assert.ok(dropped?.gun);
  assert.equal(dropped.id, expectedId);
  assert.equal(dropped.gun.id, 'pistol');
  assert.equal(dropped.gun.mag, 12);
  assert.equal(soldier.hand, 'long0');
  const onGround = structuredClone(world);

  tick({ take: dropped.id });
  assert.equal(soldier.stowed?.side?.mag, 12);
  assert.ok(!world.items.some(({ id }) => id === dropped.id));
  assert.equal(world.tick, 104);
  assert.deepEqual(log.entries.flatMap(([at, input]) => {
    const action = input.mode ?? (input.reload ? 'reload' : input.swap ?? (input.drop ? 'drop' : input.take));
    return action == null ? [] : [[at, action]];
  }), [[0, 'single'], [12, 'reload'], [84, 'side'], [102, 'drop'], [103, expectedId]]);
  assert.deepEqual(log.options, { difficulty: 'commando', settings: { autoReload: true, autoSidearm: true } });
  assert.notEqual(log.options?.settings, world.settings);

  const roundTrip: InputLog2 = JSON.parse(JSON.stringify(log));
  const replayed = playLog2(roundTrip, scenario);
  assert.deepEqual(replayed, world);
  assert.equal(fingerprint2(replayed), fingerprint2(world));
  const changedSettings = structuredClone(world);
  changedSettings.settings.autoReload = false;
  assert.throws(() => record2(log, changedSettings, NEUTRAL), /world settings/);
  const prefix = { ...roundTrip, end: onGround.tick, entries: roundTrip.entries.filter(([at]) => at < onGround.tick) };
  assert.deepEqual(playLog2(prefix, scenario), onGround);

  const legacy = createWorld2(scenario, 7);
  const oldLog: InputLog2 = { v: 1, scenario: scenario.id, seed: 7, end: 0, entries: [] };
  record2(oldLog, legacy, NEUTRAL);
  step2(legacy, NEUTRAL);
  assert.deepEqual(oldLog, { v: 1, scenario: scenario.id, seed: 7, end: 1, entries: [] });
  assert.deepEqual(playLog2(JSON.parse(JSON.stringify(oldLog)), scenario), legacy);

  const change = (base: World2, label: string, mutate: (copy: World2) => void) => {
    const copy = structuredClone(base);
    mutate(copy);
    assert.notEqual(fingerprint2(copy), fingerprint2(base), label);
  };
  const oneLess = (gun: Soldier['gun']) => {
    assert.ok(gun && gun.mag !== undefined);
    gun.mag -= 1;
  };
  change(world, 'held magazine', (copy) => oneLess(copy.soldier.gun));
  change(world, 'stowed magazine', (copy) => oneLess(copy.soldier.stowed?.side));
  change(onGround, 'dropped magazine', (copy) => oneLess(copy.items.find(({ id }) => id === expectedId)?.gun));
  change(world, 'held slot', (copy) => { copy.soldier.hand = 'long1'; });
  change(world, 'reserve', (copy) => { copy.soldier.ammo!['5.56'] -= 1; });
  change(world, 'last take', (copy) => { delete copy.soldier.lastTake; });
  change(onGround, 'drop button', (copy) => { delete copy.soldier.dropHeld; });
  change(world, 'next item id', (copy) => { copy.nextId += 1; });
  change(world, 'auto reload', (copy) => { copy.settings.autoReload = false; });
  change(world, 'auto sidearm', (copy) => { copy.settings.autoSidearm = false; });
  change(world, 'difficulty', (copy) => { copy.difficulty = 'jawan'; });

  for (const [state, action] of [[reloading, 'reload'], [swapping, 'swap']] as const) {
    change(state, `${action} countdown`, (copy) => {
      const { action: current } = copy.soldier;
      assert.ok(typeof current === 'object' && current.k === action);
      current.ticksLeft -= 1;
    });
  }
  change(reloading, 'reload stage', (copy) => {
    const { action } = copy.soldier;
    assert.ok(typeof action === 'object' && action.k === 'reload');
    action.stage = 'mid';
  });
  change(swapping, 'swap destination', (copy) => {
    const { action } = copy.soldier;
    assert.ok(typeof action === 'object' && action.k === 'swap');
    action.to = 'khukri';
  });

  const reordered = structuredClone(reloading);
  assert.ok(reordered.soldier.ammo);
  reordered.soldier.ammo = Object.fromEntries(Object.entries(reordered.soldier.ammo).reverse()) as
    NonNullable<Soldier['ammo']>;
  reordered.soldier.action = { ticksLeft: 71, stage: 'start', k: 'reload' };
  reordered.settings = { autoSidearm: true, autoReload: true };
  assert.equal(fingerprint2(reordered), fingerprint2(reloading));
});

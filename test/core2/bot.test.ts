import assert from 'node:assert/strict';
import { test } from 'node:test';
import type { Bot2 } from '../../src/core2/bot2.ts';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import { step2 } from '../../src/core2/step.ts';
import type { Input2, World2 } from '../../src/core2/types.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('bot: do-nothing returns a neutral input', async () => {
  const { NEUTRAL, idleBot, botByName, fightBot } = await import('../../src/core2/bot2.ts');
  const world = createWorld2(SCENARIOS.range(), 7);
  const before = structuredClone(world);
  const neutral = { mx: 0, my: 0, sprint: false, stance: null, holdFire: false, tap: null };
  const first = idleBot(world);
  const second = idleBot(world);

  assert.deepEqual(NEUTRAL, neutral);
  assert.deepEqual(first, neutral);
  assert.deepEqual(second, neutral);
  assert.notEqual(first, NEUTRAL);
  assert.notEqual(first, second);
  assert.ok(Object.isFrozen(NEUTRAL));

  Object.assign(first, { mx: 1, my: -1, sprint: true, stance: 'crouch', holdFire: true, tap: 5 });
  assert.deepEqual(second, neutral);
  assert.deepEqual(idleBot(world), neutral);
  assert.equal(botByName('idle'), idleBot);
  assert.equal(botByName('main'), fightBot);
  for (const name of ['', 'unknown', 'constructor', 'toString', '__proto__']) {
    assert.equal(botByName(name), null);
  }
  assert.deepEqual(world, before);
});

test('bot: a script holds input until the next entry', async () => {
  const { scriptBot } = await import('../../src/core2/bot2.ts');
  const world = createWorld2(SCENARIOS.range(), 7);
  const neutral: Input2 = { mx: 0, my: 0, sprint: false, stance: null, holdFire: false, tap: null };
  const east = { mx: 1, holdFire: true };
  const south = { my: 1 };
  const entries: [number, Partial<Input2>][] = [[30, { my: -1 }], [0, east], [30, south]];
  const before = structuredClone(entries);
  const bot = scriptBot(entries);
  assert.deepEqual(entries, before);
  entries.length = 0;
  east.mx = -1;
  south.my = -1;

  assert.deepEqual(bot(world), { ...neutral, mx: 1, holdFire: true });
  world.tick = 29;
  assert.deepEqual(bot(world), { ...neutral, mx: 1, holdFire: true });
  world.tick = 30;
  const first = bot(world);
  assert.deepEqual(first, { ...neutral, my: 1 });
  first.my = -1;
  assert.deepEqual(bot(world), { ...neutral, my: 1 });
  world.tick = 120;
  assert.deepEqual(bot(world), { ...neutral, my: 1 });
  world.tick = 29;
  assert.deepEqual(bot(world), { ...neutral, mx: 1, holdFire: true });

  const idle = scriptBot([]);
  assert.deepEqual(idle(world), neutral);
  assert.notEqual(idle(world), idle(world));
  const late = scriptBot([[30, { mx: -1 }]]);
  assert.deepEqual(late(world), neutral);
  world.tick = 30;
  assert.deepEqual(late(world), { ...neutral, mx: -1 });
  world.tick = 7;
  assert.deepEqual(late(world), neutral);
});

test('bot: random bot is seeded and keeps the world valid', async () => {
  const { randomBot } = await import('../../src/core2/bot2.ts');
  const { worldProblem } = await import('../../src/core2/run.ts');
  const world = createWorld2(SCENARIOS.range(), 7);
  const bot = randomBot(8);
  const repeat = randomBot(8);
  assert.notDeepEqual(randomBot(9)(world), bot(world));
  const controls: Input2[] = [];

  for (let tick = 0; tick < 900; tick++) {
    const rng = { ...world.rng };
    const input = bot(world);
    assert.deepEqual(input, repeat(world));
    assert.deepEqual(bot(world), input);
    assert.deepEqual(world.rng, rng);
    assert.ok(input.tap === null || world.foes.some(({ id }) => id === input.tap));
    if (tick % 30 !== 0) assert.deepEqual(input, controls.at(-1));
    controls.push(input);
    step2(world, input);
    assert.equal(worldProblem(world), null);
  }
  assert.equal(world.tick, 900);
  assert.equal(world.status, 'playing');
  for (const field of ['mx', 'my', 'sprint', 'stance', 'holdFire', 'tap'] as const) {
    assert.ok(new Set(controls.map((input) => input[field])).size >= 2, field);
  }

  const [foe] = world.foes;
  const [cover] = world.cover;
  const [item] = world.items;
  assert.ok(foe && cover && item);
  const zone: World2['zones'][number] = { shape: { kind: 'circle', x: 10, y: 10, r: 2 }, surface: 'ground', ground: 0 };
  const civilian = { id: 100, pos: { x: 2, y: 2 } };
  const objective = { k: 'reach' as const, pos: { x: 20, y: 20 }, r: 2 };
  const patrol = { ...foe, routine: { k: 'patrol' as const, points: [{ x: 10, y: 4 }] } };
  const loaded = { ...world, foes: [patrol], zones: [zone], civilians: [civilian], objectives: [objective] };
  const before = structuredClone(loaded);
  assert.equal(worldProblem(loaded), null);
  assert.deepEqual(loaded, before);

  const invalid: [World2, RegExp][] = [
    [{ ...loaded, seed: NaN }, /non-finite/],
    [{ ...loaded, foes: [{ ...patrol, facing: Infinity }] }, /non-finite/],
    [{ ...loaded, zones: [{ ...zone, ground: -Infinity }] }, /non-finite/],
    [{ ...loaded, size: { ...loaded.size, w: 0 } }, /dimensions/],
    [{ ...loaded, soldier: { ...loaded.soldier, hp: -1 } }, /negative hp/],
    [{ ...loaded, foes: [{ ...patrol, hp: -1 }] }, /negative hp/],
    [{ ...loaded, cover: [{ ...cover, hp: -1 }] }, /negative hp/],
    [{ ...loaded, items: [{ ...item, count: -1 }] }, /negative count/],
    [{ ...loaded, soldier: { ...loaded.soldier, pos: { x: -1, y: 0 } } }, /outside the map/],
    [{ ...loaded, foes: [{ ...patrol, pos: { x: -1, y: 0 } }] }, /outside the map/],
    [{ ...loaded, items: [{ ...item, pos: { x: -1, y: 0 } }] }, /outside the map/],
    [{ ...loaded, civilians: [{ ...civilian, pos: { x: -1, y: 0 } }] }, /outside the map/],
    [{ ...loaded, foes: [{ ...patrol, routine: { k: 'patrol', points: [{ x: -1, y: 0 }] } }] }, /patrol.*outside/],
    [{ ...loaded, cover: [{ ...cover, shape: { kind: 'box', x: 59, y: 10, w: 2, h: 2 } }] }, /Cover/],
    [{ ...loaded, zones: [{ ...zone, shape: { kind: 'circle', x: 1, y: 10, r: 2 } }] }, /Zone/],
    [{ ...loaded, objectives: [{ ...objective, pos: { x: 10, y: 119 } }] }, /Objective/],
  ];
  for (const [broken, problem] of invalid) {
    const original = structuredClone(broken);
    assert.match(worldProblem(broken) ?? '', problem);
    assert.deepEqual(broken, original);
  }
});

test('bot: figure of eight comes back to the start', async () => {
  const { NEUTRAL, botByName, figureEightBot } = await import('../../src/core2/bot2.ts');
  const scenario = { ...SCENARIOS.range(), cover: [], items: [], foes: [] };
  const start = { x: 29, y: 53 };
  function trace(bot: Bot2) {
    const world = createWorld2(scenario, 7);
    world.soldier.pos = { ...start };
    const path = [{ ...start }];
    for (let tick = 0; tick < 900; tick++) {
      const input = bot(world);
      assert.deepEqual(bot(world), input);
      step2(world, input);
      if (input.mx === 0 && input.my === 0) {
        assert.deepEqual(input, NEUTRAL);
        assert.equal(world.soldier.gait, 'still');
        return path;
      }
      assert.equal(world.soldier.gait, 'run');
      path.push({ ...world.soldier.pos });
    }
    assert.fail('Figure eight did not finish');
  }

  const bot = figureEightBot();
  const path = trace(bot);
  assert.deepEqual(trace(bot), path);
  const registered = botByName('figure8');
  assert.ok(registered);
  assert.deepEqual(trace(registered), path);

  const far = path.findIndex(({ x }) => Math.abs(x - start.x) > 15);
  const firstFarPoint = path[far];
  assert.ok(firstFarPoint);
  const firstSide = Math.sign(firstFarPoint.x - start.x);
  assert.ok(path.some(({ x }) => (start.x - x) * firstSide > 15));
  const crossover = path.findIndex(({ x }, i) => i > far && Math.sign(x - start.x) === -firstSide);
  const centrePoint = path[crossover];
  const end = path.at(-1);
  assert.ok(centrePoint && end);
  assert.ok(Math.hypot(centrePoint.x - start.x, centrePoint.y - start.y) < 1);
  assert.ok(Math.hypot(end.x - start.x, end.y - start.y) < 1);

  const turns = [path.slice(0, crossover + 1), path.slice(crossover)].map((loop, i) => {
    const centerX = start.x + 8 * firstSide * (i === 0 ? 1 : -1);
    let previous = loop[0];
    assert.ok(previous);
    let distance = 0;
    let turning = 0;
    for (const point of loop) {
      const x = point.x - centerX;
      const y = point.y - start.y;
      const prevX = previous.x - centerX;
      const prevY = previous.y - start.y;
      assert.ok(Math.abs(Math.hypot(x, y) - 8) < 0.5);
      distance += Math.hypot(x - prevX, y - prevY);
      turning += Math.atan2(prevX * y - prevY * x, prevX * x + prevY * y);
      previous = point;
    }
    assert.ok(Math.abs(distance - 16 * Math.PI) < 2);
    assert.ok(Math.abs(Math.abs(turning) - 2 * Math.PI) < 0.15);
    return Math.sign(turning);
  });
  assert.notEqual(turns[0], turns[1]);
});

test('bot: hides where no foe can see', async () => {
  const { botByName, NEUTRAL } = await import('../../src/core2/bot2.ts');
  const { canSee } = await import('../../src/core2/vision.ts');
  const bot = botByName('hide');
  assert.ok(bot);
  const noCover = createWorld2({ ...SCENARIOS.range(), cover: [] }, 7);
  assert.deepEqual(bot(noCover), { ...NEUTRAL, holdFire: true });

  const scenarios = [
    {
      cover: [{ kind: 'boulder', shape: { kind: 'circle', x: 22, y: 20, r: 2 } }],
      soldier: { x: 27, y: 20 },
      targetX: 19,
      stance: 'stand',
    },
    {
      // Put the farther option first. Both low walls have a clear route to shelter.
      cover: [
        { kind: 'stone_wall_low', shape: { kind: 'box', x: 25, y: 17, w: 1, h: 6 } },
        { kind: 'stone_wall_low', shape: { kind: 'box', x: 22, y: 17, w: 1, h: 6 } },
      ],
      soldier: { x: 18, y: 20 },
      targetX: 21,
      stance: 'crouch',
    },
  ] as const;

  for (const { cover, soldier, targetX, stance } of scenarios) {
    const world = createWorld2({
      id: 'hide-test', size: { w: 60, h: 50 }, soldier,
      cover: cover.map(({ kind, shape }) => ({ kind, shape })),
      foes: [18, 22].map((y, index) => ({
        id: index + 1, kind: 'bandookchi', pos: { x: 37, y }, routine: { k: 'stand' },
      })),
      items: [], objectives: [],
    }, 7);
    for (const foe of world.foes) {
      foe.facing = Math.atan2(soldier.y - foe.pos.y, soldier.x - foe.pos.x);
    }
    const watchers = () => world.foes.filter((foe) => canSee(world, foe, world.soldier)).length;
    assert.equal(watchers(), 2);
    if (stance === 'crouch') {
      const farther = { ...world.soldier, pos: { x: 24, y: 20 }, stance };
      assert.equal(world.foes.filter((foe) => canSee(world, foe, farther)).length, 0);
    }

    const health = world.foes.map(({ hp }) => hp);
    assert.ok(health.every((hp) => hp > 0));
    let flanked = false;
    for (let tick = 0; tick < 300; tick++) {
      const input: Input2 = bot(world);
      assert.equal(input.sprint, false);
      assert.equal(input.holdFire, true);
      step2(world, input);
      assert.equal(world.events.some(({ type }) => type === 'shot'), false);
      assert.deepEqual(world.foes.map(({ hp }) => hp), health);
      assert.equal(world.soldier.coverBumped, false);
      if (stance === 'stand' && Math.abs(world.soldier.pos.y - 20) > 2) flanked = true;
      if (tick >= 270) {
        assert.equal(watchers(), 0);
        assert.equal(world.soldier.gait, 'still');
      }
    }

    assert.equal(world.tick, 300);
    assert.equal(world.soldier.gun?.shotsFired ?? 0, 0);
    assert.deepEqual(world.foes.map(({ id }) => id), [1, 2]);
    assert.ok(world.foes.every(({ hp }) => hp > 0));
    assert.ok(Math.abs(world.soldier.pos.x - targetX) < 0.1);
    assert.ok(Math.abs(world.soldier.pos.y - 20) < 0.1);
    assert.equal(world.soldier.stance, stance);
    if (stance === 'stand') assert.ok(flanked);
    else assert.equal(world.foes.filter((foe) => canSee(world, foe, { ...world.soldier, stance: 'stand' })).length, 2);
  }
});

test('bot: clears the range', async () => {
  const { fightBot, botByName } = await import('../../src/core2/bot2.ts');
  const { DT2, STICK2 } = await import('../../src/core2/data/index.ts');
  const { worldProblem } = await import('../../src/core2/run.ts');
  const fight = botByName('fight');
  const main = botByName('main');
  assert.ok(fight && main);
  assert.equal(fight, fightBot);
  assert.equal(main, fight);

  const threat = createWorld2(SCENARIOS.range(), 7);
  const [near, , far] = threat.foes;
  assert.ok(near && far);
  assert.equal(fight(threat).tap, near.id);
  far.aiming = true;
  const before = structuredClone(threat);
  const approach = fight(threat);
  assert.deepEqual(threat, before);
  assert.equal(approach.tap, far.id);
  assert.equal(approach.sprint, false);
  const push = Math.hypot(approach.mx, approach.my);
  assert.ok(push >= STICK2.walk && push < STICK2.run);
  step2(threat, approach);
  assert.equal(threat.soldier.aim?.target, far.id);
  assert.equal(threat.soldier.gait, 'walk');
  assert.ok(threat.soldier.pos.y < before.soldier.pos.y);

  for (const [seed, bot] of [[1, main], [7, fight], [19, fight]] as const) {
    const world = createWorld2(SCENARIOS.range(), seed);
    const foes = world.foes.map(({ id }) => id);
    assert.deepEqual(foes, [5, 6, 7]);
    const shots = new Set<number>();
    const kills = new Set<number>();
    const limit = Math.round(60 / DT2);
    let walked = false;
    while (world.status === 'playing' && world.tick < limit && kills.size < foes.length) {
      const previousTick = world.tick;
      step2(world, bot(world));
      assert.equal(world.tick, previousTick + 1);
      assert.equal(worldProblem(world), null);
      walked ||= world.soldier.gait === 'walk';
      for (const event of world.events) {
        if (event.type === 'shot') shots.add(event.target);
        if (event.type === 'kill') kills.add(event.target);
      }
    }
    assert.ok(walked, `seed ${seed} never closed the distance`);
    assert.ok(world.tick > 0 && world.tick < limit, `seed ${seed} did not clear in time`);
    assert.ok(world.soldier.hp > 0);
    assert.deepEqual([...shots].sort((a, b) => a - b), foes);
    assert.deepEqual([...kills].sort((a, b) => a - b), foes);
    assert.deepEqual(world.foes.map(({ hp }) => hp), [0, 0, 0]);
  }
});

test('bot: keeps firing past one magazine', async () => {
  const { fightBot, idleBot } = await import('../../src/core2/bot2.ts');
  const { selectSlot } = await import('../../src/core2/slots.ts');
  const { DT2 } = await import('../../src/core2/data/index.ts');
  const { worldProblem } = await import('../../src/core2/run.ts');
  const scenario = SCENARIOS.range();
  const noAssist = { settings: { autoReload: false, autoSidearm: false } };
  const world = createWorld2(scenario, 7, noAssist);
  const { gun } = world.soldier;
  assert.ok(gun);
  gun.mag = 3;
  const limit = Math.round(60 / DT2);
  const firstTargetIds = world.foes.map(({ id }) => id);
  assert.deepEqual(firstTargetIds, [5, 6, 7]);
  let shots = 0, requests = 0;
  const dryTicks: number[] = [];
  const reloads: number[] = [];
  const reloadStarts: number[] = [];
  const kills = new Set<number>();

  while (world.tick < limit && kills.size < firstTargetIds.length) {
    const input = fightBot(world);
    if (input.reload) {
      assert.equal(gun.mag, 0);
      assert.equal(world.soldier.action ?? 'none', 'none');
      requests++;
    }
    assert.equal(input.swap ?? null, null);
    step2(world, input);
    assert.equal(worldProblem(world), null);
    for (const event of world.events) {
      if (event.type === 'shot') {
        assert.equal(event.weapon, 'insas');
        shots++;
      } else if (event.type === 'dry') {
        assert.equal(event.weapon, 'insas');
        if (dryTicks.length === 0) assert.equal(shots, 3);
        dryTicks.push(world.tick);
      } else if (event.type === 'reload_start') {
        assert.equal(event.weapon, 'insas');
        assert.equal(input.reload, true);
        reloadStarts.push(world.tick);
      } else if (event.type === 'reload_done') {
        assert.equal(event.weapon, 'insas');
        reloads.push(world.tick);
      } else if (event.type === 'kill') {
        kills.add(event.target);
      }
    }
  }
  assert.ok(world.tick < limit);
  assert.deepEqual([...kills].sort((a, b) => a - b), firstTargetIds);
  assert.deepEqual(world.foes.map(({ hp }) => hp), [0, 0, 0]);
  assert.ok(shots > 3 && reloads.length > 0);
  assert.ok(dryTicks[0] && reloadStarts[0]);
  assert.equal(reloadStarts[0], dryTicks[0] + 1);
  assert.equal(reloads[0], reloadStarts[0] + 71);
  assert.equal(requests, reloadStarts.length);
  assert.equal(reloads.length, reloadStarts.length);

  const [first] = scenario.foes;
  assert.ok(first);
  const close = { ...scenario, cover: [], foes: [{ ...first, pos: { x: 30, y: 105 } }] };
  for (const loaded of [13, 0]) {
    const rescue = createWorld2(close, 7, noAssist);
    const { soldier } = rescue;
    const { gun: rifle, ammo, stowed } = soldier;
    assert.ok(rifle && ammo && stowed?.side);
    const pistol = stowed.side;
    rifle.mag = 1;
    pistol.mag = loaded;
    ammo['5.56'] = 0;
    ammo['9mm'] = loaded === 0 ? 13 : 0;
    let dry = 0, swaps = 0, rifleShots = 0, pistolShots = 0, pistolReloads = 0;
    while (rescue.tick < limit && rescue.foes.some(({ hp }) => hp > 0)) {
      const input = fightBot(rescue);
      if (input.swap) {
        assert.equal(input.swap, 'side');
        assert.equal(rifle.mag, 0);
        assert.equal(dry, 1);
        swaps++;
      }
      step2(rescue, input);
      for (const event of rescue.events) {
        if (event.type === 'dry' && event.weapon === 'insas') dry++;
        if (event.type === 'shot') {
          if (event.weapon === 'insas') rifleShots++;
          if (event.weapon === 'pistol') pistolShots++;
        }
        if (event.type === 'reload_done') {
          assert.equal(event.weapon, 'pistol');
          pistolReloads++;
        }
        if (event.type === 'kill') assert.equal(event.weapon, 'pistol');
      }
    }
    assert.ok(pistolShots > 0);
    assert.equal(rifleShots, 1);
    assert.equal(swaps, 1);
    assert.equal(pistolReloads, loaded === 0 ? 1 : 0);
    assert.equal(soldier.hand, 'side');
    assert.equal(soldier.gun, pistol);
    assert.equal(rifle.mag, 0);
    assert.deepEqual(rescue.foes.map(({ hp }) => hp), [0]);
  }

  const auto = createWorld2(close, 7);
  assert.ok(auto.soldier.gun);
  auto.soldier.gun.mag = 0;
  const automatic = fightBot(auto);
  assert.equal(automatic.reload, undefined);
  assert.equal(automatic.swap, undefined);
  assert.equal(idleBot(auto).reload, undefined);
  assert.equal(idleBot(auto).swap, undefined);
  step2(auto, automatic);
  assert.deepEqual(auto.events, [{ type: 'reload_start', weapon: 'insas' }]);

  const empty = createWorld2(close, 7, noAssist);
  const { soldier } = empty;
  assert.ok(soldier.gun && soldier.ammo && soldier.stowed?.side);
  soldier.gun.mag = 0;
  soldier.stowed.side.mag = 0;
  soldier.ammo['5.56'] = 0;
  soldier.ammo['9mm'] = 0;
  assert.equal(fightBot(empty).swap, undefined);
  assert.equal(fightBot(empty).reload, undefined);
  soldier.gun.mag = 3;
  assert.equal(selectSlot(soldier, 'side'), true);
  for (let tick = 0; tick < 12; tick++) {
    const input = fightBot(empty);
    assert.equal(input.swap, undefined);
    assert.equal(input.reload, undefined);
    step2(empty, input);
    assert.deepEqual(empty.events, []);
  }
  assert.equal(soldier.hand, 'side');
  assert.equal(soldier.stowed.long0?.mag, 3);
});

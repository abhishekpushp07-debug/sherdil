import assert from 'node:assert/strict';
import { test } from 'node:test';
import { NEUTRAL } from '../../src/core2/bot2.ts';
import type { InputLog2 } from '../../src/core2/replay.ts';
import { range } from '../../src/core2/scenarios/range.ts';
import { step2 } from '../../src/core2/step.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('fire: busy hands cannot fire', async () => {
  const { canFire } = await import('../../src/core2/fire.ts');
  const scenario = range();
  const world = createWorld2(scenario, 7);
  const { soldier } = world;
  const other = createWorld2(scenario, 7).soldier;
  const defaultGun = { id: 'insas', mode: 'burst', bloom: 0, cooldown: 0, mag: 20 };
  const defaultAim = { target: null, settle: 0 };
  assert.deepEqual(soldier.gun, defaultGun);
  assert.deepEqual(soldier.aim, defaultAim);
  assert.notEqual(soldier.gun, other.gun);
  assert.notEqual(soldier.aim, other.aim);
  assert.equal(canFire(soldier), true);

  step2(world, { ...NEUTRAL, mx: 1, sprint: true });
  assert.equal(soldier.gait, 'sprint');
  assert.equal(canFire(soldier), false);
  step2(world, NEUTRAL);
  assert.equal(soldier.gait, 'still');
  assert.equal(canFire(soldier), true);
  step2(world, { ...NEUTRAL, stance: 'crouch' });
  assert.equal(soldier.gait, 'still');
  assert.equal(soldier.change?.to, 'crouch');
  assert.equal(canFire(soldier), false);
  step2(world, { ...NEUTRAL, stance: 'stand' });
  assert.equal(soldier.change, null);
  assert.equal(canFire(soldier), true);

  for (const action of ['roll', 'climb', 'none'] as const) {
    soldier.action = action;
    assert.equal(canFire(soldier), action === 'none', action);
  }

  assert.ok(soldier.gun && soldier.aim);
  soldier.gun.bloom = 0.25;
  soldier.gun.mag = 19;
  soldier.aim.settle = 1;
  assert.deepEqual(other.gun, defaultGun);
  assert.deepEqual(other.aim, defaultAim);
  soldier.gun = null;
  assert.equal(canFire(soldier), false);
  delete soldier.gun;
  assert.equal(canFire(soldier), false);
});

test('fire: bloom grows while firing and recovers after', async () => {
  const { shoot, recover } = await import('../../src/core2/fire.ts');
  const base = createWorld2(range(), 7).soldier.gun!;
  const ak = { ...base, id: 'ak' as const, cooldown: 2 };
  const close = (actual: number, expected: number) => assert.ok(Math.abs(actual - expected) < 1e-12);
  for (let tick = 0; tick <= 27; tick++) {
    if (tick > 0) recover(ak);
    if (tick % 3 === 0) shoot(ak);
    close(ak.bloom, (1 + Math.floor(tick / 3)) * 0.045);
  }
  close(ak.bloom, 0.45);
  for (let idle = 1; idle <= 30; idle++) {
    recover(ak);
    close(ak.bloom, Math.max(0, 0.45 - Math.max(0, idle - 4) * 0.03));
  }
  assert.equal(ak.bloom, 0);
  assert.equal(ak.cooldown, 2);

  for (let i = 0; i < 20; i++) shoot(ak);
  assert.equal(ak.bloom, 0.6);
  for (let i = 0; i < 4; i++) recover(ak);
  shoot(ak); // A shot at the cap still restarts the delay.
  for (let i = 0; i < 4; i++) recover(ak);
  assert.equal(ak.bloom, 0.6);
  recover(ak);
  close(ak.bloom, 0.57);

  const pistol = { ...base, id: 'pistol' as const };
  shoot(pistol);
  for (let i = 0; i < 8; i++) recover(pistol);
  assert.equal(pistol.bloom, 0.05);
  recover(pistol);
  close(pistol.bloom, 0.01);
  recover(pistol);
  assert.equal(pistol.bloom, 0);

  for (const id of ['khukri', 'ubgl', 'rocket'] as const) {
    const gun = { ...base, id };
    shoot(gun);
    recover(gun);
    assert.deepEqual(gun, { ...base, id });
  }
});

test('fire: settle delays the first shot', async () => {
  const { ready, updateSettle } = await import('../../src/core2/fire.ts');
  const world = createWorld2(range(), 7);
  const { soldier } = world;
  const { aim } = soldier;
  const [first, second] = world.foes;
  assert.ok(aim && first && second);

  const tick = (expected: boolean) => {
    updateSettle(world);
    const remaining = aim.settle;
    assert.equal(ready(world), expected);
    assert.equal(ready(world), expected);
    assert.equal(aim.settle, remaining);
    updateSettle(world);
    assert.equal(aim.settle, remaining);
    world.tick += 1;
  };
  const expectReadyAfter = (steps: number) => {
    assert.equal(ready(world), false);
    const startTick = world.tick;
    for (let step = 1; step <= steps; step++) tick(step === steps);
    assert.equal(ready(world), true);
    assert.equal(world.tick - startTick, steps);
  };

  assert.equal(ready(world), false);
  aim.target = first.id;
  expectReadyAfter(11);
  aim.target = second.id;
  tick(false);
  tick(false);
  aim.target = first.id;
  expectReadyAfter(11);

  aim.target = null;
  tick(false);
  assert.equal(aim.settle, 0);
  aim.target = first.id;
  expectReadyAfter(11);

  soldier.gun = { id: 'pistol', mode: 'single', bloom: 0, cooldown: 0 };
  expectReadyAfter(6);

  soldier.action = 'roll';
  tick(false);
  tick(false);
  assert.equal(aim.settle, 6);
  soldier.action = 'none';
  expectReadyAfter(6);

  soldier.gun = null;
  tick(false);
  assert.equal(aim.settle, 0);
  soldier.gun = { id: 'pistol', mode: 'single', bloom: 0, cooldown: 0 };
  expectReadyAfter(6);
});

test('fire: modes differ in rounds and bloom', async () => {
  const { cadence } = await import('../../src/core2/fire.ts');
  const { WEAPONS2 } = await import('../../src/core2/data/weapons.ts');
  const base = createWorld2(range(), 7).soldier.gun!;
  type Gun = typeof base;
  function run(gun: Gun, ticks: number) {
    const fired: number[] = [];
    for (let tick = 0; tick < ticks; tick++) {
      const count = cadence(gun, true);
      for (let i = 0; i < count; i++) fired.push(tick);
    }
    assert.equal(gun.shotsFired, fired.length);
    return fired;
  }

  const single: Gun = { ...base, id: 'ak', mode: 'single' };
  const burst: Gun = { ...base, id: 'ak', mode: 'burst' };
  const auto: Gun = { ...base, id: 'ak', mode: 'auto' };
  assert.deepEqual(run(single, 90), [0, 12, 24, 36, 48, 60, 72, 84]);
  assert.deepEqual(run(burst, 90), [0, 3, 6, 18, 21, 24, 36, 39, 42, 54, 57, 60, 72, 75, 78]);
  assert.deepEqual(run(auto, 90), Array.from({ length: 30 }, (_, i) => 3 * i));
  // The last burst ends six ticks earlier than the last single shot.
  assert.ok(Math.abs(single.bloom - 0.015) < 1e-12);
  assert.equal(burst.bloom, 0);
  assert.equal(auto.bloom, 0.6);

  for (const id of ['lmg', 'smg'] as const) {
    const ticks = run({ ...base, id, mode: 'auto' }, 1800);
    const { rpm } = WEAPONS2[id];
    assert.equal(ticks.length, rpm);
    for (const [n, tick] of ticks.entries()) assert.equal(tick, Math.floor(n * 1800 / rpm));
  }

  const paused: Gun = { ...base, id: 'ak', mode: 'auto' };
  assert.equal(cadence(paused, true), 1);
  assert.equal(cadence(paused, false), 0);
  assert.equal(cadence(paused, true), 0); // Releasing cannot shorten the interval.
  assert.equal(cadence(paused, true), 1);
  for (let i = 0; i < 4; i++) cadence(paused, false);
  assert.equal(paused.bloom, 0.09);
  cadence(paused, false);
  assert.equal(paused.bloom, 0.06);
  for (let i = 0; i < 120; i++) cadence(paused, false);
  assert.equal(paused.cooldown, 0);
  assert.equal(cadence(paused, true), 1);
  assert.equal(paused.shotsFired, 3);

  const overdue: Gun = { ...base, id: 'smg', mode: 'auto', cooldown: -0.05 };
  assert.equal(cadence(overdue, true), 2);
  assert.equal(overdue.shotsFired, 2);
  assert.ok(Math.abs(overdue.bloom - 0.07) < 1e-12);
  for (const id of ['khukri', 'ubgl', 'rocket'] as const) {
    const gun: Gun = { ...base, id, mode: 'single' };
    assert.equal(cadence(gun, true), 0);
    assert.equal(gun.cooldown, 0);
    assert.equal(gun.bloom, 0);
  }
});

test('fire: the mode changes only to a listed one', async () => {
  const { setFireMode } = await import('../../src/core2/fire.ts');
  const { record2, playLog2 } = await import('../../src/core2/replay.ts');
  const scenario = range();
  const world = createWorld2(scenario, 7);
  const { soldier } = world;
  const safe = { ...NEUTRAL, holdFire: true };
  const auto = { ...safe, mode: 'auto' } as const;
  const single = { ...safe, mode: 'single' } as const;
  const burst = { ...safe, mode: 'burst' } as const;
  const neutral = { ...safe, mode: null };

  const insas = soldier.gun;
  assert.ok(insas);
  insas.burstShots = 2;
  insas.cooldown = 0.2;
  const before = { ...insas };
  for (const input of [auto, neutral, safe, burst]) {
    setFireMode(world, input);
    assert.deepEqual(insas, before);
  }

  const ak = { ...insas, id: 'ak' as const };
  soldier.gun = ak;
  step2(world, auto);
  assert.equal(soldier.gun.mode, 'auto');
  assert.equal(soldier.gun.cooldown, 0);
  assert.equal(soldier.gun.burstShots, 0);
  soldier.gun.cooldown = 0.3;
  step2(world, single);
  assert.equal(soldier.gun.mode, 'single');
  assert.equal(soldier.gun.cooldown, 0);
  step2(world, burst);
  assert.equal(soldier.gun.mode, 'burst');
  assert.equal(soldier.gun.shotsFired ?? 0, 0);

  soldier.gun = null;
  step2(world, auto);
  assert.equal(soldier.gun, null);

  const recorded = createWorld2(scenario, 7);
  const log: InputLog2 = { v: 1, scenario: scenario.id, seed: 7, end: 0, entries: [] };
  for (const [input, mode] of [
    [auto, 'burst'], [single, 'single'], [single, 'single'], [neutral, 'single'], [burst, 'burst'],
  ] as const) {
    record2(log, recorded, input);
    step2(recorded, input);
    assert.equal(recorded.soldier.gun?.mode, mode);
  }
  assert.equal(recorded.soldier.gun?.shotsFired ?? 0, 0);
  assert.deepEqual(log.entries, [[0, auto], [1, single], [3, safe], [4, burst]]);
  assert.deepEqual(playLog2(JSON.parse(JSON.stringify(log)), scenario), recorded);
});

test('fire: auto fire waits for the threshold', async () => {
  const { runGun } = await import('../../src/core2/fire.ts');
  const { hitChance } = await import('../../src/core2/aim.ts');
  const { WEAPONS2 } = await import('../../src/core2/data/weapons.ts');
  const lane = (metres: number) => {
    const scenario = range();
    const first = { ...scenario.foes[0]!, pos: { x: 30, y: 110 - metres } };
    return createWorld2({ ...scenario, cover: [], foes: [first] }, 7);
  };
  const shots = (world: ReturnType<typeof lane>) => world.events.filter(e => e.type === 'shot');
  const safe = { ...NEUTRAL, holdFire: true };

  for (const [id, first] of [['insas', 11], ['pistol', 6]] as const) {
    const world = lane(10);
    const { soldier } = world;
    const target = world.foes[0]!;
    soldier.gun = { id, mode: 'single', bloom: 0, cooldown: 0 };
    for (let tick = 1; tick <= first; tick++) {
      step2(world, NEUTRAL);
      assert.equal(shots(world).length, tick === first ? 1 : 0);
    }
    assert.equal(soldier.gun.shotsFired, 1);
    const shot = shots(world)[0]!;
    assert.deepEqual(shot, { type: 'shot', weapon: id, from: soldier.pos, to: target.pos, target: target.id });
    assert.notEqual(shot.from, soldier.pos);
    assert.notEqual(shot.to, target.pos);
  }

  const walk = lane(75);
  const chance = () => hitChance(walk, walk.soldier, walk.foes[0]!, WEAPONS2.insas);
  for (let i = 0; i < 60; i++) {
    step2(walk, { ...NEUTRAL, mx: i < 30 ? 0.4 : -0.4 });
    assert.equal(walk.soldier.gait, 'walk');
    assert.equal(shots(walk).length, 0);
  }
  assert.equal(Math.round(chance() * 100), 36);
  step2(walk, NEUTRAL);
  assert.equal(Math.round(chance() * 100), 52);
  assert.equal(shots(walk).length, 1);

  const held = lane(75);
  const marked = held.foes[0]!;
  const other = { ...held.foes[0]!, id: 9, pos: { x: 40, y: 110 } };
  held.foes.push(other);
  marked.stance = 'prone';
  held.soldier.stance = 'crouch';
  for (let i = 0; i < 15; i++) step2(held, { ...safe, tap: i === 0 ? marked.id : null });
  assert.equal(held.soldier.gun?.shotsFired ?? 0, 0);
  assert.ok(hitChance(held, held.soldier, marked, WEAPONS2.insas) > WEAPONS2.insas.fire_at);
  held.weather = 'storm';
  for (let i = 0; i < 15; i++) {
    step2(held, NEUTRAL);
    assert.deepEqual(held.visible, [other.id]);
    assert.equal(held.soldier.aim?.target, marked.id);
    assert.equal(shots(held).length, 0);
  }
  held.weather = 'clear';
  step2(held, NEUTRAL);
  assert.equal(shots(held)[0]?.target, marked.id);

  const distant = lane(80.1);
  const far = distant.foes[0]!;
  assert.ok(hitChance(distant, distant.soldier, far, WEAPONS2.insas) > WEAPONS2.insas.fire_at);
  for (let i = 0; i < 30; i++) step2(distant, { ...NEUTRAL, tap: far.id });
  assert.equal(distant.soldier.aim?.target, far.id);
  assert.equal(distant.soldier.gun?.shotsFired ?? 0, 0);

  const idle = lane(30);
  const gun = idle.soldier.gun!;
  idle.foes.length = 0;
  gun.bloom = 0.1;
  gun.bloomIdleTicks = 4;
  step2(idle, NEUTRAL);
  assert.ok(Math.abs(gun.bloom - (0.1 - 1.1 / 30)) < 1e-12);
  assert.equal(shots(idle).length, 0);

  const exact = lane(30);
  for (let i = 0; i < 12; i++) step2(exact, safe);
  runGun(exact, NEUTRAL, 0.74);
  assert.equal(shots(exact).length, 1);
  exact.soldier.gun!.cooldown = 0;
  runGun(exact, NEUTRAL, 0.74);
  assert.equal(shots(exact).length, 1); // Current bloom lowers the second chance.

  const busy = lane(15);
  for (let i = 0; i < 30; i++) step2(busy, { ...NEUTRAL, sprint: true, mx: 1 });
  assert.equal(busy.soldier.gun?.shotsFired ?? 0, 0);
  const launcher = lane(15);
  launcher.soldier.gun = { id: 'rocket', mode: 'single', cooldown: 0, bloom: 0 };
  for (let i = 0; i < 60; i++) step2(launcher, NEUTRAL);
  assert.equal(launcher.soldier.gun.shotsFired ?? 0, 0);
});

test('fire: goli roko stops all fire', async () => {
  const { ready } = await import('../../src/core2/fire.ts');
  const { hitChance } = await import('../../src/core2/aim.ts');
  const { DT2 } = await import('../../src/core2/data/index.ts');
  const { WEAPONS2 } = await import('../../src/core2/data/weapons.ts');
  const scenario = range();
  const world = createWorld2({
    ...scenario,
    cover: [],
    foes: [
      { ...scenario.foes[0]!, pos: { x: 30, y: 105 } },
      { ...scenario.foes[1]!, pos: { x: 30, y: 100 } },
    ],
  }, 7);
  const { soldier } = world;
  const [near, tapped] = world.foes;
  const { gun, aim } = soldier;
  assert.ok(near && tapped && gun && aim);
  const weapon = WEAPONS2.insas;
  assert.ok(hitChance(world, soldier, tapped, weapon) > weapon.fire_at);
  const shots = () => world.events.filter((event) => event.type === 'shot');
  const hold = { ...NEUTRAL, holdFire: true, tap: tapped.id };

  for (let tick = 1; tick <= 120; tick++) {
    step2(world, hold);
    assert.equal(shots().length, 0);
    assert.equal(gun.shotsFired ?? 0, 0);
    assert.equal(aim.target, tapped.id);
    assert.deepEqual(world.visible, [near.id, tapped.id]);
    assert.equal(ready(world), tick >= 11);
  }
  assert.equal(world.tick, 120);
  assert.equal(aim.settle, 0);
  step2(world, { ...hold, holdFire: false });
  assert.equal(world.tick, 121);
  assert.equal(shots().length, 1);
  assert.equal(shots()[0]?.target, tapped.id);
  assert.equal(gun.shotsFired, 1);
  assert.equal(gun.burstShots, 1);
  assert.equal(gun.bloom, weapon.bloom);
  const cooldown = gun.cooldown;
  assert.ok(cooldown > DT2);

  step2(world, hold);
  assert.equal(gun.cooldown, cooldown - DT2);
  assert.equal(gun.bloomIdleTicks, 1);
  assert.equal(gun.burstShots, 0);
  assert.equal(shots().length, 0);
  assert.equal(gun.shotsFired, 1);

  for (let tick = 0; tick < 30; tick++) {
    step2(world, hold);
    assert.equal(shots().length, 0);
    assert.equal(gun.shotsFired, 1);
    assert.equal(aim.target, tapped.id);
  }
  assert.equal(gun.cooldown, 0);
  assert.equal(gun.bloom, 0);
  assert.equal(gun.burstShots, 0);
  assert.equal(aim.settle, 0);
  step2(world, { ...hold, holdFire: false });
  assert.equal(shots().length, 1);
  assert.equal(shots()[0]?.target, tapped.id);
  assert.equal(gun.shotsFired, 2);
  assert.equal(gun.burstShots, 1);
});

test('fire: seeded dice hit, miss and kill', async () => {
  const { rnd, rngNew } = await import('../../src/core/rng.ts');
  const { hitChance, pickTarget } = await import('../../src/core2/aim.ts');
  const { WEAPONS2 } = await import('../../src/core2/data/weapons.ts');
  const scenario = range();
  const lane = { ...scenario, cover: [], foes: [scenario.foes[0]!] };
  const weapon = WEAPONS2.insas;

  function play(seed: number) {
    const world = createWorld2(lane, seed);
    const expected = rngNew(seed);
    const { soldier } = world;
    const foe = world.foes[0]!;
    const gun = soldier.gun!;
    const trace = [];
    let kills = 0;
    for (let tick = 0; tick < 120; tick++) {
      const health = foe.hp;
      const chance = hitChance(world, soldier, foe, weapon, gun.bloom);
      step2(world, { ...NEUTRAL, tap: foe.id });
      if (!world.events.some(e => e.type === 'shot')) {
        assert.deepEqual(world.rng, expected);
        assert.equal(foe.hp, health);
        assert.deepEqual(world.events, []);
        continue;
      }
      assert.ok(health > 0);
      const hit = rnd(expected) < chance;
      assert.deepEqual(world.events[1], { type: 'noise', pos: soldier.pos, radius: weapon.noise });
      const result = world.events[2];
      assert.ok(result && (result.type === 'hit' || result.type === 'miss'));
      assert.equal(result.type, hit ? 'hit' : 'miss');
      assert.equal(result.target, foe.id);
      assert.notEqual(result.at, foe.pos);
      if (result.type === 'hit') {
        assert.deepEqual(result.at, foe.pos);
        assert.equal(result.damage, weapon.dmg);
        assert.equal(foe.hp, Math.max(0, health - weapon.dmg));
      } else {
        const angle = rnd(expected) * 2 * Math.PI;
        const radius = 0.5 + rnd(expected) * 1.5;
        const dx = result.at.x - foe.pos.x, dy = result.at.y - foe.pos.y;
        assert.ok(dx * dx + dy * dy >= 0.25 && dx * dx + dy * dy <= 4);
        assert.ok(Math.abs(dx - radius * Math.cos(angle)) < 1e-12);
        assert.ok(Math.abs(dy - radius * Math.sin(angle)) < 1e-12);
        assert.equal(foe.hp, health);
        assert.deepEqual(world.events[3], { type: 'impact', pos: result.at, material: 'ground' });
      }
      assert.deepEqual(world.rng, expected);
      trace.push({ tick: world.tick, result, hp: foe.hp });
      if (foe.hp === 0) {
        assert.deepEqual(world.events.map(e => e.type), ['shot', 'noise', 'hit', 'kill']);
        assert.equal(soldier.aim?.target, null);
        assert.equal(soldier.tapped, null);
        assert.equal(pickTarget(world), null);
        kills++;
      } else {
        assert.deepEqual(world.events.map(e => e.type), hit
          ? ['shot', 'noise', 'hit'] : ['shot', 'noise', 'miss', 'impact']);
      }
    }
    assert.equal(kills, 1);
    assert.equal(gun.shotsFired, trace.length);
    return trace;
  }

  const replay = play(1);
  assert.deepEqual(play(1), replay);
  assert.ok(replay.some(e => e.result.type === 'miss'));
  assert.notDeepEqual(play(4), replay);

  // The first roll for this seed hits before bloom grows, but misses after.
  const world = createWorld2(lane, 2);
  const foe = world.foes[0]!;
  const gun = world.soldier.gun!;
  const roll = rnd(rngNew(2));
  assert.ok(roll < weapon.acc && roll > weapon.acc * (1 - weapon.bloom));
  for (let i = 0; i < 11; i++) step2(world, { ...NEUTRAL, holdFire: true, tap: foe.id });
  foe.hp = 1;
  gun.cooldown = -0.25;
  step2(world, NEUTRAL);
  assert.deepEqual(world.events.map(e => e.type), ['shot', 'noise', 'hit', 'kill']);
  assert.equal(gun.shotsFired, 1);
  assert.equal(foe.hp, 0);
});

test('fire: cover blocks and weakens a round', async () => {
  const { resolveShot } = await import('../../src/core2/fire.ts');
  const { WEAPONS2 } = await import('../../src/core2/data/weapons.ts');
  const scenario = range();
  const from = { x: 20, y: 20 };
  const to = { x: 40, y: 30 };
  const stop = { id: 10, kind: 'stone_wall_high', shape: { kind: 'box', x: 30, y: 23, w: 2, h: 4 } } as const;
  const crate = { id: 11, kind: 'crate', shape: { kind: 'box', x: 26, y: 21, w: 2, h: 4 } } as const;
  const farther = { ...stop, id: 12, shape: { ...stop.shape, x: 34, y: 25 } };
  const low = { ...stop, kind: 'stone_wall_low' } as const;
  const lane = (cover: typeof scenario.cover) => createWorld2({
    ...scenario, soldier: from, cover, foes: [{ ...scenario.foes[0]!, pos: to }],
  }, 7);

  const baseDamage = WEAPONS2.insas.dmg;
  assert.equal(WEAPONS2.insas.pen, 1);
  for (const [cover, stance, damage] of [
    [[stop], 'stand', 0], [[farther, stop, crate], 'crouch', 0],
    [[crate], 'crouch', baseDamage / 2], [[], 'stand', baseDamage],
    [[low], 'stand', baseDamage], [[low], 'crouch', 0],
  ] as const) {
    const world = lane([...cover]);
    const [foe] = world.foes;
    const { gun } = world.soldier;
    assert.ok(foe && gun);
    world.soldier.stance = stance;
    foe.stance = stance;
    const hp = foe.hp;
    const round = { weapon: gun.id, target: foe.id };
    resolveShot(world, gun, foe, 1);
    const at = { x: 30, y: 25 };
    assert.deepEqual(world.events, [
      { type: 'shot', ...round, from, to },
      { type: 'noise', pos: from, radius: WEAPONS2.insas.noise },
      ...(damage === 0
        ? [{ type: 'miss', ...round, at }, { type: 'impact', pos: at, material: 'stone' }]
        : [{ type: 'hit', ...round, at: to, damage }]),
    ]);
    assert.equal(foe.hp, hp - damage);
  }

  const world = lane([stop]);
  const [foe] = world.foes;
  assert.ok(foe);
  const cover = world.cover;
  world.cover = [];
  step2(world, { ...NEUTRAL, holdFire: true, tap: foe.id });
  assert.equal(world.soldier.aim?.target, foe.id);
  assert.deepEqual(world.visible, [foe.id]);
  world.cover = cover;
  for (let tick = 0; tick < 30; tick++) {
    step2(world, NEUTRAL);
    assert.equal(world.soldier.aim?.target, foe.id);
    assert.deepEqual(world.visible, []);
    assert.equal(world.events.some(({ type }) => type === 'shot'), false);
    assert.equal(world.soldier.gun?.shotsFired ?? 0, 0);
  }
});

test('fire: a shot makes noise', async () => {
  const { resolveShot } = await import('../../src/core2/fire.ts');
  const scenario = range();
  const world = createWorld2({
    ...scenario, soldier: { x: 20, y: 20 },
    cover: [{ id: 10, kind: 'stone_wall_high', shape: { kind: 'box', x: 30, y: 19, w: 2, h: 2 } }],
    foes: [{ ...scenario.foes[0]!, pos: { x: 40, y: 20 } }],
  }, 7);
  const { soldier, cover } = world;
  const [foe] = world.foes;
  assert.ok(soldier.gun && foe);
  soldier.gun.id = 'ak';
  const gun = soldier.gun;
  const origin = { ...soldier.pos };

  world.cover = [];
  resolveShot(world, gun, foe, 1);
  resolveShot(world, gun, foe, 0);
  world.cover = cover;
  resolveShot(world, gun, foe, 1);

  assert.deepEqual(world.events.map(({ type }) => type), [
    'shot', 'noise', 'hit', 'shot', 'noise', 'miss', 'impact', 'shot', 'noise', 'miss', 'impact',
  ]);
  const noises = world.events.filter((event) => event.type === 'noise');
  assert.equal(noises.length, 3);
  soldier.pos.x += 1;
  for (const event of noises) {
    assert.deepEqual(event, { type: 'noise', pos: origin, radius: 85 });
    assert.notEqual(event.pos, soldier.pos);
  }
  assert.equal(new Set(noises.map(({ pos }) => pos)).size, 3);

  const [groundMiss, coverMiss] = world.events.filter((event) => event.type === 'miss');
  const [groundImpact, coverImpact] = world.events.filter((event) => event.type === 'impact');
  assert.ok(groundMiss && coverMiss && groundImpact && coverImpact);
  assert.deepEqual(groundImpact, { type: 'impact', pos: groundMiss.at, material: 'ground' });
  const distance = Math.hypot(groundImpact.pos.x - foe.pos.x, groundImpact.pos.y - foe.pos.y);
  assert.ok(distance >= 0.5 && distance <= 2);
  assert.deepEqual(coverMiss.at, { x: 30, y: 20 });
  assert.deepEqual(coverImpact, { type: 'impact', pos: coverMiss.at, material: 'stone' });
});

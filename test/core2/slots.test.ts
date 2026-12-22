import assert from 'node:assert/strict';
import { test } from 'node:test';
import { defaultFireMode2, WEAPONS2, type WeaponId2 } from '../../src/core2/data/weapons.ts';
import { range } from '../../src/core2/scenarios/range.ts';
import type { Gun2 } from '../../src/core2/types.ts';
import { addItem, createWorld2 } from '../../src/core2/world.ts';

test('slots: two long, one sidearm, one khukri', async () => {
  const { putGun, selectSlot } = await import('../../src/core2/slots.ts');
  const makeGun = (id: WeaponId2, mag: number): Gun2 => {
    const mode = defaultFireMode2(id);
    assert.ok(mode);
    return { id, mode, mag, bloom: 0, cooldown: 0 };
  };

  const { soldier } = createWorld2(range(), 7);
  const { gun: insas, stowed } = soldier;
  assert.ok(insas && stowed?.side);
  const pistol = stowed.side;
  assert.equal(soldier.hand, 'long0');
  assert.equal(insas.id, 'insas');
  assert.equal(insas.mag, 20);
  assert.equal(pistol.id, 'pistol');
  assert.equal(pistol.mag, 13);
  assert.equal(stowed.long0, null);
  assert.equal(stowed.long1, null);
  assert.equal(stowed.khukri, null);

  const emptyLong = structuredClone(soldier);
  assert.equal(putGun(soldier, makeGun('pistol', 3)), false);
  assert.equal(putGun(soldier, { ...insas, id: 'khukri' }), false);
  assert.equal(putGun(soldier, insas), false);
  assert.equal(selectSlot(soldier, 'long1'), false);
  assert.deepEqual(soldier, emptyLong);

  insas.mag = 11;
  pistol.mag = 5;
  assert.equal(WEAPONS2.dmr.weight, 34);
  const donor = makeGun('dmr', 0);
  assert.equal(putGun(soldier, donor), true);
  const dmr = soldier.stowed?.long1;
  assert.ok(dmr);
  assert.deepEqual(dmr, donor);
  assert.notEqual(dmr, donor);
  donor.mag = 9;
  assert.equal(dmr.mag, 0);
  assert.equal(soldier.heavy, true);

  const full = structuredClone(soldier);
  assert.equal(putGun(soldier, makeGun('ak', 2)), false);
  assert.deepEqual(soldier, full);

  assert.equal(selectSlot(soldier, 'long1'), true);
  assert.equal(soldier.hand, 'long1');
  assert.equal(soldier.gun, dmr);
  assert.equal(stowed.long1, null);
  assert.equal(stowed.long0, insas);
  dmr.mag = 4;

  assert.equal(selectSlot(soldier, 'khukri'), true);
  assert.equal(soldier.hand, 'khukri');
  assert.equal(soldier.gun, null);
  assert.equal(stowed.khukri, null);
  assert.equal(stowed.long1, dmr);
  assert.equal(dmr.mag, 4);
  assert.equal(soldier.heavy, true);

  assert.equal(selectSlot(soldier, 'side'), true);
  assert.equal(soldier.gun, pistol);
  assert.equal(pistol.mag, 5);
  assert.equal(stowed.side, null);
  assert.equal(selectSlot(soldier, 'long0'), true);
  assert.equal(soldier.gun, insas);
  assert.equal(insas.mag, 11);
  assert.equal(stowed.long0, null);
  assert.equal(stowed.side, pistol);
  assert.equal(stowed.long1, dmr);

  const light = createWorld2(range(), 7).soldier;
  assert.ok(light.stowed);
  light.stowed.side = null;
  assert.equal(putGun(light, makeGun('pistol', 2)), true);
  assert.equal(light.stowed.long1, null);
  assert.deepEqual(light.stowed.side, makeGun('pistol', 2));
  assert.equal(putGun(light, makeGun('ak', 7)), true);
  assert.equal(light.heavy, false);
  const mmg = createWorld2(range(), 7).soldier;
  assert.equal(putGun(mmg, makeGun('lmg', 92)), true);
  assert.equal(mmg.stowed?.long1?.mag, 92);
  assert.equal(mmg.heavy, true);
});

test('slots: swap time follows weight', async () => {
  const { swapSeconds, swapTicks } = await import('../../src/core2/slots.ts');
  assert.equal(WEAPONS2.pistol.weight, 8);
  assert.equal(WEAPONS2.rocket.weight, 60);
  assert.equal(swapSeconds(8), 0.4);
  assert.equal(swapSeconds(60), 0.9);
  assert.equal(swapSeconds(7.99), 0.4);
  assert.equal(swapSeconds(60.01), 0.9);
  assert.equal(swapSeconds(34), 0.65);
  assert.equal(swapSeconds(WEAPONS2.khukri.weight), 0.4);
  assert.ok(Math.abs(swapSeconds(WEAPONS2.lmg.weight) - 0.8519230769230769) < 1e-12);

  const expectedTicks = {
    khukri: 12, pistol: 12, smg: 15, shotgun: 16, insas: 18, ak: 18,
    carbine: 17, lmg: 26, dmr: 20, sniper: 22, ubgl: 14, rocket: 27,
  } satisfies Record<WeaponId2, number>;
  for (const id of Object.keys(expectedTicks) as WeaponId2[]) {
    assert.equal(swapTicks(id), expectedTicks[id], id);
  }
});

test('slots: swapping blocks fire until done', async () => {
  const { NEUTRAL } = await import('../../src/core2/bot2.ts');
  const { ready } = await import('../../src/core2/fire.ts');
  const { step2 } = await import('../../src/core2/step.ts');
  const scenario = range();
  const [foe] = scenario.foes;
  assert.ok(foe);
  const world = createWorld2({ ...scenario, cover: [], foes: [foe] }, 7);
  const { soldier } = world;
  const [target] = world.foes;
  const { gun: insas, stowed, aim } = soldier;
  assert.ok(target && insas && stowed?.side && aim);
  target.hp = 10_000;
  const pistol = stowed.side;
  insas.mag = 9;
  pistol.mag = 7;
  for (let tick = 0; tick < 11; tick++) step2(world, { ...NEUTRAL, holdFire: true, tap: target.id });
  assert.equal(ready(world), true);
  assert.deepEqual(world.visible, [target.id]);

  const noSwap = structuredClone(world);
  step2(noSwap, { ...NEUTRAL, swap: 'long1' });
  assert.equal(noSwap.soldier.hand, 'long0');
  assert.equal(noSwap.soldier.action ?? 'none', 'none');
  assert.equal(noSwap.soldier.gun?.mag, 8);
  assert.equal(noSwap.events.filter(({ type }) => type === 'shot').length, 1);

  const shots = () => world.events.filter((event) => event.type === 'shot');
  const side = { ...NEUTRAL, swap: 'side' } as const;
  for (let tick = 1; tick <= 12; tick++) {
    step2(world, side);
    assert.deepEqual(shots(), []);
    assert.equal(insas.mag, 9);
    assert.equal(pistol.mag, 7);
    assert.equal(soldier.hand, tick < 12 ? 'long0' : 'side');
    assert.deepEqual(soldier.action, tick < 12 ? { k: 'swap', to: 'side', ticksLeft: 12 - tick } : 'none');
  }

  assert.equal(soldier.gun, pistol);
  assert.equal(stowed.side, null);
  assert.equal(stowed.long0, insas);
  assert.equal(aim.settle, 6);
  assert.equal(ready(world), false);
  for (let tick = 1; tick <= 6; tick++) {
    step2(world, side);
    assert.equal(soldier.hand, 'side');
    assert.equal(soldier.action, 'none');
    assert.equal(aim.settle, 6 - tick);
    assert.deepEqual(shots().map(({ weapon }) => weapon), tick === 6 ? ['pistol'] : []);
  }
  assert.equal(pistol.mag, 6);

  for (let tick = 1; tick <= 18; tick++) {
    step2(world, tick === 1 ? { ...NEUTRAL, swap: 'long0' } : NEUTRAL);
    assert.deepEqual(shots(), []);
    assert.equal(soldier.hand, tick < 18 ? 'side' : 'long0');
    assert.equal(insas.mag, 9);
    assert.equal(pistol.mag, 6);
  }
  assert.equal(soldier.gun, insas);
  assert.equal(stowed.long0, null);
  assert.equal(stowed.side, pistol);
  assert.equal(aim.settle, 11);
  for (let tick = 1; tick <= 11; tick++) {
    step2(world, NEUTRAL);
    assert.deepEqual(shots().map(({ weapon }) => weapon), tick === 11 ? ['insas'] : []);
  }
  assert.equal(insas.mag, 8);
});

test('slots: sidearm draw beats every long reload', async () => {
  const { swapSeconds } = await import('../../src/core2/slots.ts');
  const draw = swapSeconds(WEAPONS2.pistol.weight);
  assert.equal(draw, 0.4);

  const longGuns = Object.entries(WEAPONS2).filter(([, { cls }]) => cls !== 'melee' && cls !== 'pistol');
  const ids = longGuns.map(([id]) => id).sort();
  assert.equal(ids.length, 10);
  assert.deepEqual(ids, ['ak', 'carbine', 'dmr', 'insas', 'lmg', 'rocket', 'shotgun', 'smg', 'sniper', 'ubgl']);

  for (const [id, { reload }] of longGuns) {
    assert.ok(draw < reload, `sidearm draw ${draw} s must beat ${id} reload ${reload} s`);
  }
  const shortest = Math.min(...longGuns.map(([, { reload }]) => reload));
  assert.equal(shortest, 0.55);
  assert.deepEqual(longGuns.filter(([, { reload }]) => reload === shortest).map(([id]) => id), ['shotgun']);
});

test('slots: dry gun draws the sidearm only by rule', async () => {
  const { NEUTRAL } = await import('../../src/core2/bot2.ts');
  const { step2 } = await import('../../src/core2/step.ts');
  const { drawOnDry } = await import('../../src/core2/slots.ts');
  const scenario = range();
  const [first] = scenario.foes;
  assert.ok(first);
  const hold = { ...NEUTRAL, holdFire: true };
  const lane = (seed = 7) => {
    const world = createWorld2({ ...scenario, cover: [], foes: [first] }, seed);
    const { soldier, settings } = world;
    const { gun, aim, stowed } = soldier;
    const [foe] = world.foes;
    assert.ok(gun && aim && stowed?.side && foe);
    const pistol = stowed.side;
    gun.mag = pistol.mag = 1;
    foe.hp = 10_000;
    settings.autoSidearm = settings.autoReload = true;
    for (let i = 0; i < 11; i++) step2(world, { ...hold, tap: foe.id });
    assert.equal(aim.target, foe.id);
    assert.equal(gun.mag, 1);
    return { world, soldier, gun, aim, pistol, foe, stowed };
  };

  for (const autoReload of [false, true]) {
    const { world, soldier, gun, pistol, stowed } = lane();
    world.settings.autoReload = autoReload;
    step2(world, NEUTRAL);
    assert.deepEqual(world.events.filter(e => e.type === 'dry'), [{ type: 'dry', weapon: 'insas' }]);
    assert.deepEqual(soldier.action, { k: 'swap', to: 'side', ticksLeft: 12 });
    assert.equal(gun.mag, 0);
    assert.equal(pistol.mag, 1);
    for (let tick = 1; tick <= 12; tick++) {
      step2(world, NEUTRAL);
      assert.equal(soldier.hand, tick < 12 ? 'long0' : 'side');
      assert.ok(!world.events.some(e => e.type === 'shot' || e.type === 'reload_start'));
    }
    assert.equal(stowed.long0, gun);
    assert.equal(soldier.gun, pistol);
    stowed.long1 = { ...gun, mag: 5 };
    for (let tick = 1; tick <= 6; tick++) step2(world, NEUTRAL);
    assert.equal(pistol.mag, 0);
    assert.ok(world.events.some(e => e.type === 'dry' && e.weapon === 'pistol'));
    for (let i = 0; i < 50; i++) {
      step2(world, hold);
      assert.equal(soldier.hand, 'side');
    }
    assert.equal(pistol.mag, autoReload ? WEAPONS2.pistol.mag : 0);
  }

  for (const reason of ['disabled', 'empty', 'missing'] as const) {
    const { world, soldier, pistol, stowed } = lane();
    if (reason === 'disabled') world.settings.autoSidearm = false;
    if (reason === 'empty') pistol.mag = 0;
    if (reason === 'missing') stowed.side = null;
    step2(world, NEUTRAL);
    assert.ok(world.events.some(e => e.type === 'dry'));
    assert.equal(soldier.action ?? 'none', 'none', reason);
    step2(world, NEUTRAL);
    assert.ok(world.events.some(e => e.type === 'reload_start'), reason);
  }

  // Reuse a real dry event to isolate targeting checks after shot resolution.
  const { world, soldier, aim, foe } = lane();
  world.settings.autoSidearm = false;
  step2(world, NEUTRAL);
  world.settings.autoSidearm = true;
  aim.target = null;
  drawOnDry(world);
  assert.equal(soldier.action ?? 'none', 'none');
  aim.target = foe.id;
  world.visible.length = 0;
  assert.equal(soldier.tapped?.id, foe.id);
  drawOnDry(world);
  assert.equal(soldier.action ?? 'none', 'none');
  world.visible.push(foe.id);
  foe.surrendered = true;
  drawOnDry(world);
  assert.equal(soldier.action ?? 'none', 'none');
  foe.surrendered = false;
  drawOnDry(world);
  assert.deepEqual(soldier.action, { k: 'swap', to: 'side', ticksLeft: 12 });

  const empty = lane();
  empty.gun.mag = 0;
  empty.world.settings.autoReload = false;
  step2(empty.world, NEUTRAL);
  assert.equal(empty.soldier.action ?? 'none', 'none');

  const manual = lane();
  step2(manual.world, { ...NEUTRAL, reload: true });
  assert.ok(manual.world.events.some(e => e.type === 'reload_start'));
  assert.equal(manual.gun.mag, 1);
  assert.equal(manual.soldier.hand, 'long0');

  for (let seed = 1; seed <= 32; seed++) {
    const final = lane(seed);
    final.foe.hp = 1;
    step2(final.world, NEUTRAL);
    if (!final.world.events.some(e => e.type === 'kill')) continue;
    assert.equal(final.gun.mag, 0);
    assert.equal(final.soldier.action ?? 'none', 'none');
    return;
  }
  assert.fail('expected a final-round kill');
});

test('slots: a dropped gun keeps its rounds', async () => {
  const { NEUTRAL } = await import('../../src/core2/bot2.ts');
  const { ready } = await import('../../src/core2/fire.ts');
  const { putGun, selectSlot } = await import('../../src/core2/slots.ts');
  const { step2 } = await import('../../src/core2/step.ts');
  const scenario = { ...range(), cover: [], foes: [] };
  const hold = { ...NEUTRAL, holdFire: true };
  const drop = { ...hold, drop: true };

  const world = createWorld2(scenario, 7);
  const { soldier, nextId } = world;
  const { gun: insas, stowed } = soldier;
  assert.ok(insas && stowed?.side);
  const pistol = stowed.side;
  insas.mag = 7;
  insas.mode = 'single';
  insas.bloom = 0.2;
  insas.cooldown = 0.1;
  const origin = { ...soldier.pos };
  const firstCount = world.items.length;
  step2(world, hold);
  assert.equal(Object.hasOwn(soldier, 'dropHeld'), false);
  const expected = { ...insas };
  step2(world, drop);

  const ground = world.items.at(-1);
  assert.ok(ground?.gun);
  assert.deepEqual(ground, { id: nextId, itemId: 'insas', pos: origin, count: 1, gun: expected });
  assert.equal(world.nextId, nextId + 1);
  assert.notEqual(ground.gun, insas);
  assert.notEqual(ground.pos, soldier.pos);
  assert.equal(soldier.hand, 'side');
  assert.equal(soldier.gun, pistol);
  assert.equal(pistol.mag, 13);
  assert.equal(stowed.long0, null);
  assert.equal(stowed.side, null);

  const copyWorld = createWorld2({ ...scenario, items: [ground] }, 7);
  const [copied] = copyWorld.items;
  assert.ok(copied);
  assert.deepEqual(copied, ground);
  assert.notEqual(copied.gun, ground.gun);
  assert.notEqual(copied.pos, ground.pos);
  const copyId = copyWorld.nextId;
  assert.equal(addItem(copyWorld, ground), copyId);
  assert.deepEqual(copyWorld.items.at(-1), { ...ground, id: copyId });
  assert.notEqual(copyWorld.items.at(-1)?.gun, ground.gun);
  soldier.pos.x += 1;
  insas.mag = 2;
  assert.deepEqual(ground.pos, origin);
  assert.deepEqual(ground.gun, expected);
  for (let tick = 0; tick < 20; tick++) step2(world, drop);
  assert.equal(world.items.length, firstCount + 1);
  assert.equal(soldier.gun, pistol);

  step2(world, hold);
  step2(world, drop);
  assert.equal(world.items.length, firstCount + 2);
  assert.deepEqual(world.items.at(-1)?.gun, pistol);
  assert.notEqual(world.items.at(-1)?.gun, pistol);
  assert.equal(soldier.hand, 'khukri');
  assert.equal(soldier.gun, null);
  step2(world, hold);
  step2(world, drop);
  assert.equal(world.items.length, firstCount + 2);

  for (const elapsed of [1, 91]) {
    const belt = createWorld2(scenario, 7);
    const carrier = belt.soldier;
    const stock = carrier.ammo;
    assert.ok(stock);
    stock['7.62'] = 110;
    assert.equal(putGun(carrier, { id: 'lmg', mode: 'auto', bloom: 0, cooldown: 0, mag: 7 }), true);
    assert.equal(selectSlot(carrier, 'long1'), true);
    assert.equal(carrier.heavy, true);
    const carried = carrier.gun;
    assert.ok(carried);
    for (let tick = 0; tick < elapsed; tick++) step2(belt, { ...hold, reload: tick === 0 });

    step2(belt, drop);
    if (elapsed === 1) {
      assert.deepEqual(belt.events, [{ type: 'reload_cancel', weapon: 'lmg' }]);
      assert.equal(belt.items.length, firstCount + 1);
      assert.equal(belt.items.at(-1)?.gun?.mag, 7);
      assert.equal(stock['7.62'], 110);
    } else {
      assert.deepEqual(belt.events, []);
      assert.equal(belt.items.length, firstCount);
      assert.equal(carrier.gun, carried);
      assert.deepEqual(carrier.action, { k: 'reload', stage: 'mid', ticksLeft: 88 });
      while (belt.tick <= 180) step2(belt, drop);
      assert.equal(carried.mag, 100);
      assert.equal(carrier.action, 'none');
      assert.equal(belt.items.length, firstCount);
      assert.equal(stock['7.62'], 17);

      step2(belt, hold);
      step2(belt, drop);
      assert.equal(belt.items.length, firstCount + 1);
      assert.equal(belt.items.at(-1)?.gun?.mag, 100);
    }
    assert.equal(carrier.hand, 'long0');
    assert.equal(carrier.gun?.id, 'insas');
    assert.equal(carrier.heavy, false);
  }

  const aimed = createWorld2({ ...range(), cover: [] }, 7);
  const { soldier: shooter } = aimed;
  assert.ok(shooter.gun);
  assert.equal(putGun(shooter, { ...shooter.gun, mag: 4 }), true);
  for (let tick = 0; tick < 11; tick++) step2(aimed, hold);
  assert.equal(ready(aimed), true);
  step2(aimed, { ...NEUTRAL, drop: true });
  assert.equal(shooter.hand, 'long1');
  assert.equal(shooter.gun?.mag, 4);
  assert.equal(shooter.aim?.settle, 10);
  assert.equal(ready(aimed), false);
  assert.ok(!aimed.events.some(({ type }) => type === 'shot'));
});

test('slots: take a gun mid-fight', async () => {
  const { NEUTRAL } = await import('../../src/core2/bot2.ts');
  const { ready } = await import('../../src/core2/fire.ts');
  const { putGun, selectSlot } = await import('../../src/core2/slots.ts');
  const { step2 } = await import('../../src/core2/step.ts');
  const { TAKE_DISTANCE2 } = await import('../../src/core2/data/index.ts');
  const hold = { ...NEUTRAL, holdFire: true };
  const scenario = { ...range(), cover: [] };
  const lane = (withFoes = false) => createWorld2(
    withFoes ? scenario : { ...scenario, foes: [] }, 7, { settings: { autoReload: false } },
  );
  const gun = (id: WeaponId2, mag: number): Gun2 => {
    const mode = defaultFireMode2(id);
    assert.ok(mode);
    return { id, mag, mode, cooldown: 0, bloom: 0, burstShots: 0 };
  };
  const place = (world: ReturnType<typeof lane>, item: Gun2, distance: number) => addItem(world, {
    itemId: item.id, pos: { x: world.soldier.pos.x + distance, y: world.soldier.pos.y }, count: 1, gun: item,
  });
  const totalRounds = (world: ReturnType<typeof lane>) => {
    const { gun, stowed } = world.soldier;
    const weapons = [gun, stowed?.long0, stowed?.long1, stowed?.side, ...world.items.map((item) => item.gun)];
    return weapons.reduce((sum, item) => sum + (item?.mag ?? 0), 0);
  };

  const world = lane(true);
  const { soldier } = world;
  assert.ok(soldier.gun && soldier.stowed);
  soldier.gun.mag = 7;
  assert.equal(putGun(soldier, gun('dmr', 5)), true);
  const nearerId = place(world, gun('pistol', 3), 1);
  const selectedId = place(world, gun('insas', 9), TAKE_DISTANCE2);
  const selected = world.items.find(({ id }) => id === selectedId);
  assert.ok(selected?.gun);
  const otherItems = world.items.filter(({ id }) => id !== selectedId);
  const reserve = { ...soldier.ammo };
  const rounds = totalRounds(world);
  for (let tick = 0; tick < 11; tick++) step2(world, hold);
  assert.equal(ready(world), true);
  const stowedExchange = structuredClone(world);
  assert.equal(selectSlot(stowedExchange.soldier, 'side'), true);
  const sidearm = stowedExchange.soldier.gun;
  step2(stowedExchange, { ...hold, take: selectedId });
  assert.equal(stowedExchange.soldier.hand, 'side');
  assert.equal(stowedExchange.soldier.gun, sidearm);
  assert.equal(stowedExchange.soldier.stowed?.long0?.mag, 9);
  assert.equal(stowedExchange.soldier.stowed?.long1?.id, 'dmr');
  assert.equal(stowedExchange.items.at(-1)?.gun?.mag, 7);
  assert.equal(totalRounds(stowedExchange), rounds);

  const control = structuredClone(world);
  step2(control, NEUTRAL);
  assert.equal(control.events.filter(({ type }) => type === 'shot').length, 1);

  const held = soldier.gun;
  const oldState = { ...held };
  const replacementId = world.nextId;
  step2(world, { ...NEUTRAL, take: selectedId });
  assert.equal(soldier.hand, 'long0');
  assert.equal(soldier.stowed.long0, null);
  assert.equal(soldier.stowed.long1?.id, 'dmr');
  assert.equal(soldier.gun?.id, 'insas');
  assert.equal(soldier.gun?.mag, 9);
  assert.notEqual(soldier.gun, selected.gun);
  assert.notEqual(soldier.gun, held);
  assert.equal(world.tick, 12);
  assert.equal(soldier.aim?.settle, 10);
  assert.equal(ready(world), false);
  assert.ok(!world.events.some(({ type }) => type === 'shot'));
  const replacement = world.items.at(-1);
  assert.ok(replacement?.gun);
  assert.deepEqual(replacement, { id: replacementId, itemId: 'insas', pos: selected.pos, count: 1, gun: oldState });
  assert.notEqual(replacement.pos, selected.pos);
  assert.notEqual(replacement.gun, held);
  assert.equal(world.nextId, replacementId + 1);
  assert.deepEqual(world.items.slice(0, -1), otherItems);
  assert.ok(world.items.some(({ id }) => id === nearerId));
  assert.deepEqual(soldier.ammo, reserve);
  assert.equal(totalRounds(world), rounds);
  for (let tick = 0; tick < 3; tick++) step2(world, { ...hold, take: selectedId });
  assert.equal(soldier.gun?.mag, 9);
  assert.equal(world.items.at(-1), replacement);
  assert.equal(totalRounds(world), rounds);

  const free = lane();
  const farId = place(free, gun('ak', 6), 3);
  const released = { ...hold, take: farId };
  for (let tick = 0; tick < 16; tick++) step2(free, { ...released, mx: tick === 0 ? 0 : 0.4 });
  assert.ok(free.soldier.pos.x > scenario.soldier.x + 1);
  assert.ok(free.items.some(({ id }) => id === farId));
  assert.equal(free.soldier.stowed?.long1, null);
  assert.ok(free.soldier.gun);
  free.soldier.gun.mag = 3;
  step2(free, { ...hold, reload: true });
  assert.deepEqual(free.soldier.action, { k: 'reload', stage: 'start', ticksLeft: 71 });
  step2(free, released);
  assert.deepEqual(free.soldier.action, { k: 'reload', stage: 'start', ticksLeft: 70 });
  assert.equal(free.soldier.gun.mag, 3);
  assert.equal(free.soldier.hand, 'long0');
  assert.deepEqual(free.soldier.stowed?.long1, gun('ak', 6));
  assert.ok(!free.items.some(({ id }) => id === farId));
  assert.deepEqual(free.events, []);

  const steady = lane(true);
  const extraId = place(steady, gun('ak', 8), 1);
  for (let tick = 0; tick < 11; tick++) step2(steady, hold);
  assert.equal(ready(steady), true);
  step2(steady, { ...NEUTRAL, take: extraId });
  assert.equal(steady.soldier.stowed?.long1?.mag, 8);
  assert.equal(steady.soldier.gun?.mag, 19);
  assert.equal(steady.events.filter(({ type }) => type === 'shot').length, 1);

  const belt = lane();
  assert.equal(putGun(belt.soldier, gun('lmg', 7)), true);
  assert.equal(selectSlot(belt.soldier, 'long1'), true);
  assert.ok(belt.soldier.ammo);
  belt.soldier.ammo['7.62'] = 110;
  const take = place(belt, gun('ak', 5), 1);
  for (let tick = 0; tick < 91; tick++) step2(belt, { ...hold, reload: tick === 0 });
  step2(belt, { ...hold, take });
  assert.deepEqual(belt.soldier.action, { k: 'reload', stage: 'mid', ticksLeft: 88 });
  assert.deepEqual(belt.events, []);
  assert.equal(belt.soldier.gun?.mag, 7);
  while (belt.tick <= 180) step2(belt, { ...hold, take });
  assert.equal(belt.soldier.gun?.mag, 100);
  assert.equal(belt.soldier.ammo['7.62'], 17);
  assert.ok(belt.items.some(({ id }) => id === take));
  step2(belt, hold);
  step2(belt, { ...hold, take });
  assert.equal(belt.soldier.gun?.id, 'ak');
  assert.equal(belt.soldier.gun?.mag, 5);
  assert.equal(belt.items.at(-1)?.gun?.mag, 100);
  assert.equal(belt.soldier.heavy, false);
  assert.equal(belt.soldier.ammo['7.62'], 17);
});

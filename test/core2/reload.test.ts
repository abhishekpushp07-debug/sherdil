import assert from 'node:assert/strict';
import { test } from 'node:test';
import { NEUTRAL } from '../../src/core2/bot2.ts';
import type { WeaponId2 } from '../../src/core2/data/weapons.ts';
import { range } from '../../src/core2/scenarios/range.ts';
import { step2 } from '../../src/core2/step.ts';
import type { Slot2 } from '../../src/core2/types.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('reload: firing empties the magazine', async () => {
  const { runGun } = await import('../../src/core2/fire.ts');
  const scenario = range();
  const [first] = scenario.foes;
  assert.ok(first);
  const lane = () => {
    const world = createWorld2({ ...scenario, cover: [], foes: [first] }, 7);
    const [target] = world.foes;
    const { gun } = world.soldier;
    assert.ok(target && gun);
    target.hp = 10_000;
    return { world, target, gun };
  };
  const { world, target, gun } = lane();
  world.soldier.ammo = { '9mm': 0, '5.56': 0, '7.62': 0, '12b': 0, '.338': 0, '40mm': 0, '84mm': 0 };
  const reserve = { ...world.soldier.ammo };
  const shots = () => world.events.filter(({ type }) => type === 'shot').length;
  const dry = () => world.events.filter(({ type }) => type === 'dry');
  const roundsLeft = () => gun.mag ?? NaN;
  assert.equal(roundsLeft(), 20);

  let fired = 0;
  let dryEvents = 0;
  for (let tick = 0; tick < 240; tick++) {
    const before = roundsLeft();
    step2(world, NEUTRAL);
    const rounds = shots();
    const remaining = roundsLeft();
    assert.equal(remaining, before - rounds);
    assert.ok(remaining >= 0);
    fired += rounds;
    dryEvents += dry().length;
    assert.deepEqual(dry(), before > 0 && remaining === 0 ? [{ type: 'dry', weapon: 'insas' }] : []);
  }
  assert.equal(fired, 20);
  assert.equal(gun.shotsFired, 20);
  assert.equal(gun.mag, 0);
  assert.equal(dryEvents, 1);
  assert.ok(target.hp > 0);
  assert.deepEqual(world.soldier.ammo, reserve);

  const rngAfterDepletion = { ...world.rng };
  for (let tick = 0; tick < 30; tick++) {
    step2(world, NEUTRAL);
    assert.equal(gun.mag, 0);
    assert.equal(shots(), 0);
    assert.deepEqual(dry(), []);
  }
  assert.deepEqual(world.rng, rngAfterDepletion);

  gun.mag = 2;
  gun.cooldown = -1;
  step2(world, NEUTRAL);
  assert.equal(shots(), 2);
  assert.equal(gun.shotsFired, 22);
  assert.equal(gun.mag, 0);
  assert.equal(gun.burstShots, 0);
  assert.deepEqual(dry(), [{ type: 'dry', weapon: 'insas' }]);
  step2(world, NEUTRAL);
  assert.equal(shots(), 0);
  assert.deepEqual(dry(), []);

  const diagnostic = lane();
  delete diagnostic.gun.mag;
  assert.ok(diagnostic.world.soldier.aim);
  diagnostic.world.soldier.aim.target = diagnostic.target.id;
  diagnostic.world.visible = [diagnostic.target.id];
  let diagnosticRounds = 0;
  for (let tick = 0; tick < 240; tick++) {
    diagnostic.world.events.length = 0;
    runGun(diagnostic.world, NEUTRAL, 0);
    diagnostic.world.tick++;
    diagnosticRounds += diagnostic.world.events.filter(({ type }) => type === 'shot').length;
    assert.equal(diagnostic.world.events.some(({ type }) => type === 'dry'), false);
  }
  assert.ok(diagnosticRounds > 20);
  assert.equal(diagnostic.gun.mag, undefined);
  diagnostic.gun.mag = 0;
  diagnostic.world.events.length = 0;
  runGun(diagnostic.world, NEUTRAL, 0);
  assert.equal(diagnostic.gun.mag, 0);
  assert.deepEqual(diagnostic.world.events, []);

  const legacy = lane();
  delete legacy.gun.mag;
  for (let tick = 0; tick < 11; tick++) step2(legacy.world, NEUTRAL);
  assert.equal(legacy.gun.shotsFired, 1);
  assert.equal(legacy.gun.mag, 19);
});

test('reload: weapon duration and stage boundaries', async () => {
  const { reloadTicks, reloadStage } = await import('../../src/core2/reload.ts');
  const total = reloadTicks('insas');
  assert.equal(total, 72);
  for (let elapsed = 0; elapsed < total; elapsed++) {
    const expected = elapsed < 22 ? 'start' : elapsed < 58 ? 'mid' : 'end';
    assert.equal(reloadStage(total, total - elapsed), expected, `tick ${elapsed}`);
  }

  const carbine = reloadTicks('carbine');
  assert.equal(carbine, 60);
  assert.equal(reloadStage(carbine, 43), 'start');
  assert.equal(reloadStage(carbine, 42), 'mid');
  assert.equal(reloadStage(carbine, 13), 'mid');
  assert.equal(reloadStage(carbine, 12), 'end');
  assert.equal(reloadTicks('shotgun'), 17);
  assert.equal(reloadTicks('khukri'), 0);
});

test('reload: stages and time', () => {
  const scenario = range();
  const [first] = scenario.foes;
  assert.ok(first);
  const lane = () => {
    const world = createWorld2({ ...scenario, cover: [], foes: [first] }, 7);
    const { soldier } = world;
    const { gun, ammo } = soldier;
    assert.ok(gun && ammo);
    gun.mag = 3;
    return { world, soldier, gun, ammo };
  };
  const { world, soldier, gun, ammo } = lane();
  const reserve = { ...ammo };
  const stowed = structuredClone(soldier.stowed);
  const hold = { ...NEUTRAL, holdFire: true };
  for (let tick = 0; tick < 11; tick++) step2(world, hold);
  assert.equal(soldier.aim?.target, world.foes[0]?.id);
  assert.equal(soldier.aim?.settle, 0);

  for (let tick = 1; tick <= 72; tick++) {
    step2(world, { ...NEUTRAL, reload: true });
    const event = tick === 1 ? 'reload_start' : tick === 22 ? 'reload_mid' : tick === 72 ? 'reload_done' : null;
    assert.deepEqual(world.events, event ? [{ type: event, weapon: 'insas' }] : [], `tick ${tick}`);
    if (tick < 72) {
      const stage = tick < 22 ? 'start' : tick < 58 ? 'mid' : 'end';
      assert.deepEqual(soldier.action, { k: 'reload', stage, ticksLeft: 72 - tick });
      assert.equal(gun.mag, 3);
      assert.deepEqual(ammo, reserve);
    }
  }
  assert.equal(soldier.action, 'none');
  assert.equal(gun.mag, 21);
  assert.deepEqual(ammo, { ...reserve, '5.56': reserve['5.56'] - 18 });
  assert.deepEqual(soldier.stowed, stowed);
  for (let tick = 0; tick < 11; tick++) step2(world, NEUTRAL);
  assert.equal(gun.shotsFired, 1);
  assert.equal(gun.mag, 20);

  const partial = lane();
  partial.ammo['5.56'] = 5;
  step2(partial.world, { ...hold, reload: true });
  for (let tick = 1; tick < 72; tick++) step2(partial.world, hold);
  assert.equal(partial.gun.mag, 8);
  assert.equal(partial.ammo['5.56'], 0);
  assert.equal(partial.soldier.action, 'none');

  for (const reason of ['full', 'empty reserve', 'busy'] as const) {
    const other = lane();
    if (reason === 'full') other.gun.mag = 20;
    if (reason === 'empty reserve') other.ammo['5.56'] = 0;
    if (reason === 'busy') other.soldier.action = 'roll';
    const { action } = other.soldier;
    const { mag } = other.gun;
    const before = { ...other.ammo };
    step2(other.world, { ...hold, reload: true });
    assert.equal(other.soldier.action, action, reason);
    assert.equal(other.gun.mag, mag, reason);
    assert.deepEqual(other.ammo, before, reason);
    assert.deepEqual(other.world.events, [], reason);
  }
});

test('reload: roll or swap cancels unchanged', async () => {
  const { cancelReload } = await import('../../src/core2/reload.ts');
  const scenario = { ...range(), cover: [], foes: [] };
  const hold = { ...NEUTRAL, holdFire: true };
  const lane = (elapsed: number) => {
    const world = createWorld2(scenario, 7);
    const { soldier } = world;
    const { gun, ammo, stowed } = soldier;
    assert.ok(gun && ammo && stowed?.side);
    const pistol = stowed.side;
    gun.mag = 3;
    pistol.mag = 8;
    for (let tick = 0; tick < elapsed; tick++) step2(world, { ...hold, reload: tick === 0 });
    return { world, soldier, gun, pistol, ammo, reserve: { ...ammo } };
  };

  for (const [elapsed, stage] of [[1, 'start'], [22, 'mid'], [58, 'end'], [71, 'end']] as const) {
    const { world, soldier, gun, pistol, ammo, reserve } = lane(elapsed);
    assert.deepEqual(soldier.action, { k: 'reload', stage, ticksLeft: 72 - elapsed });
    const swap = { ...hold, swap: 'side' } as const;
    step2(world, swap);
    assert.deepEqual(world.events, [{ type: 'reload_cancel', weapon: 'insas' }], `${stage} at ${elapsed}`);
    assert.deepEqual(soldier.action, { k: 'swap', to: 'side', ticksLeft: 11 });
    assert.equal(cancelReload(world), false);
    assert.deepEqual(world.events, [{ type: 'reload_cancel', weapon: 'insas' }]);
    for (let tick = 1; tick < 12; tick++) {
      step2(world, swap);
      assert.deepEqual(world.events, []);
    }
    assert.equal(soldier.gun, pistol);
    assert.equal(soldier.stowed?.long0, gun);
    assert.equal(pistol.mag, 8);
    assert.equal(gun.mag, 3);
    assert.deepEqual(ammo, reserve);
  }

  for (const swap of ['long0', 'long1', 'invalid' as Slot2] as const) {
    const { world, soldier, gun, pistol, ammo, reserve } = lane(71);
    assert.deepEqual(soldier.action, { k: 'reload', stage: 'end', ticksLeft: 1 });
    step2(world, { ...hold, swap });
    assert.deepEqual(world.events, [{ type: 'reload_done', weapon: 'insas' }], swap);
    assert.equal(soldier.gun, gun);
    assert.equal(soldier.stowed?.side, pistol);
    assert.equal(gun.mag, 21);
    assert.equal(pistol.mag, 8);
    assert.deepEqual(ammo, { ...reserve, '5.56': reserve['5.56'] - 18 });
  }

  const canceled = lane(22);
  assert.equal(cancelReload(canceled.world), true);
  assert.equal(cancelReload(canceled.world), false);
  assert.equal(canceled.soldier.action, 'none');
  assert.deepEqual(canceled.world.events.filter(({ type }) => type === 'reload_cancel'), [
    { type: 'reload_cancel', weapon: 'insas' },
  ]);
  assert.equal(canceled.gun.mag, 3);
  assert.deepEqual(canceled.ammo, canceled.reserve);

  const rolled = lane(71);
  assert.deepEqual(rolled.soldier.action, { k: 'reload', stage: 'end', ticksLeft: 1 });
  rolled.soldier.action = 'roll';
  for (let tick = 0; tick < 90; tick++) {
    step2(rolled.world, hold);
    assert.deepEqual(rolled.world.events, []);
  }
  assert.equal(rolled.soldier.action, 'roll');
  assert.equal(rolled.gun.mag, 3);
  assert.deepEqual(rolled.ammo, rolled.reserve);
});

test('reload: one stays in the chamber', async () => {
  const { defaultFireMode2, WEAPONS2, WEAPON_CHAMBER2 } = await import('../../src/core2/data/weapons.ts');
  const { reloadTicks } = await import('../../src/core2/reload.ts');
  const scenario = { ...range(), cover: [], foes: [] };
  const hold = { ...NEUTRAL, holdFire: true };

  const lane = (id: Exclude<WeaponId2, 'khukri'>, loaded: number, stock: number) => {
    const world = createWorld2(scenario, 7);
    const { soldier } = world;
    const cal = WEAPONS2[id].cal;
    const mode = defaultFireMode2(id);
    const { ammo } = soldier;
    assert.ok(cal && mode && ammo);
    ammo[cal] = stock;
    const gun = { id, mode, mag: loaded, bloom: 0, cooldown: 0 };
    soldier.gun = gun;
    return { world, soldier, gun, ammo, cal };
  };

  const check = (id: Exclude<WeaponId2, 'khukri'>, loaded: number, stock: number, after: number) => {
    const { world, soldier, gun, ammo, cal } = lane(id, loaded, stock);
    const before = { ...ammo };
    step2(world, { ...hold, reload: true });
    assert.ok(world.events.some(({ type }) => type === 'reload_start'), id);
    for (let tick = 1; tick < reloadTicks(id); tick++) step2(world, hold);
    assert.ok(world.events.some(({ type }) => type === 'reload_done'), id);
    assert.equal(soldier.action, 'none');
    assert.equal(gun.mag, after, id);
    assert.deepEqual(ammo, { ...before, [cal]: stock - (after - loaded) }, id);
    assert.equal(gun.mag + ammo[cal], loaded + stock, id);
  };

  check('insas', 1, 25, 21);
  check('insas', 0, 25, 20);
  check('insas', 1, 19, 20);
  check('insas', 1, 2, 3);
  check('lmg', 1, 100, 100);

  const chambered = new Set<WeaponId2>(['pistol', 'smg', 'insas', 'ak', 'carbine', 'dmr']);
  const ids = Object.keys(WEAPONS2) as WeaponId2[];
  assert.deepEqual(Object.keys(WEAPON_CHAMBER2).sort(), [...ids].sort());
  for (const id of ids) {
    const keepsRound = chambered.has(id);
    assert.equal(WEAPON_CHAMBER2[id], keepsRound, id);
    if (id === 'khukri') continue;

    const { mag } = WEAPONS2[id];
    check(id, mag - 1, 2, mag + (keepsRound ? 1 : 0));
  }

  for (const loaded of [20, 21]) {
    const { world, soldier, gun, ammo } = lane('insas', loaded, 25);
    const before = { ...ammo };
    step2(world, { ...hold, reload: true });
    assert.deepEqual(world.events, []);
    assert.equal(soldier.action ?? 'none', 'none');
    assert.equal(gun.mag, loaded);
    assert.deepEqual(ammo, before);
  }
});

test('reload: automatic aim during single round loading', async () => {
  const { canFire } = await import('../../src/core2/fire.ts');
  const { WEAPONS2, WEAPON_PER_ROUND2 } = await import('../../src/core2/data/weapons.ts');
  const scenario = range();
  const [first] = scenario.foes;
  assert.ok(first);
  for (const id of ['shotgun', 'sniper', 'insas', 'pistol'] as const) {
    const world = createWorld2({ ...scenario, cover: [], foes: [first] }, 7);
    const { soldier } = world;
    const [foe] = world.foes;
    const cal = WEAPONS2[id].cal;
    assert.ok(foe && soldier.ammo && cal);
    const perRound = id === 'shotgun' || id === 'sniper';
    const swap = id === 'insas';
    const mag = perRound ? 0 : 1;
    soldier.gun = { id, mode: 'single', mag, bloom: 0, cooldown: 0 };
    soldier.ammo[cal] = 5;
    foe.pos = { x: soldier.pos.x, y: soldier.pos.y - 5 };
    foe.surrendered = true;
    step2(world, swap ? { ...NEUTRAL, swap: 'side' } : { ...NEUTRAL, reload: true });
    const { action } = soldier;
    assert.ok(typeof action === 'object' && action.k === (swap ? 'swap' : 'reload'));
    assert.equal(soldier.aim?.target, null);
    foe.surrendered = false;
    step2(world, NEUTRAL);
    assert.ok(world.visible.includes(foe.id));
    assert.equal(soldier.aim?.target, perRound ? foe.id : null, id);
    assert.equal(canFire(soldier), false, id);
    assert.equal(soldier.gun.mag, mag, id);
    assert.ok(!world.events.some(event => event.type === 'shot' || event.type === 'reload_cancel'));
  }

  assert.deepEqual(Object.keys(WEAPON_PER_ROUND2).sort(), Object.keys(WEAPONS2).sort());
  for (const id of Object.keys(WEAPONS2) as WeaponId2[]) {
    assert.equal(WEAPON_PER_ROUND2[id], id === 'shotgun' || id === 'sniper', id);
  }
});

test('reload: single rounds allow firing mid-reload', () => {
  const scenario = range();
  const [first] = scenario.foes;
  assert.ok(first);
  const lane = (id: 'shotgun' | 'sniper', stock: number) => {
    const world = createWorld2({ ...scenario, cover: [], foes: [first] }, 7, {
      settings: { autoReload: false },
    });
    const { soldier } = world;
    const [foe] = world.foes;
    const { ammo } = soldier;
    assert.ok(foe && ammo);
    const cal = id === 'shotgun' ? '12b' : '.338';
    const gun = { id, mode: 'single' as const, mag: 0, bloom: 0, cooldown: 0, shotsFired: 0 };
    soldier.gun = gun;
    ammo[cal] = stock;
    foe.pos = { x: soldier.pos.x, y: soldier.pos.y - 5 };
    foe.hp = 10_000;
    const tick = (holdFire = false) => step2(world, { ...NEUTRAL, reload: world.tick === 0, holdFire });
    return { world, soldier, gun, ammo, cal, foe, tick } as const;
  };

  for (const [id, interval, firstShot] of [['shotgun', 17, 18], ['sniper', 27, 48]] as const) {
    for (const stock of [2, 7]) {
      const { world, soldier, gun, ammo, cal, tick } = lane(id, stock);
      const finish = interval * Math.min(5, stock);
      for (let elapsed = 1; elapsed <= finish; elapsed++) {
        tick(true);
        assert.equal(gun.mag, Math.floor(elapsed / interval), `${id} at tick ${elapsed}`);
        assert.equal(ammo[cal] + gun.mag, stock);
        assert.equal(gun.shotsFired, 0);
        assert.equal(soldier.action === 'none', elapsed === finish);
        assert.equal(world.events.some(e => e.type === 'reload_done'), elapsed === finish);
        assert.ok(!world.events.some(e => e.type === 'reload_cancel'));
      }
    }

    const { world, soldier, gun, ammo, cal, foe, tick } = lane(id, 5);
    for (let elapsed = 1; elapsed < firstShot; elapsed++) {
      tick();
      assert.equal(soldier.aim?.target, foe.id);
      assert.equal(gun.shotsFired, 0);
      assert.equal(gun.mag, elapsed < interval ? 0 : 1);
      assert.ok(!world.events.some(e => e.type === 'reload_cancel'));
    }
    tick();
    const events = world.events.filter(e => e.type === 'reload_cancel' || e.type === 'shot');
    assert.deepEqual(events.map(e => e.type), ['reload_cancel', 'shot']);
    assert.ok(events[1]?.type === 'shot' && events[1].target === foe.id);
    assert.equal(gun.shotsFired, 1);
    assert.equal(soldier.action, 'none');
    for (let i = 0; i < interval; i++) tick();
    assert.equal(gun.mag, 0);
    assert.equal(ammo[cal], 4);
  }

  // Cooldown ends just as the second shell is due. The shot wins that tick.
  const { world, soldier, gun, ammo, tick } = lane('shotgun', 5);
  for (let i = 0; i < 32; i++) tick(true);
  gun.cooldown = 1 / 30;
  tick();
  assert.equal(gun.shotsFired, 0);
  assert.deepEqual(soldier.action, { k: 'reload', stage: 'end', ticksLeft: 1 });
  assert.ok(!world.events.some(e => e.type === 'reload_cancel'));
  tick();
  assert.equal(gun.shotsFired, 1);
  assert.equal(soldier.action, 'none');
  assert.equal(gun.mag, 0);
  assert.equal(ammo['12b'], 4);
});

test('reload: belt cannot be cancelled after half', async () => {
  const { WEAPON_BELT2, WEAPONS2 } = await import('../../src/core2/data/weapons.ts');
  const { cancelReload, reloadTicks } = await import('../../src/core2/reload.ts');
  const scenario = { ...range(), cover: [], foes: [] };
  const hold = { ...NEUTRAL, holdFire: true };
  assert.equal(reloadTicks('lmg'), 180);
  assert.deepEqual(Object.keys(WEAPON_BELT2).sort(), Object.keys(WEAPONS2).sort());
  assert.deepEqual(Object.entries(WEAPON_BELT2).filter(([, belt]) => belt).map(([id]) => id), ['lmg']);

  const lane = (elapsed: number, id: 'lmg' | 'insas' = 'lmg') => {
    const world = createWorld2(scenario, 7);
    const { soldier } = world;
    const { ammo, stowed } = soldier;
    const cal = WEAPONS2[id].cal;
    assert.ok(ammo && cal && stowed?.side);
    const pistol = stowed.side;
    const gun = { id, mode: 'burst' as const, mag: 7, bloom: 0, cooldown: 0 };
    soldier.gun = gun;
    ammo[cal] = 110;
    for (let tick = 0; tick < elapsed; tick++) step2(world, { ...hold, reload: tick === 0 });
    assert.equal(world.tick, elapsed);
    assert.deepEqual(soldier.action, { k: 'reload', stage: 'mid', ticksLeft: reloadTicks(id) - elapsed });
    return { world, soldier, gun, pistol, ammo, reserve: { ...ammo } };
  };

  for (const [elapsed, canCancel] of [[87, true], [90, true], [91, false], [93, false]] as const) {
    const direct = lane(elapsed);
    const action = structuredClone(direct.soldier.action);
    assert.equal(cancelReload(direct.world), canCancel, `direct at tick ${elapsed}`);
    assert.deepEqual(direct.soldier.action, canCancel ? 'none' : action);
    assert.deepEqual(direct.world.events, canCancel ? [{ type: 'reload_cancel', weapon: 'lmg' }] : []);
    assert.equal(direct.gun.mag, 7);
    assert.deepEqual(direct.ammo, direct.reserve);

    const { world, soldier, gun, pistol, ammo, reserve } = lane(elapsed);
    step2(world, { ...hold, swap: 'side' });
    assert.equal(soldier.gun, gun);
    assert.equal(gun.mag, 7);
    assert.deepEqual(ammo, reserve);
    if (canCancel) {
      assert.deepEqual(soldier.action, { k: 'swap', to: 'side', ticksLeft: 11 });
      assert.deepEqual(world.events, [{ type: 'reload_cancel', weapon: 'lmg' }]);
      for (let tick = 0; tick < 11; tick++) step2(world, hold);
      assert.equal(soldier.gun, pistol);
      assert.equal(soldier.stowed?.long0, gun);
      assert.equal(gun.mag, 7);
      assert.deepEqual(ammo, reserve);
    } else {
      assert.deepEqual(soldier.action, { k: 'reload', stage: 'mid', ticksLeft: 179 - elapsed });
      assert.deepEqual(world.events, []);
      while (world.tick < 180) {
        step2(world, hold);
        assert.equal(soldier.hand, 'long0');
        if (world.tick < 180) {
          assert.equal(gun.mag, 7);
          assert.deepEqual(ammo, reserve);
        }
      }
      assert.deepEqual(world.events, [{ type: 'reload_done', weapon: 'lmg' }]);
      assert.equal(soldier.action, 'none');
      assert.equal(gun.mag, 100);
      assert.deepEqual(ammo, { ...reserve, '7.62': reserve['7.62'] - 93 });
      for (let tick = 0; tick < 12; tick++) step2(world, hold);
      assert.equal(soldier.hand, 'long0');
      assert.equal(soldier.action, 'none');
      assert.equal(soldier.gun, gun);
      assert.equal(soldier.stowed?.side, pistol);
    }
  }

  const magazine = lane(37, 'insas');
  assert.equal(cancelReload(magazine.world), true);
  assert.deepEqual(magazine.world.events, [{ type: 'reload_cancel', weapon: 'insas' }]);
  assert.equal(magazine.gun.mag, 7);
  assert.deepEqual(magazine.ammo, magazine.reserve);
});

test('reload: world settings follow difficulty', () => {
  const scenario = range();
  const regular = createWorld2(scenario, 7);
  assert.equal(regular.difficulty, 'jawan');
  assert.deepEqual(regular.settings, { autoReload: true, autoSidearm: false });

  for (const [difficulty, autoReload] of [
    ['rangroot', true], ['jawan', true], ['commando', false], ['sherdil', false],
  ] as const) {
    const world = createWorld2(scenario, 7, { difficulty });
    assert.equal(world.difficulty, difficulty);
    assert.deepEqual(world.settings, { autoReload, autoSidearm: false });
    assert.notEqual(world.settings, regular.settings);
  }

  const off = createWorld2(scenario, 7, { settings: { autoReload: false } });
  assert.equal(off.difficulty, 'jawan');
  assert.deepEqual(off.settings, { autoReload: false, autoSidearm: false });
  assert.deepEqual(createWorld2(scenario, 7, { difficulty: 'sherdil', settings: { autoReload: true } }).settings,
    { autoReload: true, autoSidearm: false });
  assert.deepEqual(createWorld2(scenario, 7, { difficulty: 'rangroot', settings: { autoSidearm: true } }).settings,
    { autoReload: true, autoSidearm: true });

  const settings = { autoReload: false, autoSidearm: true };
  const first = createWorld2(scenario, 7, { difficulty: 'rangroot', settings });
  const second = createWorld2(scenario, 7, { difficulty: 'rangroot', settings });
  assert.notEqual(first.settings, settings);
  assert.notEqual(first.settings, second.settings);
  settings.autoSidearm = false;
  assert.deepEqual(first.settings, { autoReload: false, autoSidearm: true });
  first.settings.autoReload = true;
  assert.deepEqual(settings, { autoReload: false, autoSidearm: false });
  assert.deepEqual(second.settings, { autoReload: false, autoSidearm: true });
  assert.deepEqual(regular.settings, { autoReload: true, autoSidearm: false });
});

test('reload: auto reload follows the setting', () => {
  const scenario = range();
  const [first] = scenario.foes;
  assert.ok(first);
  const hold = { ...NEUTRAL, holdFire: true };

  const shootDry = (options?: Parameters<typeof createWorld2>[2], stock = 90) => {
    const world = createWorld2({ ...scenario, cover: [], foes: [first] }, 7, options);
    const { soldier } = world;
    const { gun, ammo } = soldier;
    assert.ok(gun && ammo);
    gun.mag = 1;
    ammo['5.56'] = stock;
    for (let tick = 1; tick < 11; tick++) {
      step2(world, NEUTRAL);
      assert.deepEqual(world.events, []);
      assert.equal(gun.mag, 1);
    }
    step2(world, NEUTRAL);
    assert.equal(world.tick, 11);
    assert.equal(world.events.filter(({ type }) => type === 'shot').length, 1);
    assert.deepEqual(world.events.filter(({ type }) => type === 'dry'), [{ type: 'dry', weapon: 'insas' }]);
    assert.ok(!world.events.some(({ type }) => type === 'reload_start'));
    assert.equal(soldier.action ?? 'none', 'none');
    assert.equal(gun.mag, 0);
    assert.equal(ammo['5.56'], stock);
    return { world, soldier, gun, ammo };
  };

  for (const [options, automatic] of [
    [undefined, true],
    [{ difficulty: 'rangroot' }, true],
    [{ difficulty: 'commando' }, false],
    [{ difficulty: 'jawan', settings: { autoReload: false } }, false],
    [{ difficulty: 'sherdil', settings: { autoReload: true } }, true],
  ] as const) {
    const { world, soldier, gun, ammo } = shootDry(options);
    step2(world, hold);
    assert.equal(world.tick, 12);
    assert.equal(gun.mag, 0);
    assert.equal(ammo['5.56'], 90);
    if (automatic) {
      assert.deepEqual(world.events, [{ type: 'reload_start', weapon: 'insas' }]);
      assert.deepEqual(soldier.action, { k: 'reload', stage: 'start', ticksLeft: 71 });
      for (let tick = 0; tick < 71; tick++) step2(world, hold);
      assert.deepEqual(world.events, [{ type: 'reload_done', weapon: 'insas' }]);
      assert.equal(gun.mag, 20);
      assert.equal(ammo['5.56'], 70);
    } else {
      assert.deepEqual(world.events, []);
      assert.equal(soldier.action ?? 'none', 'none');
      for (let tick = 0; tick < 15; tick++) {
        step2(world, NEUTRAL);
        assert.deepEqual(world.events, []);
        assert.equal(gun.mag, 0);
      }
      step2(world, { ...hold, reload: true });
      assert.deepEqual(world.events, [{ type: 'reload_start', weapon: 'insas' }]);
      assert.deepEqual(soldier.action, { k: 'reload', stage: 'start', ticksLeft: 71 });
    }
  }

  const noReserve = shootDry(undefined, 0);
  step2(noReserve.world, { ...hold, reload: true });
  assert.deepEqual(noReserve.world.events, []);
  assert.equal(noReserve.soldier.action ?? 'none', 'none');
  assert.equal(noReserve.gun.mag, 0);
  assert.equal(noReserve.ammo['5.56'], 0);

  const swapped = shootDry();
  step2(swapped.world, { ...hold, swap: 'side' });
  assert.deepEqual(swapped.world.events, []);
  assert.deepEqual(swapped.soldier.action, { k: 'swap', to: 'side', ticksLeft: 11 });
  for (let tick = 0; tick < 11; tick++) step2(swapped.world, hold);
  assert.equal(swapped.soldier.gun?.id, 'pistol');
  assert.equal(swapped.soldier.gun?.mag, 13);
  assert.equal(swapped.soldier.stowed?.long0, swapped.gun);
  assert.equal(swapped.gun.mag, 0);
  assert.equal(swapped.ammo['5.56'], 90);
  assert.equal(swapped.soldier.action, 'none');
});

test('reload: low magazine warns once', async () => {
  const { defaultFireMode2, WEAPONS2 } = await import('../../src/core2/data/weapons.ts');
  const { ready } = await import('../../src/core2/fire.ts');
  const scenario = range();
  const [first] = scenario.foes;
  assert.ok(first);
  const lane = (id: 'insas' | 'shotgun' | 'ubgl' | 'rocket', loaded = WEAPONS2[id].mag) => {
    const foe = { ...first, pos: { x: scenario.soldier.x, y: scenario.soldier.y - 5 } };
    const world = createWorld2({ ...scenario, cover: [], foes: [foe] }, 7, { settings: { autoReload: false } });
    const [target] = world.foes;
    const mode = defaultFireMode2(id);
    assert.ok(target && mode);
    target.hp = 10_000;
    const gun = { id, mode, mag: loaded, bloom: 0, cooldown: 0 };
    world.soldier.gun = gun;
    return { world, gun };
  };

  const drain = ({ world, gun }: ReturnType<typeof lane>, warningAt: number) => {
    const initial = gun.mag;
    let fired = 0, warnings = 0, dry = 0;
    for (let tick = 0; tick < 240; tick++) {
      const before = gun.mag;
      step2(world, NEUTRAL);
      const shots = world.events.filter(({ type }) => type === 'shot').length;
      const low = world.events.filter(({ type }) => type === 'low_mag');
      assert.equal(gun.mag, before - shots);
      assert.deepEqual(low, before > warningAt && gun.mag <= warningAt
        ? [{ type: 'low_mag', weapon: gun.id, left: warningAt }] : []);
      fired += shots;
      warnings += low.length;
      dry += world.events.filter(({ type }) => type === 'dry').length;
    }
    assert.equal(fired, initial);
    assert.equal(gun.mag, 0);
    assert.equal(dry, 1);
    assert.equal(warnings, initial > warningAt ? 1 : 0);
  };

  const insas = lane('insas');
  drain(insas, 5);
  let finished = 0;
  for (let tick = 0; tick < 72; tick++) {
    step2(insas.world, { ...NEUTRAL, holdFire: true, reload: tick === 0 });
    finished += insas.world.events.filter(({ type }) => type === 'reload_done').length;
    assert.ok(!insas.world.events.some(({ type }) => type === 'low_mag'));
  }
  assert.equal(finished, 1);
  assert.equal(insas.gun.mag, 20);
  drain(insas, 5);
  drain(lane('shotgun'), 1);
  drain(lane('shotgun', 1), 1);

  for (const id of ['ubgl', 'rocket'] as const) {
    const { world, gun } = lane(id);
    assert.equal(gun.mag, 1);
    for (let tick = 0; tick < 30; tick++) {
      step2(world, NEUTRAL);
      assert.ok(!world.events.some(({ type }) => type === 'low_mag'));
    }
    assert.equal(ready(world), true);
  }
});

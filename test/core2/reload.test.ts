import assert from 'node:assert/strict';
import { test } from 'node:test';
import { NEUTRAL } from '../../src/core2/bot2.ts';
import { range } from '../../src/core2/scenarios/range.ts';
import { step2 } from '../../src/core2/step.ts';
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
  assert.equal(gun.mag, 20);
  assert.deepEqual(ammo, { ...reserve, '5.56': reserve['5.56'] - 17 });
  assert.deepEqual(soldier.stowed, stowed);
  for (let tick = 0; tick < 11; tick++) step2(world, NEUTRAL);
  assert.equal(gun.shotsFired, 1);
  assert.equal(gun.mag, 19);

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

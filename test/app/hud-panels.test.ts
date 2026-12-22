import assert from 'node:assert/strict';
import test from 'node:test';
import { createCanvas } from '@napi-rs/canvas';
import { DT, WEAPON_IDS } from '../../src/core/data/arsenal.ts';
import { STRINGS, tr } from '../../src/core/data/strings.ts';
import { fxNew, fxStep, type Ctx } from '../../src/render/draw.ts';
import { drawRadio, powerRows, weaponSlots } from '../../src/render/field-panels.ts';

test('hud: power timers list active ones', () => {
  const active = powerRows({ gussa: 0.01, goli: 0, reveal: 2.3, tiranga: 6 });
  assert.deepEqual(active.map(({ key, seconds }) => [key, seconds]), [['gussa', 1], ['roshni', 3], ['tiranga', 6]]);
  for (const row of active) assert.match(row.colour, /^#[a-f\d]{6}$/i);
  assert.equal(powerRows({ gussa: 0, goli: 1, reveal: -0.01, tiranga: 0 })[0]?.key, 'goli');
  assert.deepEqual(powerRows({ gussa: 0, goli: 0, reveal: 0, tiranga: 0 }), []);
});

test('hud: radio lasts four seconds', () => {
  const fx = fxNew();
  fxStep(fx, [{ type: 'radio', key: 'm9.start' }]);
  assert.deepEqual(fx.radio, { key: 'm9.start', age: 0 });
  for (let tick = 1; tick < 4 / DT; tick++) fxStep(fx, []);
  assert.equal(fx.radio?.age, 119 * DT);

  const c = createCanvas(720, 1280).getContext('2d') as unknown as Ctx;
  const draws: string[] = [];
  c.fillText = (line) => { draws.push(line); };
  const keys = Object.keys(STRINGS).filter((key) => /^m\d+\.(start|mid)$/.test(key));
  assert.ok(keys.length > 0);
  for (const key of keys) {
    for (const lang of [tr(0), tr(1), tr(2)]) {
      draws.length = 0;
      drawRadio(c, { ...fx, radio: { key, age: 0 } }, lang, 1024);
      assert.equal(draws[0], lang('radio.tag'));
      assert.ok(draws.length >= 2 && draws.length <= 3, key);
      assert.equal(draws.slice(1).join(' '), lang(key), key);
    }
  }

  fxStep(fx, []);
  assert.equal(fx.radio, null);
});

test('hud: weapon slots show owned weapons', () => {
  const player = { weapons: { insas: 2, lmg: 0, sniper: 1, grenade: 4, mortar: 3, bofors: 8, bayonet: 1 } };
  for (const lang of [tr(0), tr(1), tr(2)]) {
    for (const id of WEAPON_IDS) {
      const key = `hud.weapon.${id}`;
      assert.ok(lang(key).length > 0);
      assert.notEqual(lang(key), key);
      assert.ok(lang(key).length < 12);
    }
    const slots = weaponSlots(player, lang);
    assert.deepEqual(slots, [
      { name: lang('hud.weapon.insas'), level: 2 },
      { name: lang('hud.weapon.sniper'), level: 1 },
      { name: lang('hud.weapon.grenade'), level: 4 },
      { name: lang('hud.weapon.mortar'), level: 3 },
    ]);
    const onlyBayonet = { weapons: { insas: 0, lmg: 0, sniper: 0, grenade: 0, mortar: 0, bofors: 0, bayonet: 6 } };
    assert.deepEqual(weaponSlots(onlyBayonet, lang), [{ name: lang('hud.weapon.bayonet'), level: 6 }]);
  }
});

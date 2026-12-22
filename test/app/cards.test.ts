import { readFileSync } from 'node:fs';
import { createCanvas } from '@napi-rs/canvas';
import { drawCards } from '../../src/app/card-face.ts';
import { cardSounds, choiceViews, describe, keyCard, numberLine } from '../../src/app/cards.ts';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { PASSIVE_IDS, SAATHI_ORDER, WEAPON_IDS } from '../../src/core/data/arsenal.ts';
import { loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { STRINGS, tr } from '../../src/core/data/strings.ts';
import { createWorld, step } from '../../src/core/sim.ts';

test('cards: world is frozen until a pick', () => {
  const world = createWorld(missionById(3), 1, loadoutFor([], 0));
  world.status = 'choosing';
  world.choices = [
    { kind: 'weapon', id: 'insas', toLevel: 2 },
    { kind: 'passive', id: 'helmet', toLevel: 1 },
    { kind: 'heal' },
  ];
  assert.ok(world.enemies.length > 0);
  const before = structuredClone(world);

  for (let tick = 0; tick < 20; tick++) step(world, { mx: 1, my: 0, pick: -1 });
  assert.equal(world.tick, before.tick);
  assert.deepEqual(world.p.pos, before.p.pos);
  assert.deepEqual(world.enemies, before.enemies);
  assert.deepEqual(world, before);

  step(world, { mx: 1, my: 0, pick: 0 });
  assert.equal(world.status, 'playing');
  assert.equal(world.p.weapons.insas, 2);
  assert.deepEqual(world.choices, []);
});

test('cards: every card has a name in three languages', () => {
  const ids = [...WEAPON_IDS, ...PASSIVE_IDS, ...SAATHI_ORDER.map(kind => `saathi.${kind}`), 'squad', 'heal'];
  assert.equal(ids.length, 16);
  for (const id of ids) {
    const key = `card.name.${id}`;
    const row = STRINGS[key];
    assert.equal(row?.length, 3, key);
    assert.ok(row?.every(label => label.trim().length > 0), key);
  }
});

test('cards: number labels exist', () => {
  const ids = ['damage', 'wait', 'count', 'area', 'pierce', 'range', 'guard', 'maxhp', 'regen', 'heal', 'power'];
  for (const id of ids) {
    const key = `card.num.${id}`;
    const row = STRINGS[key];
    assert.equal(row?.length, 3, key);
    assert.ok(row?.every(label => label.trim().length > 0), key);
  }
});

test('cards: three cards are written with names, tags and actual values', () => {
  const w = createWorld(missionById(1), 4, loadoutFor([], 0));
  w.p.hp = 80;
  const views = [
    describe({ kind: 'weapon', id: 'insas', toLevel: 2 }, w),
    describe({ kind: 'passive', id: 'helmet', toLevel: 1 }, w),
    describe({ kind: 'heal' }, w),
  ];
  const ctx = createCanvas(720, 1280).getContext('2d') as unknown as CanvasRenderingContext2D;
  const drawn: string[] = [];
  ctx.fillText = value => { drawn.push(value); };
  for (const language of [0, 1, 2] as const) {
    const t = tr(language);
    drawn.length = 0;
    drawCards(ctx, views, t);
    assert.ok(drawn.includes(t('card.title')));
    assert.ok(drawn.includes(t('card.new')));
    assert.ok(drawn.includes(t('hud.level') + ' 2'));
    assert.ok(drawn.includes('+20'));
    for (const view of views) {
      assert.ok(drawn.includes(t(view.nameKey)));
      for (const row of view.numbers) assert.ok(drawn.includes(numberLine(row, t)));
    }
  }
});

test('cards: keys one two three are development shortcuts only', () => {
  for (const [i, key] of ['1', '2', '3'].entries()) {
    assert.equal(keyCard(key, true), i);
    assert.equal(keyCard(key, false), null);
  }
  for (const key of ['0', '4', '01', '', 'Escape']) assert.equal(keyCard(key, true), null);
  assert.match(readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8'), /selectUpgrade\(keyCard\(e.key, dev\)\)/);
});

test('cards: sounds once on open and once on pick', () => {
  const states = ['playing', 'playing', 'choosing', 'choosing', 'playing', 'playing', 'won'] as const;
  const sounds = states.slice(1).map((after, i) => cardSounds(states[i]!, after));
  assert.deepEqual(sounds, [null, 'levelup', null, 'card', null, null]);
  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.match(main, /cardSounds\(was, world.status\)/);
  assert.match(main, /event.type !== 'levelup'/);
});

test('cards: padding cannot spend an upgrade on a full-health heal', () => {
  const w = createWorld(missionById(1), 29, loadoutFor([], 0));
  w.choices = [{ kind: 'weapon', id: 'insas', toLevel: 2 }, { kind: 'heal' }, { kind: 'heal' }];
  const before = structuredClone(w.choices);
  assert.deepEqual(choiceViews(w).map(v => v.icon), ['insas']);
  assert.deepEqual(w.choices, before);
  w.p.hp -= 1;
  assert.deepEqual(choiceViews(w).map(v => v.icon), ['insas', 'heal']);
  w.choices[0] = { kind: 'heal' };
  assert.deepEqual(choiceViews(w).map(v => v.icon), ['heal']);
  w.p.hp = w.p.maxHp;
  assert.deepEqual(choiceViews(w).map(v => v.icon), ['heal']);
});

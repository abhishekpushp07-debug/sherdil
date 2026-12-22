import { joshNeed } from '../../src/core/data/arsenal.ts';
import { applyChoice, checkLevelUp } from '../../src/core/levelup.ts';
import { cardBoxes, chooseCard, tickCards } from '../../src/app/card-selection.ts';
import { readFileSync } from 'node:fs';
import { createCanvas } from '@napi-rs/canvas';
import { drawCards } from '../../src/app/card-face.ts';
import { cardPose, cardSounds, choiceViews, describe, keyCard, numberLine } from '../../src/app/cards.ts';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { PASSIVE_IDS, SAATHI_ORDER, WEAPON_IDS } from '../../src/core/data/arsenal.ts';
import { loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { STRINGS, tr } from '../../src/core/data/strings.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import { drawIcon } from '../../src/render/icons.ts';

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

function checkCardLabels(keys: readonly string[], maxLength = 30): void {
  const design = JSON.parse(readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8')) as {
    strings: Record<string, readonly string[]>;
  };
  for (const key of keys) {
    const row = STRINGS[key];
    assert.equal(row?.length, 3, key);
    assert.ok(row?.every(label => label.trim().length > 0 && label.length < maxLength), key);
    assert.deepEqual(design.strings[key], row, key);
  }
}

test('strings: passive stats', () => {
  checkCardLabels(['card.num.guard', 'card.num.maxhp', 'card.num.regen']);
});

test('strings: squad level line', () => checkCardLabels(['card.name.squad', 'card.num.power']));

test('strings: saathi numbers', () => {
  checkCardLabels(['card.num.damage', 'card.num.count', 'card.num.heal', 'card.num.regen'], 32);
});

test('cards: passive totals', () => {
  const world = createWorld(missionById(1), 9, loadoutFor([], 0));
  applyChoice(world, { kind: 'passive', id: 'jacket', toLevel: 1 });
  applyChoice(world, { kind: 'passive', id: 'dawai', toLevel: 4 });
  applyChoice(world, { kind: 'passive', id: 'helmet', toLevel: 1 });
  applyChoice(world, { kind: 'passive', id: 'helmet', toLevel: 2 });

  assert.equal(describe({ kind: 'passive', id: 'jacket', toLevel: 2 }, world).numbers[0]?.to, 16);
  assert.equal(describe({ kind: 'passive', id: 'helmet', toLevel: 3 }, world).numbers[0]?.to, 160);
  assert.equal(describe({ kind: 'passive', id: 'dawai', toLevel: 5 }, world).numbers[0]?.to, 2);
});

test('cards: passive now and next', () => {
  const world = createWorld(missionById(1), 9, loadoutFor([], 0));
  const cases = [
    { id: 'jacket', from: 16, to: 24 },
    { id: 'helmet', from: 140, to: 160 },
    { id: 'dawai', from: 0.8, to: 1.2 },
  ] as const;
  for (const { id, from, to } of cases) {
    applyChoice(world, { kind: 'passive', id, toLevel: 1 });
    applyChoice(world, { kind: 'passive', id, toLevel: 2 });
    const row = describe({ kind: 'passive', id, toLevel: 3 }, world).numbers[0];
    assert.equal(row?.from, from, id);
    assert.equal(row?.to, to, id);
  }
});

test('cards: pose grows the pick and drops the others', () => {
  assert.deepEqual(cardPose(-1, 0, 1), { scale: 1, dy: 0, alpha: 1 });
  assert.deepEqual(cardPose(120, 1, 1), { scale: 1.06, dy: 0, alpha: 1 });
  assert.deepEqual(cardPose(120, 2, 1), { scale: 1, dy: 22, alpha: 0 });
  assert.deepEqual(cardPose(120, 0, -1), { scale: 1, dy: 0, alpha: 1 });

  const world = createWorld(missionById(1), 9, loadoutFor([], 0));
  const views = PASSIVE_IDS.map(id => describe({ kind: 'passive', id, toLevel: 1 }, world));
  const c = createCanvas(720, 1280).getContext('2d') as unknown as CanvasRenderingContext2D;
  const drawn: { centerX: number; centerY: number; w: number; alpha: number }[] = [];
  const rounded = c.roundRect.bind(c);
  c.roundRect = (x, y, w, h, radius) => {
    if (w === 600 && h === 190) {
      const { a, d, e, f } = c.getTransform();
      drawn.push({ centerX: a * (x + w / 2) + e, centerY: d * (y + h / 2) + f, w: w * a, alpha: c.globalAlpha });
    }
    rounded(x, y, w, h, radius);
  };
  const chosen = tickCards(chooseCard({ kind: 'idle' }, 1), 60).state;
  assert.equal(chosen.kind, 'chosen');
  drawCards(c, views, tr(2), chosen.index, chosen.elapsed);
  assert.equal(drawn.length, 3);
  for (const [index, rect] of cardBoxes().entries()) {
    const pose = cardPose(chosen.elapsed, index, chosen.index);
    const actual = drawn[index]!;
    assert.ok(Math.abs(actual.centerX - (rect.x + rect.w / 2)) < 0.001);
    assert.ok(Math.abs(actual.centerY - (rect.y + rect.h / 2 + pose.dy)) < 0.001);
    assert.ok(Math.abs(actual.w - rect.w * pose.scale) < 0.001);
    assert.ok(Math.abs(actual.alpha - pose.alpha) < 0.004);
  }
  assert.equal(c.globalAlpha, 1);
});

test('cards: passive icons stay clear of text', () => {
  const world = createWorld(missionById(1), 9, loadoutFor([], 0));
  const views = PASSIVE_IDS.map(id => describe({ kind: 'passive', id, toLevel: 1 }, world));
  const c = createCanvas(720, 1280).getContext('2d') as unknown as CanvasRenderingContext2D;
  const textLeft: { x: number; y: number }[] = [];
  c.fillText = (value, x, y) => {
    const width = c.measureText(value).width;
    textLeft.push({ x: c.textAlign === 'center' ? x - width / 2 : x, y });
  };
  drawCards(c, views, tr(2));

  for (const [index, view] of views.entries()) {
    const card = cardBoxes()[index];
    assert.ok(card);
    const iconX = card.x + 16;
    const iconY = card.y + 13;
    const size = 94;
    const icon = createCanvas(size, size).getContext('2d') as unknown as CanvasRenderingContext2D;
    drawIcon(icon, view.icon, 0, 0, size);
    const want = icon.getImageData(10, 10, 74, 74).data;
    const actual = c.getImageData(iconX + 10, iconY + 10, 74, 74).data;
    // Translated canvas gradients can differ by one channel value.
    assert.ok(actual.every((value, offset) => Math.abs(value - want[offset]!) <= 2), view.icon);
    const nearbyText = textLeft.filter(({ y }) => y >= iconY && y <= iconY + size);
    assert.ok(nearbyText.length > 0);
    assert.ok(nearbyText.every(({ x }) => x >= iconX + size), view.icon);
  }
});

test('cards: saathi add and squad', () => {
  const world = createWorld(missionById(1), 9, loadoutFor([], 0));
  const choice = { kind: 'saathi', add: 'rifle', toLevel: 1 } as const;
  const add = describe(choice, world);
  assert.equal(add.nameKey, 'card.name.saathi.rifle');
  assert.equal(add.icon, 'rifle');
  assert.deepEqual(add.tag, { kind: 'new' });

  applyChoice(world, choice);
  applyChoice(world, { kind: 'saathi', add: null, toLevel: 2 });
  const squad = describe({ kind: 'saathi', add: null, toLevel: 3 }, world);
  assert.equal(squad.nameKey, 'card.name.squad');
  assert.deepEqual(squad.tag, { kind: 'level', level: 3 });
  assert.deepEqual(squad.numbers, [{ key: 'card.num.power', from: 125, to: 150, unit: '%' }]);
});

test('cards: saathi rounds and heal', () => {
  const world = createWorld(missionById(1), 9, loadoutFor([], 0));
  const gunner = describe({ kind: 'saathi', add: 'gunner', toLevel: 1 }, world);
  assert.equal(gunner.numbers.find(row => row.key === 'card.num.damage')?.to, 7);
  assert.equal(gunner.numbers.find(row => row.key === 'card.num.count')?.to, 3);

  applyChoice(world, { kind: 'saathi', add: null, toLevel: 3 });
  const medic = describe({ kind: 'saathi', add: 'medic', toLevel: 1 }, world);
  assert.equal(medic.numbers.find(row => row.key === 'card.num.damage')?.to, 9);
  assert.equal(medic.numbers.find(row => row.key === 'card.num.regen')?.to, 1.8);
  assert.ok(!medic.numbers.some(row => row.key === 'card.num.count'));
  const strongerGunner = describe({ kind: 'saathi', add: 'gunner', toLevel: 1 }, world);
  assert.equal(strongerGunner.numbers.find(row => row.key === 'card.num.count')?.to, 3);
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
  assert.doesNotMatch(main, /cardSounds\(was, world.status\)/);
  assert.equal(main.match(/soundFor\(event\)/g)?.length, 1);
  assert.equal(main.match(/watch\(soundMemory, world\)/g)?.length, 1);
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

test('cards: ten picks in a row apply ten upgrades despite repeated taps', () => {
  const w = createWorld(missionById(10), 18, loadoutFor([1, 2, 3, 4, 5, 6, 7, 8, 9], 27));
  let picks = 0;
  for (let i = 0; i < 10; i++) {
    w.p.xp = joshNeed(w.p.level);
    checkLevelUp(w);
    assert.equal(w.status, 'choosing');
    const idle = { kind: 'idle' } as const;
    assert.equal(chooseCard(idle, 1, 199), idle);
    const first = chooseCard(idle, 0, 200);
    const double = chooseCard(first, 1, 213);
    assert.equal(double, first);
    const chosen = tickCards(double, 120);
    assert.equal(chosen.pick, 0);
    assert.equal(tickCards(chosen.state, 1000).pick, null);
    step(w, { mx: 0, my: 0, pick: chosen.pick });
    assert.equal(w.status, 'playing');
    picks++;
  }
  const sum = (levels: Record<string, number>) => Object.values(levels).reduce((a, b) => a + b, 0);
  assert.equal(sum(w.p.weapons) - 1 + sum(w.p.passives) + w.saathi.length + w.saathiLevel - 1, 10);
  assert.equal(picks, 10);
  assert.equal(w.tick, 0);
});

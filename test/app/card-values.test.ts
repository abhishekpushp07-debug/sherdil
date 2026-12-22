import assert from 'node:assert/strict';
import test from 'node:test';
import { describe, numberLine } from '../../src/app/cards.ts';
import { MAX_SAATHI_LEVEL, MAX_WEAPON_LEVEL, PASSIVES, PASSIVE_IDS, SAATHI, SAATHI_ORDER, WEAPONS, WEAPON_IDS } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { STRINGS, tr } from '../../src/core/data/strings.ts';
import { applyChoice } from '../../src/core/levelup.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { Choice } from '../../src/core/types.ts';

function worldForCards() {
  return createWorld(missionById(1), 42, expectedLoadout(1));
}

test('cards: describe gives name, tag and text', () => {
  const world = worldForCards();
  const before = structuredClone(world);
  const frame = ({ icon, nameKey, tag, textKey }: ReturnType<typeof describe>) => ({ icon, nameKey, tag, textKey });
  assert.deepEqual(frame(describe({ kind: 'weapon', id: 'lmg', toLevel: 1 }, world)), {
    icon: 'lmg', nameKey: 'card.name.lmg', tag: { kind: 'new' }, textKey: 'card.lmg',
  });
  assert.deepEqual(frame(describe({ kind: 'weapon', id: 'insas', toLevel: 2 }, world)), {
    icon: 'insas', nameKey: 'card.name.insas', tag: { kind: 'level', level: 2 }, textKey: 'card.insas',
  });
  assert.deepEqual(frame(describe({ kind: 'passive', id: 'helmet', toLevel: 1 }, world)), {
    icon: 'helmet', nameKey: 'card.name.helmet', tag: { kind: 'new' }, textKey: 'card.helmet',
  });
  assert.deepEqual(frame(describe({ kind: 'saathi', add: 'rifle', toLevel: 1 }, world)), {
    icon: 'rifle', nameKey: 'card.name.saathi.rifle', tag: { kind: 'new' }, textKey: 'card.saathi.rifle',
  });
  assert.deepEqual(frame(describe({ kind: 'saathi', add: null, toLevel: 2 }, world)), {
    icon: 'squad', nameKey: 'card.name.squad', tag: { kind: 'level', level: 2 }, textKey: 'card.saathi.up',
  });
  assert.deepEqual(frame(describe({ kind: 'heal' }, world)), {
    icon: 'heal', nameKey: 'card.name.heal', tag: { kind: 'heal' }, textKey: 'card.heal',
  });
  assert.deepEqual(world, before);
});

test('cards: weapon numbers for every level', () => {
  const world = worldForCards();
  for (const id of WEAPON_IDS) {
    for (let level = 1; level <= MAX_WEAPON_LEVEL; level++) {
      world.p.weapons[id] = level - 1;
      const rows = describe({ kind: 'weapon', id, toLevel: level }, world).numbers;
      const stats = WEAPONS[id].levels[level - 1]!;
      const before = WEAPONS[id].levels[level - 2];
      const expected = new Map([
        ['card.num.damage', [before?.damage, stats.damage]],
        ['card.num.wait', [before?.cooldown, stats.cooldown]],
        ['card.num.count', [before?.count, stats.count]],
      ]);
      if (before) {
        expected.set('card.num.area', [before.area, stats.area]);
        expected.set('card.num.pierce', [before.pierce, stats.pierce]);
        for (const [key, [from, to]] of expected) {
          if (from === to) expected.delete(key);
        }
      }
      const message = `${id} level ${level}`;
      assert.ok(rows.length > 0, message);
      assert.equal(rows.length, expected.size, message);
      for (const row of rows) {
        assert.deepEqual([row.from, row.to], expected.get(row.key), message);
        expected.delete(row.key);
      }
    }
  }
});

test('cards: passive numbers for every level', () => {
  const world = worldForCards();
  const expected = {
    jacket: { key: 'card.num.guard', values: [0, 8, 16, 24, 32, 40], unit: '%' },
    helmet: { key: 'card.num.maxhp', values: [117, 137, 157, 177, 197, 217] },
    dawai: { key: 'card.num.regen', values: [0, 0.4, 0.8, 1.2, 1.6, 2], unit: '/s' },
  };
  for (const id of PASSIVE_IDS) {
    const { values, ...label } = expected[id];
    for (let level = 1; level <= PASSIVES[id].maxLevel; level++) {
      world.p.passives[id] = level - 1;
      world.p.maxHp = 117 + 20 * (level - 1);
      const rows = describe({ kind: 'passive', id, toLevel: level }, world).numbers;
      assert.deepEqual(rows, [{ ...label, from: values[level - 1], to: values[level] }]);
    }
  }
});

test('cards: saathi numbers', () => {
  const world = worldForCards();
  for (let level = 1; level <= MAX_SAATHI_LEVEL; level++) {
    world.saathiLevel = level;
    const percent = 100 + 25 * (level - 1);
    for (const add of SAATHI_ORDER) {
      const { damage, cooldown, range, shots, heal } = SAATHI[add];
      const expected = [
        { key: 'card.num.damage', to: damage * percent / 100 },
        { key: 'card.num.wait', to: cooldown, unit: 's' },
        { key: 'card.num.range', to: range },
      ];
      if (shots > 1) expected.splice(1, 0, { key: 'card.num.count', to: shots });
      if (heal > 0) expected.push({ key: 'card.num.regen', to: heal * percent / 100, unit: '/s' });
      assert.deepEqual(describe({ kind: 'saathi', add, toLevel: level }, world).numbers, expected);
    }
    if (level < MAX_SAATHI_LEVEL) {
      assert.deepEqual(describe({ kind: 'saathi', add: null, toLevel: level + 1 }, world).numbers, [
        { key: 'card.num.power', from: percent, to: percent + 25, unit: '%' },
      ]);
    }
  }
});

test('cards: heal stops at the maximum', () => {
  const world = worldForCards();
  world.p.maxHp = 120;
  for (const [hp, after] of [[10, 35], [112.8, 120], [120, 120]] as const) {
    world.p.hp = hp;
    const choice = { kind: 'heal' } as const;
    const rows = describe(choice, world).numbers;
    assert.equal(world.p.hp, hp);
    assert.deepEqual(rows, [{ key: 'card.num.heal', from: Math.round(hp), to: after }]);
    applyChoice(world, choice);
    assert.equal(world.p.hp, after);
  }
});

test('cards: number line reads old arrow new', () => {
  const english = tr(2);
  assert.equal(numberLine({ key: 'card.num.wait', from: 0.42, to: 0.39, unit: 's' }, english), 'Wait 0.42 → 0.39s');
  assert.equal(numberLine({ key: 'card.num.guard', from: 0, to: 8, unit: '%' }, english), 'Damage blocked 0 → 8%');
  assert.equal(numberLine({ key: 'card.num.regen', to: 1.2, unit: '/s' }, english), 'Health recovery 1.2/s');
  for (const [lang, guard, regen] of [
    [0, 'Roka gaya nuksan 8 → 16%', 'Sehat ki bharpai 0.4 → 0.8/s'],
    [1, 'रोका गया नुकसान 8 → 16%', 'सेहत की भरपाई 0.4 → 0.8/s'],
  ] as const) {
    assert.equal(numberLine({ key: 'card.num.guard', from: 8, to: 16, unit: '%' }, tr(lang)), guard);
    assert.equal(numberLine({ key: 'card.num.regen', from: 0.4, to: 0.8, unit: '/s' }, tr(lang)), regen);
  }
  assert.equal(numberLine({ key: 'card.num.damage', to: 24.00 }, english), 'Damage 24');
});

test('cards: every possible card is complete', () => {
  const world = worldForCards();
  const complete = (choice: Choice) => {
    const view = describe(choice, world);
    const message = JSON.stringify(choice);
    assert.ok(view.icon, message);
    assert.ok(view.numbers.length > 0, message);
    const keys = [view.nameKey, view.textKey, ...view.numbers.map((row) => row.key)];
    if (view.tag.kind === 'new') keys.push('card.new');
    if (view.tag.kind === 'level') keys.push('hud.level');
    for (const key of keys) {
      const values = STRINGS[key];
      assert.equal(values?.length, 3, key);
      for (const value of values ?? []) assert.ok(value.trim(), key);
    }
    for (const row of view.numbers) {
      assert.ok(Number.isFinite(row.to), message);
      if ('from' in row) assert.ok(Number.isFinite(row.from), message);
    }
  };

  for (const id of WEAPON_IDS) {
    for (let toLevel = 1; toLevel <= MAX_WEAPON_LEVEL; toLevel++) {
      world.p.weapons[id] = toLevel - 1;
      complete({ kind: 'weapon', id, toLevel });
    }
  }
  for (const id of PASSIVE_IDS) {
    for (let toLevel = 1; toLevel <= PASSIVES[id].maxLevel; toLevel++) {
      world.p.passives[id] = toLevel - 1;
      complete({ kind: 'passive', id, toLevel });
    }
  }
  for (const add of SAATHI_ORDER) complete({ kind: 'saathi', add, toLevel: 1 });
  for (let toLevel = 2; toLevel <= MAX_SAATHI_LEVEL; toLevel++) {
    world.saathiLevel = toLevel - 1;
    complete({ kind: 'saathi', add: null, toLevel });
  }
  complete({ kind: 'heal' });
});

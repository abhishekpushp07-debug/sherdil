import assert from 'node:assert/strict';
import test from 'node:test';
import { describe } from '../../src/app/cards.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';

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

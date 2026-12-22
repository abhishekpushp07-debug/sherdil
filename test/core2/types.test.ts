import assert from 'node:assert/strict';
import { test } from 'node:test';
import { rngNew } from '../../src/core/rng.ts';
import type { Cover, Event2, Foe, Input2, Item, Soldier, World2, Zone } from '../../src/core2/types.ts';

test('types: the eight core shapes exist', () => {
  const soldier: Soldier = { id: 1, pos: { x: 2, y: 3 }, facing: 0, stance: 'crouch', hp: 80 };
  const foe: Foe = {
    id: 2, pos: { x: 8, y: 3 }, facing: Math.PI, stance: 'stand', hp: 60,
    kind: 'rifle', posture: 'peek', aiming: true, surrendered: false,
  };
  const item: Item = { id: 3, itemId: 'bandage', pos: { x: 2, y: 4 }, count: 1 };
  const cover: Cover = {
    id: 4, kind: 'boulder', height: 'high', material: 'stone', hp: 0,
    shape: { kind: 'circle', x: 7, y: 4, r: 1 },
  };
  const zone: Zone = { shape: { kind: 'box', x: 0, y: 0, w: 10, h: 6 }, surface: 'grass', ground: 2 };
  const input: Input2 = { mx: 0, my: 0, sprint: false, stance: null, holdFire: true, tap: foe.id };
  const event: Event2 = { type: 'stance', from: 'stand', to: soldier.stance };
  const seed = 7;
  const world: World2 = {
    tick: 0, seed, rng: rngNew(seed), nextId: cover.id + 1, size: { w: 10, h: 6 }, soldier,
    foes: [foe], visible: [], civilians: [], items: [item], cover: [cover], zones: [zone],
    weather: 'clear', lights: [],
    difficulty: 'jawan', settings: { autoReload: true, autoSidearm: false },
    events: [event], status: 'playing',
  };

  assert.equal(world.foes.find(f => f.id === input.tap), foe);
  assert.equal(cover.shape.kind === 'circle' && cover.shape.r, 1);
  assert.equal(zone.shape.kind === 'box' && zone.shape.w, world.size.w);
  assert.ok(world.events.some(e => e.type === 'stance' && e.from === 'stand' && e.to === world.soldier.stance));
});

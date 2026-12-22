import assert from 'node:assert/strict';
import { test } from 'node:test';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import { edgeArrow, goalTargets } from '../../src/render/hud-edge.ts';

const world = (id: number) => createWorld(missionById(id), 42, expectedLoadout(id));

test('hud: goal targets by kind', () => {
  assert.deepEqual(goalTargets(world(1)), []);
  const delivery = world(2);
  assert.equal(delivery.m.objective.kind, 'deliver');
  assert.deepEqual(goalTargets(delivery), [delivery.m.objective.stops[0]]);
  delivery.goal.step++;
  assert.deepEqual(goalTargets(delivery), [delivery.m.objective.stops[1]]);
  delivery.goal.step = delivery.m.objective.stops.length;
  assert.deepEqual(goalTargets(delivery), []);

  const rescue = world(14);
  assert.equal(rescue.m.objective.kind, 'rescue');
  for (const [step, target] of [rescue.m.objective.casualties[0], rescue.m.objective.base,
    rescue.m.objective.casualties[1], rescue.m.objective.base].entries()) {
    rescue.goal.step = step;
    assert.deepEqual(goalTargets(rescue), [target]);
  }
  rescue.goal.step++;
  assert.deepEqual(goalTargets(rescue), []);

  const bridge = world(6);
  assert.equal(bridge.m.objective.kind, 'hold');
  const { x, y, w, h } = bridge.m.objective.zone;
  assert.deepEqual(goalTargets(bridge), [{ x: x + w / 2, y: y + h / 2 }]);
  const climb = world(9);
  assert.equal(climb.m.objective.kind, 'climb');
  assert.deepEqual(goalTargets(climb), [{ x: climb.p.pos.x, y: climb.m.objective.summitY }]);

  for (const id of [3, 10]) {
    const w = world(id);
    const p = w.p.pos;
    const target = { ...w.enemies[0]!, target: true, hp: 1 };
    w.enemies = [150, 10, 200, 230, 50, 100].map((offset, i) => ({ ...target, id: i + 1,
      pos: { x: p.x + offset, y: p.y }, target: offset !== 10, hp: offset === 50 ? 0 : 1 }));
    const before = structuredClone(w.enemies);
    assert.deepEqual(goalTargets(w), [100, 150, 200].map(offset => ({ x: p.x + offset, y: p.y })));
    assert.deepEqual(w.enemies, before);
    w.status = 'lost';
    assert.deepEqual(goalTargets(w), []);
  }
});

test('hud: arrow only for off-screen points', () => {
  for (const point of [{ x: 0, y: 0 }, { x: 720, y: 1280 }, { x: 360, y: 80 }, { x: 42, y: 643 }]) {
    assert.equal(edgeArrow(point), null);
  }
  assert.deepEqual(edgeArrow({ x: -1, y: 640 }), { x: 30, y: 640, angle: Math.PI });
  assert.deepEqual(edgeArrow({ x: 721, y: 640 }), { x: 690, y: 640, angle: 0 });
  assert.deepEqual(edgeArrow({ x: 360, y: -1 }), { x: 360, y: 180, angle: -Math.PI / 2 });
  assert.deepEqual(edgeArrow({ x: 360, y: 1281 }), { x: 360, y: 1070, angle: Math.PI / 2 });
  assert.deepEqual(edgeArrow({ x: 1020, y: -280 }), { x: 690, y: 180, angle: Math.atan2(-460, 330) });
});

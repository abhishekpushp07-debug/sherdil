import assert from 'node:assert/strict';
import { test } from 'node:test';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import { arrowList, edgeArrow, goalTargets } from '../../src/render/hud-edge.ts';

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

test('hud: arrows by target kind', () => {
  const w = world(2);
  w.m = { ...w.m, size: { w: 3000, h: 3000 }, objective: {
    kind: 'deliver', holdSeconds: 3, stops: [{ x: 1400, y: 100 }],
  } };
  w.p.pos = { x: 1400, y: 1400 };
  w.pickups = [
    { kind: 'josh', pos: { x: 1400, y: 2500 }, value: 1 },
    { kind: 'goli', pos: { x: 1890, y: 1500 }, value: 0 },
    { kind: 'gussa', pos: { x: 1920, y: 1500 }, value: 0 },
    { kind: 'dawai', pos: { x: 920, y: 1300 }, value: 0 },
    { kind: 'dawai', pos: { x: 1420, y: 1390 }, value: 0 },
    { kind: 'roshni', pos: { x: 1430, y: 2500 }, value: -1 },
  ];
  const before = structuredClone(w);
  const arrows = arrowList(w);
  assert.deepEqual(arrows.map(({ kind }) => kind), ['goal', 'medical', 'crate']);
  assert.equal(arrows[0]?.y, 202);
  assert.equal(arrows[1]?.x, 38);
  assert.equal(arrows[2]?.x, 682);
  assert.deepEqual(w, before);

  const projected = arrowList(w, 800, { player: { x: 360, y: 900 }, point: pos =>
    pos.y === 100 ? { x: 360, y: 1450 } : { x: 360, y: 690 },
  });
  assert.equal(projected.length, 1);
  assert.equal(projected[0]?.kind, 'goal');
  assert.equal(projected[0]?.y, 762);
  assert.equal(projected[0]?.angle, Math.PI / 2);
  w.status = 'choosing';
  assert.deepEqual(arrowList(w), []);
});

test('hud: shield directs the player to living bunkers before the Commander', () => {
  for (const id of [10, 20]) {
    const w = world(id);
    const bunkers = w.enemies.filter(e => e.kind === 'bunker');
    const commander = w.enemies.find(e => e.kind === 'boss')!;
    assert.ok(bunkers.length >= 2);
    while (bunkers.length > 0) {
      const positions = goalTargets(w);
      assert.equal(positions.length, bunkers.length);
      for (const b of bunkers) assert.ok(positions.some(p => p.x === b.pos.x && p.y === b.pos.y));
      bunkers.pop()!.hp = 0;
    }
    assert.deepEqual(goalTargets(w), [commander.pos]);
  }
});

test('hud: marked routes stay legible through darkness and snow without exposing hidden crates', () => {
  const w = world(12);
  w.p.pos = { x: 409, y: 4158 };
  w.goal.step = 1;
  w.pickups = [{ kind: 'goli', pos: { x: 940, y: 4158 }, value: 1 }];
  const before = structuredClone(w);
  const [cue] = arrowList(w);
  assert.ok(cue && cue.kind === 'goal' && cue.symbol === 'delivery');
  assert.equal(cue.y, 202);
  assert.ok(cue.angle > -Math.PI / 2 && cue.angle < 0);
  assert.equal(arrowList(w).length, 1);
  assert.deepEqual(w, before);
  w.p.pos = { x: 600, y: 3880 };
  w.goal.flare = 5;
  assert.ok(!arrowList(w).some(a => a.kind === 'goal'));
  w.goal.flare = 0;
  assert.equal(arrowList(w)[0]?.kind, 'goal');
  w.p.pos.y = 3540;
  assert.ok(!arrowList(w).some(a => a.kind === 'goal'));
  const rescue = world(14);
  rescue.p.pos = { x: 840, y: 2300 };
  const marker = arrowList(rescue)[0];
  assert.ok(marker && marker.kind === 'goal' && marker.symbol === 'rescue');
  assert.equal(marker.y, 202);
});

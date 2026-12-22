import assert from 'node:assert/strict';
import test from 'node:test';
import { Vector3 } from 'three';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import { playerView } from '../../src/render/valley/movement.ts';
import { release } from '../../src/render/valley/release.ts';

function patrol(id: number, reduced = false) {
  const w = createWorld(missionById(id), 1999, expectedLoadout(id));
  const view = playerView(reduced);
  const bone = (name: string) => view.root.getObjectByName(name)!;
  const position = (name: string) => bone(name).getWorldPosition(new Vector3());
  const facing = (name: string) => bone(name).localToWorld(new Vector3(0, 0, -1)).sub(position(name));
  return { w, view, position, facing };
}

test('campaign watch: quiet guards scan both sides in every mission without shifting boots or aim', () => {
  for (let id = 1; id <= 20; id++) {
    const { w, view, position, facing } = patrol(id);
    view.update(w);
    const foot = position('left.foot'), aim = facing('rifle');
    for (let tick = 1; tick <= 145; tick++) {
      w.tick = tick;
      view.update(w);
      if (tick !== 15 && tick !== 145) continue;
      const turn = facing('head').cross(aim).y;
      assert.ok(tick === 15 ? turn > .22 : turn < -.15, 'mission ' + id + ' tick ' + tick);
      assert.ok(foot.distanceTo(position('left.foot')) < 1e-6);
      assert.ok(aim.angleTo(facing('rifle')) < .01);
    }
    release(view.root);
  }
});

test('campaign watch: reduced motion holds a quiet pose past the opening without suppressing a step', () => {
  for (const id of [4, 8, 12, 20]) {
    const { w, view, position, facing } = patrol(id, true);
    view.update(w);
    const rest = position('head'), look = facing('head');
    for (w.tick = 1; w.tick <= 148; w.tick++) {
      view.update(w);
      assert.deepEqual(position('head'), rest);
      assert.deepEqual(facing('head'), look);
    }
    const foot = position('right.foot');
    w.p.pos.x += 5;
    view.update(w);
    assert.ok(foot.distanceTo(position('right.foot')) > .04);
    release(view.root);
  }
});

test('campaign watch: a rescuer looks back to the casualty during the lift and through the carry', () => {
  const { w, view, facing } = patrol(4);
  // The carried rifle points down and across the body. Compare gaze with the torso heading.
  const glance = () => Math.abs(facing('head').cross(facing('player')).y);
  for (w.tick = 0; w.tick <= 15; w.tick++) view.update(w);
  assert.ok(glance() > .22);
  for (; w.tick <= 35; w.tick++) {
    view.update(w, true, .72);
    if (w.tick >= 22) assert.ok(glance() < .06 && facing('head').y < -.4, 'lift tick ' + w.tick);
  }
  w.p.carrying = 1;
  for (; w.tick <= 145; w.tick++) view.update(w, true);
  assert.ok(glance() < .06);
  w.p.carrying = 0;
  for (; w.tick <= 370; w.tick++) view.update(w, true);
  assert.ok(glance() > .22);
  release(view.root);
});

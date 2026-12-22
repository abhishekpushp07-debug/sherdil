import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Vector3 } from 'three';
import { DT, SAATHI_SPEED } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import { cast } from '../../src/render/valley/cast.ts';
import { release } from '../../src/render/valley/release.ts';

function patrol(reduced = false) {
  const w = createWorld(missionById(1), 1999, expectedLoadout(1));
  const squad = cast(undefined, reduced);
  const ally = { kind: 'rifle' as const, pos: { ...w.p.pos }, cd: 0 };
  w.saathi.push(ally);
  squad.update(w);
  const actor = squad.root.getObjectByName('ally--1')!;
  return { w, squad, actor, ally };
}

function curve(reduced: boolean) {
  const { w, squad, actor, ally } = patrol(reduced);
  const feet = ['left','right'].map(side => actor.getObjectByName(side+'.foot')!);
  const previous = [new Vector3(), new Vector3()];
  const toeOff = [new Vector3(), new Vector3()];
  let push = 0, toeSlip = 0;
  let plants = 0, slip = 0, last = 0, air = 0;
  const steps: number[] = [];
  for (let tick = 1; tick <= 220; tick++) {
    const turn = tick * .09;
    w.tick = tick;
    ally.pos.x += Math.sin(turn)*DT*SAATHI_SPEED;
    ally.pos.y -= Math.cos(turn)*DT*SAATHI_SPEED;
    w.p.face = turn - Math.PI/2;
    squad.update(w);
    let ground = Infinity;
    for (const [i,foot] of feet.entries()) {
      const sole = foot.localToWorld(new Vector3(0,-.08,-.065));
      const toe = foot.localToWorld(new Vector3(0,-.08,-.216));
      assert.ok(toe.y >= -1e-6);
      ground = Math.min(ground,toe.y);
      const prev = previous[i]!;
      if (tick > 10 && Math.abs(sole.y) < 1e-6 && Math.abs(prev.y) < 1e-6) {
        plants++;
        slip += sole.distanceTo(prev);
      }
      const oldToe = toeOff[i]!;
      if (tick > 10 && Math.abs(toe.y) < 1e-6 && Math.abs(oldToe.y) < 1e-6) {
        push++;
        toeSlip += toe.distanceTo(oldToe);
      }
      oldToe.copy(toe);
      if (prev.y > .001 && sole.y <= .001) steps.push(tick);
      prev.copy(sole);
    }
    last = ground > .01 ? last+1 : 0;
    air = Math.max(air,last);
  }
  release(squad.root);
  return { plants, slip, air, steps, push, toeSlip };
}

test('valley allies: full-speed turns grip the snow without changing the cadence', () => {
  const live = curve(false), reduced = curve(true);
  assert.ok(live.plants >= 10);
  assert.ok(live.slip / live.plants < .005, String(live.slip / live.plants));
  assert.ok(live.push > 60);
  assert.ok(live.toeSlip / live.push < .02, String(live.toeSlip / live.push));
  assert.ok(live.air <= 2);
  assert.deepEqual(live.steps, reduced.steps);
});

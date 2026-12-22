import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { vision } from '../../src/core/combat.ts';
import { DT } from '../../src/core/data/arsenal.ts';
import { SOLID } from '../../src/core/data/enemies.ts';
import { expectedLoadout } from '../../src/core/data/missions.ts';
import { dist } from '../../src/core/geom.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import type { Input, MissionDef } from '../../src/core/types.ts';

const design = JSON.parse(readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8')) as {
  missions: MissionDef[];
};

export function assertMissionRecord(mission: MissionDef): void {
  const published = design.missions.find(({ id }) => id === mission.id);
  assert.ok(published, `missing mission ${mission.id} in design/data.json`);
  assert.deepEqual(mission, published);
}

export function assertMapFair(mission: MissionDef): void {
  const { size, objective } = mission;
  const anchors = [mission.start, ...mission.placed.map(({ pos }) => pos), ...mission.boxes.map(({ pos }) => pos)];
  if (objective.kind === 'deliver') anchors.push(...objective.stops);
  if (objective.kind === 'rescue') anchors.push(objective.base, ...objective.casualties);

  for (const { kind, pos: { x, y }, r } of mission.obstacles) {
    const name = `mission ${mission.id} ${kind} at (${x}, ${y})`;
    assert.ok(x >= r && x <= size.w - r && y >= r && y <= size.h - r, `${name} footprint exceeds the map`);
    if (SOLID[kind]) for (const anchor of anchors) {
      assert.ok(dist({ x, y }, anchor) >= 150, `${name} too close to (${anchor.x}, ${anchor.y})`);
    }
  }
  for (const { kind, pos: { x, y } } of mission.boxes) {
    assert.ok(x >= 0 && x <= size.w && y >= 0 && y <= size.h, `mission ${mission.id} ${kind} at (${x}, ${y}) exceeds the map`);
  }
}

export const still: Input = { mx: 0, my: 0, pick: -1 };

export function worldWithoutWaves(mission: MissionDef) {
  const w = createWorld({ ...mission, waves: [] }, 7, expectedLoadout(mission.id));
  w.p.hp = w.p.maxHp = 1_000_000;
  return w;
}

export function assertClearWeather(mission: MissionDef): void {
  assert.deepEqual(mission.modifiers, { night: null, blizzard: null, shelling: null, rockfall: null, march: false });
  const w = worldWithoutWaves({ ...mission, placed: [] });
  // Leave unrelated objective completion out of the forecast observation.
  w.m = { ...w.m, objective: { kind: 'survive', seconds: 41 } };
  for (let tick = 1; tick <= 40 / DT; tick++) {
    step(w, still);
    assert.equal(vision(w), 9999);
    assert.ok(w.blasts.every(({ side }) => side === 'us'));
    assert.ok(w.shots.every(({ side }) => side === 'us'));
  }
  assert.equal(w.tick, 40 / DT);
}

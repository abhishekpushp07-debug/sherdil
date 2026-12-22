import assert from 'node:assert/strict';
import { test } from 'node:test';
import { updateSaathi } from '../../src/core/combat.ts';
import { DT, SAATHI_SLOTS, SAATHI_SPEED } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { applyChoice } from '../../src/core/levelup.ts';
import { createWorld } from '../../src/core/sim.ts';

test('squad walking speed is 220 px per second toward the assigned slot', () => {
  assert.equal(SAATHI_SPEED, 220);
  const w = createWorld(missionById(1), 4, expectedLoadout(1));
  applyChoice(w, { kind: 'saathi', add: 'rifle', toLevel: 1 });
  const { pos } = w.saathi[0]!;
  const origin = { x: w.p.pos.x + SAATHI_SLOTS[0].x, y: w.p.pos.y + SAATHI_SLOTS[0].y };
  Object.assign(pos, origin);
  w.p.pos.x += 300;
  w.p.pos.y -= 400;
  updateSaathi(w);
  const x = pos.x - origin.x, y = pos.y - origin.y;
  assert.ok(Math.abs(Math.hypot(x, y) - 220 / 30) < 1e-8);
  assert.ok(Math.abs(x - .6 * SAATHI_SPEED * DT) < 1e-8);
  assert.ok(Math.abs(y + .8 * SAATHI_SPEED * DT) < 1e-8);
});

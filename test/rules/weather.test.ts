import assert from 'node:assert/strict';
import { test } from 'node:test';
import { fireWeapons } from '../../src/core/combat.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';

function fresh(id: number, open = false) {
  const mission = missionById(id);
  return createWorld(open ? { ...mission, boxes: [], obstacles: [], placed: [], waves: [] } : mission, 7, expectedLoadout(id));
}

test('weather: night stops aiming past vision', () => {
  const w = fresh(5, true);
  const { x, y } = w.p.pos;
  const enemy = spawn(w, 'sipahi', { x: x + 300, y }, 0, false);
  fireWeapons(w);
  assert.equal(w.shots.length, 0);
  assert.equal(w.events.filter(({ type }) => type === 'fire').length, 0);

  enemy.pos.x = x + 200;
  w.p.cd.insas = 0;
  fireWeapons(w);
  assert.equal(w.shots.length, 1);
  assert.equal(w.events.filter(({ type }) => type === 'fire').length, 1);
});

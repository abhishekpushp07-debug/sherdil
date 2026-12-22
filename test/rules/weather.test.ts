import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { fireWeapons, updateSaathi } from '../../src/core/combat.ts';
import { SAATHI_SLOTS } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { Saathi } from '../../src/core/types.ts';
import { isHidden } from '../../src/render/weather.ts';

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

test('weather: night limits saathi aim', () => {
  const w = fresh(5, true);
  const slot = SAATHI_SLOTS[0];
  const pos = { x: w.p.pos.x + slot.x, y: w.p.pos.y + slot.y };
  const saathi: Saathi = { kind: 'rifle', pos, cd: 0 };
  w.saathi = [saathi];
  const enemy = spawn(w, 'sipahi', { x: pos.x + 260, y: pos.y }, 0, false);
  updateSaathi(w);
  assert.equal(w.shots.length, 0);

  enemy.pos.x = pos.x + 200;
  saathi.cd = 0;
  updateSaathi(w);
  assert.equal(w.shots.length, 1);
});

test('weather: far enemy is hidden at night', () => {
  const w = fresh(5, true);
  const { x, y } = w.p.pos;
  const enemy = spawn(w, 'sipahi', { x: x + 280, y }, 0, false);
  assert.equal(isHidden(w, enemy), false);
  enemy.pos.x++;
  assert.equal(isHidden(w, enemy), true);
  assert.equal(isHidden(w, { ...enemy, kind: 'bunker' }), false);
  assert.equal(isHidden(w, { ...enemy, kind: 'boss' }), false);
  w.goal.flare = 1;
  assert.equal(isHidden(w, enemy), false);

  const storm = fresh(8, true);
  enemy.pos = { x: storm.p.pos.x + 331, y: storm.p.pos.y };
  assert.equal(isHidden(storm, enemy), true);
  const draw = readFileSync(new URL('../../src/render/draw.ts', import.meta.url), 'utf8');
  assert.match(draw, /\bisHidden\(/);
});

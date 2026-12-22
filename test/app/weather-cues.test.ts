import assert from 'node:assert/strict';
import { test } from 'node:test';
import { weatherCues } from '../../src/audio/weather-cues.ts';
import { addBlast, updateBlasts } from '../../src/core/combat.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';

const fresh = (id: number) => createWorld(missionById(id), 7, expectedLoadout(id));

test('cues: flare and new red circle', () => {
  const w = fresh(5);
  w.tick = 31;
  w.events = [{ type: 'flare' }];
  addBlast(w, 'them', w.p.pos, 64, 16, 0.8, 'drone');
  updateBlasts(w);
  addBlast(w, 'us', w.p.pos, 64, 16, 1.5, 'grenade');
  addBlast(w, 'them', w.p.pos, 64, 16, 1.5, 'shell');

  const first = weatherCues(w);
  assert.deepEqual(first.cues, ['flare', 'warn', 'warn']);
  assert.deepEqual(weatherCues(w, first.state).cues, []);

  w.tick++;
  w.events = [];
  updateBlasts(w);
  const later = weatherCues(w, first.state);
  assert.deepEqual(later.cues, []);

  w.tick++;
  w.blasts = [];
  const expired = weatherCues(w, later.state);
  assert.deepEqual(expired.state.heard, []);
  addBlast(w, 'them', w.p.pos, 64, 16, 1.5, 'shell');
  w.tick++;
  assert.deepEqual(weatherCues(w, expired.state).cues, ['warn']);
});

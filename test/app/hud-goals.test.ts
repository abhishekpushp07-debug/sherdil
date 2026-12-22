import assert from 'node:assert/strict';
import { test } from 'node:test';
import { DT } from '../../src/core/data/arsenal.ts';
import { loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { tr } from '../../src/core/data/strings.ts';
import { createWorld } from '../../src/core/sim.ts';
import { goalText } from '../../src/render/field-goals.ts';

const english = tr(2);

function worldFor(id: number) {
  return createWorld(missionById(id), 1, loadoutFor([], 0));
}

test('hud: goal text shows live numbers', () => {
  const survival = worldFor(1);
  assert.equal(goalText(survival, english), 'Hold out 3:00');
  survival.tick = Math.round(179.6 / DT);
  assert.equal(goalText(survival, english), 'Hold out 0:01');
  survival.tick = Math.round(181 / DT);
  assert.equal(goalText(survival, english), 'Hold out 0:00');

  const delivery = worldFor(2);
  assert.equal(goalText(delivery, english), 'Deliver supplies 1/3');
  delivery.goal.step = 1;
  delivery.goal.hold = 4;
  assert.equal(goalText(delivery, english), 'Deliver supplies 2/3 · 50%');
  delivery.goal.step = 3;
  assert.equal(goalText(delivery, english), 'Deliver supplies 3/3');
});

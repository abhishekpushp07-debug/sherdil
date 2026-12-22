import assert from 'node:assert/strict';
import { test } from 'node:test';
import { updateSaathi } from '../../src/core/combat.ts';
import { SAATHI, SAATHI_ORDER } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';

test('saathi fire event', () => {
  for (const kind of SAATHI_ORDER) {
    const w = createWorld(missionById(1), 7, expectedLoadout(1));
    w.enemies.length = 0;
    const ally = { kind, pos: { ...w.p.pos }, cd: 0 };
    w.saathi.push(ally);
    updateSaathi(w);
    assert.equal(w.events.length, 0, 'no target');

    spawn(w, 'bunker', { x: w.p.pos.x, y: w.p.pos.y - 80 }, 0, true);
    ally.cd = 0;
    updateSaathi(w);
    assert.deepEqual(w.events.filter(e => e.type === 'saathi'), [{ type: 'saathi', kind }]);
    if (kind === 'marksman') assert.equal(w.events.filter(e => e.type === 'rail').length, 1);
    else assert.equal(w.shots.length, SAATHI[kind].shots);

    w.events.length = 0;
    updateSaathi(w);
    assert.equal(w.events.length, 0, 'still cooling down');
  }
});

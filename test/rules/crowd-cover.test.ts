import assert from 'node:assert/strict';
import { test } from 'node:test';
import { ENEMIES } from '../../src/core/data/enemies.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn, updateEnemies } from '../../src/core/foes.ts';
import { dist } from '../../src/core/geom.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { Obstacle } from '../../src/core/types.ts';

test('no tunneling: crowd leaves walkers outside cover', () => {
  const rock: Obstacle = { kind: 'rock', pos: { x: 700, y: 900 }, r: 20 };
  const m = { ...missionById(1), start: { x: 1300, y: 900 }, obstacles: [rock], placed: [] };
  const clearance = rock.r + ENEMIES.sipahi.radius;
  for (const reverse of [false, true]) {
    const w = createWorld(m, 7, expectedLoadout(1));
    w.tick = 1;
    const front = spawn(w, 'sipahi', { x: 600, y: 900 }, 0, false);
    const back = spawn(w, 'sipahi', { x: 570, y: 900 }, 0, false);
    if (reverse) w.enemies.reverse();
    for (; w.tick <= 300; w.tick++) {
      updateEnemies(w);
      for (const e of [front, back]) {
        const d = dist(e.pos, rock.pos);
        assert.ok(d >= clearance - 1e-8, 'tick ' + w.tick + ', clearance ' + d);
        assert.ok(e.pos.x < rock.pos.x);
      }
    }
    assert.equal(front.pos.x, rock.pos.x - clearance);
    assert.ok(back.pos.x > 570 && back.pos.x < front.pos.x - ENEMIES.sipahi.radius);
  }
});

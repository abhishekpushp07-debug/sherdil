import assert from 'node:assert/strict';
import { test } from 'node:test';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import { camera as cameraFor } from '../../src/render/draw.ts';
import { edgeCue, fieldCue, knownTarget, radioTopFor } from '../../src/render/navigation.ts';

const camera = { x: 800, y: 1000 };
const safe = { x: 0, y: 164, w: 720, h: 1008 };
const worldPoint = (x: number, y: number) => ({ x: x + camera.x, y: y + camera.y });

test('navigation: edge intersects every side and corner at the full cue inset', () => {
  const player = worldPoint(360, 668);
  for (const x of [38, 360, 682]) {
    for (const y of [202, 668, 1134]) {
      if (x === 360 && y === 668) continue;
      const goal = worldPoint(360 + 2 * (x - 360), 668 + 2 * (y - 668));
      assert.deepEqual(edgeCue(player, goal, camera, safe), { x, y, angle: Math.atan2(y - 668, x - 360) });
    }
  }
});

test('navigation: edge suppresses visible goals, empty space and zero-length bearings', () => {
  const player = worldPoint(30, 56);
  for (const goal of [player, worldPoint(0, 0), worldPoint(720, 1280), worldPoint(719, 1190)]) {
    assert.equal(edgeCue(player, goal, camera, safe), null);
  }
  const outside = worldPoint(-5, 1);
  assert.equal(edgeCue(outside, outside, camera, safe), null);
  assert.equal(edgeCue(player, outside, camera, { ...safe, w: 75 }), null);
});

test('navigation: edge uses the player bearing even with a noncentral origin and camera', () => {
  const player = worldPoint(140, 800);
  const goal = worldPoint(1224, 258);
  assert.deepEqual(edgeCue(player, goal, camera, safe), { x: 682, y: 529, angle: Math.atan2(-1, 2) });
  const high = edgeCue(worldPoint(20, 18), worldPoint(20, -900), camera, safe);
  assert.ok(high);
  assert.equal(high.x, 38);
  assert.equal(high.y, 202);
});

const world = (id: number) => createWorld(missionById(id), 42, expectedLoadout(id));

test('navigation: target is the nearest living designated emplacement, independent of enemy order', () => {
  const w = world(3);
  w.enemies.reverse();
  const before = structuredClone(w);
  assert.deepEqual(knownTarget(w), w.m.placed[0]?.pos);
  assert.deepEqual(w, before);
  w.enemies[2]!.hp = 0;
  assert.deepEqual(knownTarget(w), w.m.placed[1]?.pos);
  w.enemies[1]!.fixed = false;
  w.enemies[0]!.target = false;
  assert.equal(knownTarget(w), null);
});

test('navigation: target never follows a moving boss or points to ordinary bunkers or random spawns', () => {
  const w = world(10);
  const boss = w.enemies[0]!;
  assert.deepEqual(knownTarget(w), w.m.placed[0]?.pos);
  boss.pos.y++;
  assert.equal(knownTarget(w), null);
  boss.pos.y--;
  boss.hp = 0;
  assert.equal(knownTarget(w), null);
  w.enemies.push({ ...boss, hp: boss.maxHp, id: w.nextId });
  assert.equal(knownTarget(w), null);
  for (const e of w.enemies) e.target = true;
  assert.equal(knownTarget(w), null);
});

test('navigation: target respects night, flares, reveal and storm visibility', () => {
  const base = world(17);
  const night = { vision: 200, flareEvery: 30, flareFor: 5 };
  const w = { ...base, m: { ...base.m, modifiers: { ...base.m.modifiers, night } } };
  assert.equal(knownTarget(w), null);
  w.goal.flare = 2;
  assert.deepEqual(knownTarget(w), w.m.placed[0]?.pos);
  w.goal.flare = 0;
  w.p.reveal = 1;
  assert.deepEqual(knownTarget(w), w.m.placed[0]?.pos);
  const blizzard = { vision: 200, playerSpeed: 1, enemySpeed: 1 };
  const storm = { ...w, m: { ...w.m, modifiers: { ...w.m.modifiers, blizzard } } };
  assert.equal(knownTarget(storm), null);
});

test('navigation: target is hidden for inactive and unrelated objectives', () => {
  const w = world(3);
  for (const status of ['choosing', 'won', 'lost'] as const) {
    w.status = status;
    assert.equal(knownTarget(w), null);
  }
  w.status = 'playing';
  assert.equal(knownTarget({ ...w, m: { ...w.m, objective: { kind: 'survive', seconds: 30 } } }), null);
});

test('navigation: field uses the actual narrow bridge camera and hides visible or inactive goals', () => {
  const w = world(6);
  const cam = cameraFor(w);
  assert.equal(cam.x, -130);
  assert.equal(fieldCue(w, cam, w.p.pos, false), null);
  const goal = { x: 230, y: 1690 };
  assert.deepEqual(fieldCue(w, cam, goal, false), { x: 360, y: 1134, angle: Math.PI / 2 });
  assert.deepEqual(fieldCue(w, cam, goal, true), { x: 360, y: 986, angle: Math.PI / 2 });
  w.status = 'won';
  assert.equal(fieldCue(w, cam, goal, false), null);
});

test('navigation: field allows space beside active powers and uses the original bearing where possible', () => {
  const w = world(3);
  w.p.pos = worldPoint(360, 640);
  const goal = worldPoint(1000, -640);
  const clear = fieldCue(w, camera, goal, false);
  assert.ok(clear && clear.x > 490 && clear.y < 404);
  for (const power of ['gussa', 'goli', 'reveal', 'tiranga'] as const) {
    w.p[power] = 1;
    const cue = fieldCue(w, camera, goal, false);
    assert.ok(cue && (cue.x + 38 < 490 || cue.y - 38 > 404));
    assert.equal(cue.angle, clear.angle);
    assert.deepEqual(fieldCue(w, camera, worldPoint(360, -100), false), { x: 360, y: 202, angle: -Math.PI / 2 });
    w.p[power] = 0;
  }
});

test('navigation: field keeps the entire cue clear of HUD corners, active powers and the player', () => {
  const w = world(3);
  const radioBounds = [[true, 1024], [false, 1172], [800, 800], [1024, 1024], [null, 1172]] as const;
  for (const [radio, bottom] of radioBounds) for (const active of [true, false]) {
    w.p.gussa = active ? 1 : 0;
    for (const px of [14, 38, 360, 448, 675, 706]) for (const py of [14, 202, 380, 448, 704, 986, 1134, 1266]) {
      w.p.pos = worldPoint(px, py);
      for (const gx of [-2000, 360, 2300]) for (const gy of [-1000, 400, 2500]) {
        if (gx === 360 && gy === 400) continue;
        const cue = fieldCue(w, camera, worldPoint(gx, gy), radio);
        assert.ok(cue);
        const { x, y, angle } = cue;
        assert.ok(x - 38 >= 0 && x + 38 <= 720);
        assert.ok(y - 38 >= 164 && y + 38 <= bottom);
        assert.ok(!active || x + 38 < 490 || y - 38 > 404);
        assert.ok(Math.hypot(px - x, py - y) >= 120);
        assert.equal(angle, Math.atan2(gy - y, gx - x));
      }
    }
  }
});

test('navigation: radio lifts at the screen threshold and clears the delivery and rescue starts', () => {
  assert.equal(radioTopFor(979.99, true), 1024);
  assert.equal(radioTopFor(980, true), 800);
  assert.equal(radioTopFor(980, false), null);
  for (const id of [2, 4]) {
    const w = world(id);
    const cam = cameraFor(w);
    const playerScreenY = w.p.pos.y - cam.y;
    const radioTop = radioTopFor(playerScreenY, true);
    assert.equal(radioTop, 800);
    assert.ok(radioTop + 135 < playerScreenY - 27);
    if (w.m.objective.kind === 'rescue') {
      assert.ok(radioTop + 135 < w.m.objective.base.y - cam.y - 50);
    }
  }
});

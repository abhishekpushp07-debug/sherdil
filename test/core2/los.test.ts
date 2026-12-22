import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('los: heights are as designed', async () => {
  const { COVER_HEIGHT, EYE_HEIGHT, eyeOf } = await import('../../src/core2/data/index.ts');
  assert.deepEqual(COVER_HEIGHT, { low: 1, high: 2.2, wall: 3 });
  assert.deepEqual(EYE_HEIGHT, { stand: 1.6, crouch: 1, prone: 0.3 });

  const { soldier, foes } = createWorld2(SCENARIOS.range(), 7);
  const [foe] = foes;
  assert.ok(foe);
  for (const [stance, height] of [['stand', 1.6], ['crouch', 1], ['prone', 0.3]] as const) {
    soldier.stance = stance;
    foe.stance = stance;
    assert.equal(eyeOf(soldier), height);
    assert.equal(eyeOf(foe), height);
  }
});

test('los: segments cross circles and boxes', async () => {
  const { crossing } = await import('../../src/core2/los.ts');
  const circle = { kind: 'circle', x: 5, y: 4, r: 1 } as const;
  const box = { kind: 'box', x: 4, y: 3, w: 3, h: 2 } as const;
  const left = { x: 0, y: 4 };
  const right = { x: 10, y: 4 };
  const centre = { x: 5, y: 4 };
  const edge = { x: 4, y: 4 };
  for (const shape of [circle, box]) {
    assert.equal(crossing(left, right, shape), 0.4);
    assert.equal(crossing(right, left, shape), shape === circle ? 0.4 : 0.3);
    assert.equal(crossing(left, edge, shape), 1);
    assert.equal(crossing(edge, left, shape), 0);
    assert.equal(crossing(centre, left, shape), 0);
    assert.equal(crossing(centre, centre, shape), 0);
    assert.equal(crossing(edge, edge, shape), 0);
    assert.equal(crossing(left, left, shape), null);
    assert.equal(crossing(left, { x: 3.99, y: 4 }, shape), null);
    assert.equal(crossing({ x: 0, y: 2 }, { x: 10, y: 2 }, shape), null);
    assert.equal(crossing({ x: 3, y: 0 }, { x: 3, y: 8 }, shape), null);
    assert.equal(crossing({ x: 5, y: 8 }, { x: 5, y: 0 }, shape), 3 / 8);
    assert.equal(crossing({ x: 0, y: 3 }, { x: 10, y: 3 }, shape), shape === circle ? 0.5 : 0.4);
  }

  // Each diagonal touches the boundary at a single point.
  assert.equal(crossing({ x: 1, y: 6 }, { x: 7, y: 0 }, box), 0.5);
  assert.equal(crossing({ x: -2, y: 3 }, { x: 6, y: -3 }, { ...circle, r: 5 }), 0.5);
  assert.equal(crossing({ x: 0, y: 1 }, { x: 4, y: 3 }, box), 1);
  assert.equal(crossing({ x: 0, y: 3 }, { x: 5, y: 3 }, circle), 1);
  const thin = { ...box, w: 0.2, h: 0.3 };
  const rightEdge = thin.x + thin.w;
  assert.equal(crossing({ x: rightEdge, y: 2 }, { x: rightEdge, y: 4 }, thin), 0.5);

  const across = (y: number) => crossing({ x: 5 - 1e6, y }, { x: 5 + 1e6, y }, circle);
  assert.equal(across(3 - 1e-8), null);
  assert.equal(across(3), 0.5);
  const hit = across(3 + 1e-8);
  assert.ok(hit !== null && hit < 0.5 && hit > 0.499999999);
});

test('los: a high boulder hides, a low rock seen over', async () => {
  const { makeCover } = await import('../../src/core2/cover.ts');
  const { lineOfSight } = await import('../../src/core2/los.ts');
  const world = createWorld2(SCENARIOS.range(), 7);
  const from = { x: 10, y: 4 }, to = { x: 20, y: 4 };
  const middle = { kind: 'circle', x: 15, y: 4, r: 1 } as const;
  const wall = { kind: 'box', x: 14, y: 3, w: 2, h: 2 } as const;
  const visible = (eye: number, target: number) => lineOfSight(world, from, eye, to, target);

  world.cover = [];
  assert.equal(visible(1.6, 1.6), true);
  world.cover = [makeCover('boulder', middle, 1)];
  assert.equal(visible(1.6, 1.6), false);
  world.cover = [makeCover('brick_wall', wall, 1)];
  assert.equal(visible(1.6, 1.6), false);
  assert.equal(visible(3, 3), false);
  assert.equal(visible(3.01, 3.01), true);

  for (const shape of [middle, wall]) {
    world.cover = [makeCover('rock', shape, 1)];
    assert.equal(visible(1.6, 1.6), true);
    assert.equal(visible(1, 1), false);
    // The ray clears the near edge but falls below the top before leaving.
    assert.equal(visible(1.5, 0.5), false);
    assert.equal(lineOfSight(world, to, 0.5, from, 1.5), false);
  }

  for (const [x, clear] of [[12, true], [13, false], [17, false]] as const) {
    world.cover = [makeCover('stone_wall_low', { ...wall, x }, 1)];
    // At x = 13 the far face is exactly at the ray height of 1 m.
    assert.equal(visible(1.5, 0.5), clear);
    assert.equal(lineOfSight(world, to, 0.5, from, 1.5), clear);
  }

  world.cover = [
    makeCover('boulder', { ...middle, x: 10 }, 1),
    makeCover('brick_wall', { ...wall, x: 6 }, 2),
    makeCover('brick_wall', { ...wall, x: 21 }, 3),
  ];
  assert.equal(visible(1.6, 0.3), true);
  assert.equal(visible(0.3, 1.6), true);
  assert.equal(lineOfSight(world, to, 1.6, from, 0.3), false);
  world.cover.push(makeCover('boulder', middle, 4));
  assert.equal(visible(1.6, 0.3), false);
});

test('los: crouched behind low cover is unseen', async () => {
  const { makeCover } = await import('../../src/core2/cover.ts');
  const { EYE_HEIGHT } = await import('../../src/core2/data/index.ts');
  const { lineOfSight } = await import('../../src/core2/los.ts');
  const world = createWorld2(SCENARIOS.range(), 7);
  const front = { x: 10, y: 14 }, side = { x: 20, y: 4 }, target = { x: 20, y: 14 };
  const wall = { kind: 'box', x: 17, y: 10, w: 2.2, h: 8 } as const;
  const { stand, crouch, prone } = EYE_HEIGHT;
  world.cover = [makeCover('stone_wall_low', wall, 1)];
  assert.equal(lineOfSight(world, front, stand, target, crouch), false);
  assert.equal(lineOfSight(world, front, stand, target, prone), false);
  assert.equal(lineOfSight(world, front, stand, target, stand), true);
  assert.equal(lineOfSight(world, side, stand, target, crouch), true);
  assert.equal(lineOfSight(world, target, crouch, front, stand), true);
  assert.equal(lineOfSight(world, target, stand, front, crouch), true);

  world.cover = [makeCover('stone_wall_high', wall, 1)];
  assert.equal(lineOfSight(world, front, stand, target, stand), false);
  assert.equal(lineOfSight(world, side, stand, target, stand), true);

  for (const gap of [1.5, 1.500001]) {
    const edge = target.x - gap;
    for (const shape of [
      { ...wall, x: edge - 2, w: 2 },
      { kind: 'circle', x: edge - 1, y: target.y, r: 1 },
    ] as const) {
      world.cover = [makeCover('rock', shape, 1)];
      assert.equal(lineOfSight(world, front, stand, target, crouch), gap > 1.5);
      assert.equal(lineOfSight(world, front, stand, target, crouch + 0.001), true);
    }
  }

  // The wall is 1.2 m away on the x axis, but 2 m along this diagonal.
  world.cover = [makeCover('stone_wall_low', { ...wall, w: 1.8 }, 1)];
  assert.equal(lineOfSight(world, { x: 14, y: 6 }, stand, target, crouch), true);
  assert.equal(lineOfSight(world, { x: 18, y: 14 }, stand, target, crouch), true);
});

test('los: height lets the viewer see over', async () => {
  const { makeCover } = await import('../../src/core2/cover.ts');
  const { groundAt, lineOfSight } = await import('../../src/core2/los.ts');
  const world = createWorld2(SCENARIOS.range(), 7);
  const from = { x: 10, y: 10 }, to = { x: 30, y: 10 };
  const wall = { kind: 'box', x: 19, y: 8, w: 2, h: 4 } as const;
  const hill = (x: number, ground: number) => ({
    shape: { kind: 'circle', x, y: 10, r: 0.5 }, surface: 'grass', ground,
  } as const);
  world.cover = [makeCover('stone_wall_low', wall, 1)];
  assert.equal(groundAt(world, from), 0);
  assert.equal(lineOfSight(world, from, 1.6, to, 0.3), false);
  world.zones = [hill(from.x, 6)];
  assert.equal(groundAt(world, from), 6);
  assert.equal(lineOfSight(world, from, 1.6, to, 0.3), true);
  world.zones = [hill(to.x, 6)];
  assert.equal(lineOfSight(world, from, 1.6, to, 0.3), true);
  world.zones = [{ shape: wall, surface: 'ground', ground: 6 }];
  assert.equal(lineOfSight(world, from, 1.6, to, 1.6), false);

  // Only one face of the wall is raised. Its centre remains at ground level.
  for (const edge of [19, 21]) {
    world.zones = [hill(edge, 6)];
    assert.equal(groundAt(world, { x: 20, y: 10 }), 0);
    assert.equal(lineOfSight(world, from, 1.6, to, 1.6), false);
    assert.equal(lineOfSight(world, to, 1.6, from, 1.6), false);
  }

  world.cover = [makeCover('stone_wall_low', { ...wall, x: 27 }, 1)];
  for (const difference of [2.9999, 3, 3.0001]) {
    world.zones = [hill(from.x, 4 + difference), hill(to.x, 4), hill(29, 4)];
    assert.equal(lineOfSight(world, from, 1.6, to, 1), difference >= 3);
  }
});

test('los: stone and sandbags stop every round', async () => {
  const { readFileSync } = await import('node:fs');
  const { makeCover } = await import('../../src/core2/cover.ts');
  const { bulletPath, lineOfSight } = await import('../../src/core2/los.ts');
  const weapons = JSON.parse(readFileSync(new URL('../../design2/weapons.json', import.meta.url), 'utf8')) as
    { id: string; pen: number }[];
  assert.equal(weapons.length, 12);
  const world = createWorld2(SCENARIOS.range(), 7);
  const from = { x: 10, y: 10 }, to = { x: 20, y: 10 };
  const wall = (x: number) => ({ kind: 'box', x, y: 9, w: 1, h: 2 } as const);
  const clear = { blocked: false, scale: 1, crossed: [] };
  for (const [kind, top] of [['sandbag_wall', 1], ['brick_wall', 3]] as const) {
    world.cover = [makeCover(kind, wall(15), 8)];
    for (const { id, pen } of [...weapons, { id: 'class 4', pen: 4 }]) {
      assert.ok(Number.isInteger(pen));
      assert.deepEqual(bulletPath(world, from, top, to, top, pen),
        { blocked: true, scale: 0, crossed: [8] }, `${id} against ${kind}`);
      assert.deepEqual(bulletPath(world, from, top + 0.1, to, top + 0.1, pen), clear);
    }
  }

  // Array order is unrelated to travel order. Equal distances use the lower ID.
  world.cover = [
    makeCover('brick_wall', wall(18), 5), makeCover('sandbag_wall', wall(15), 9),
    makeCover('crate', wall(12), 7), makeCover('brick_wall', wall(15), 4),
  ];
  assert.deepEqual(bulletPath(world, from, 1, to, 1, 4), { blocked: true, scale: 0, crossed: [7, 4] });
  assert.deepEqual(bulletPath(world, to, 1, from, 1, 4), { blocked: true, scale: 0, crossed: [5] });

  world.cover = [makeCover('sandbag_wall', wall(18), 1)];
  for (const ground of [0, 3]) {
    world.zones = [{ shape: wall(10), surface: 'ground', ground }];
    const path = bulletPath(world, from, 1.6, to, 1, 4);
    assert.equal(path.blocked, ground === 0);
    assert.equal(path.blocked, !lineOfSight(world, from, 1.6, to, 1));
  }
});

test('los: wood halves a round, thin wall needs class two', async () => {
  const { makeCover } = await import('../../src/core2/cover.ts');
  const { bulletPath } = await import('../../src/core2/los.ts');
  const world = createWorld2({ ...SCENARIOS.range(), cover: [], items: [], foes: [] }, 7);
  const from = { x: 10, y: 10 };
  const to = { x: 30, y: 10 };
  const wall = (x: number) => ({ kind: 'box', x, y: 9, w: 1, h: 2 } as const);
  const nearCrate = makeCover('crate', wall(12), 8);
  const thinWall = makeCover('hut_wall', wall(16), 4);
  const stone = makeCover('brick_wall', wall(20), 3);
  const farCrate = makeCover('crate', { kind: 'circle', x: 24, y: 10, r: 1 }, 2);
  const forward = (pen: number) => bulletPath(world, from, 1, to, 1, pen);

  const clear = { blocked: false, scale: 1, crossed: [] };
  assert.deepEqual(forward(1), clear);
  world.cover = [nearCrate];
  assert.deepEqual(forward(1), { blocked: false, scale: 0.5, crossed: [8] });
  assert.deepEqual(bulletPath(world, from, 1.5, to, 1.5, 1), clear);
  world.cover = [thinWall];
  assert.deepEqual(forward(1), { blocked: true, scale: 0, crossed: [4] });
  assert.deepEqual(forward(2), { blocked: false, scale: 0.5, crossed: [4] });

  world.cover = [farCrate, nearCrate];
  assert.deepEqual(forward(1), { blocked: false, scale: 0.25, crossed: [8, 2] });
  world.cover = [thinWall, nearCrate];
  assert.deepEqual(forward(2), { blocked: false, scale: 0.25, crossed: [8, 4] });
  world.cover = [farCrate, stone, thinWall, nearCrate];
  const before = structuredClone(world);
  assert.deepEqual(forward(1), { blocked: true, scale: 0, crossed: [8, 4] });
  assert.deepEqual(forward(2), { blocked: true, scale: 0, crossed: [8, 4, 3] });
  assert.deepEqual(bulletPath(world, to, 1, from, 1, 2), { blocked: true, scale: 0, crossed: [2, 3] });
  assert.deepEqual(world, before);
});

test('los: grid and brute force agree', async () => {
  const { rndRange, rngNew } = await import('../../src/core/rng.ts');
  const { damageCover, makeCover } = await import('../../src/core2/cover.ts');
  const { bulletPath, lineOfSight, lineOfSightBrute } = await import('../../src/core2/los.ts');
  const world = createWorld2(SCENARIOS.range(), 7);
  const rng = rngNew(7);
  world.cover = Array.from({ length: 150 }, (_, i) => {
    const x = rndRange(rng, 3, 57), y = rndRange(rng, 3, 117);
    return i % 2
      ? makeCover('hut_wall', { kind: 'box', x, y, w: rndRange(rng, 0.5, 3), h: rndRange(rng, 0.5, 3) }, i + 1)
      : makeCover('crate', { kind: 'circle', x, y, r: rndRange(rng, 0.5, 2) }, i + 1);
  });

  function compareRays() {
    const rays = rngNew(19);
    const point = () => ({ x: rndRange(rays, 0, 60), y: rndRange(rays, 0, 120) });
    let visible = 0;
    for (let i = 0; i < 2000; i++) {
      const a = point(), b = point();
      const eye = rndRange(rays, 0.3, 2.5), target = rndRange(rays, 0.3, 2.5);
      const clear = lineOfSight(world, a, eye, b, target);
      assert.equal(clear, lineOfSightBrute(world, a, eye, b, target), `ray ${i}`);
      if (clear) visible++;
    }
    assert.ok(visible > 0 && visible < 2000);
    return visible;
  }
  const before = compareRays();
  for (const { id, hp } of world.cover.slice(0, 10)) damageCover(world, id, hp);
  assert.equal(world.cover.length, 140);
  assert.ok(compareRays() > before);

  const a = { x: 5, y: 15 }, b = { x: 15, y: 5 };
  world.cover = [makeCover('crate', { kind: 'box', x: 10, y: 10, w: 1, h: 1 }, 1)];
  assert.equal(lineOfSight(world, a, 1, b, 1), false);
  assert.equal(lineOfSight(world, b, 1, a, 1), false);
  assert.equal(lineOfSight(world, a, 1, a, 1), true);
  assert.equal(lineOfSight(world, a, 1, { x: 10, y: 10 }, 1), false);

  const far = makeCover('brick_wall', { kind: 'circle', x: 4, y: 46, r: 1 }, 2);
  let reads = 0;
  damageCover(world, 1, world.cover[0]!.hp);
  world.cover.push({ ...far, get shape() { reads++; return far.shape; } });
  assert.equal(lineOfSight(world, a, 1, b, 1), true); // Same length after removal and addition.
  assert.ok(reads > 0);
  reads = 0;
  assert.equal(lineOfSight(world, { x: 1, y: 1 }, 1, { x: 55, y: 55 }, 1), true);
  assert.equal(reads, 0, 'a distant shape inside the ray bounding box must be culled');

  const left = { x: 1, y: 10 }, right = { x: 55, y: 10 };
  world.cover.push(makeCover('crate', { kind: 'box', x: 10, y: 8, w: 30, h: 2 }, 3));
  assert.deepEqual(bulletPath(world, left, 1, right, 1, 1), { blocked: false, scale: 0.5, crossed: [3] });
  assert.equal(lineOfSight(world, { x: 40, y: 1 }, 1, { x: 40, y: 25 }, 1), false);
  world.cover.pop();
  assert.equal(lineOfSight(world, left, 1, right, 1), true);
  world.cover.length = 0;
  assert.equal(lineOfSight(world, a, 1, b, 1), true);
  world.cover.push(makeCover('crate', { kind: 'circle', x: 10, y: 10, r: 1 }, 4));
  assert.equal(lineOfSight(world, a, 1, b, 1), false);
});

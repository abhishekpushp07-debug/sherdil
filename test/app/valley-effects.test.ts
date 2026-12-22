import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Color, DataTexture, Group, InstancedMesh, Matrix4, Mesh, MeshStandardMaterial, Vector3 } from 'three';
import { WEAPONS } from '../../src/core/data/arsenal.ts';
import { loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import { fxNew, fxStep, PAL } from '../../src/render/draw.ts';
import { makeEffects } from '../../src/render/valley/effects.ts';
import { release } from '../../src/render/valley/release.ts';
import { follow, valleyCamera } from '../../src/render/valley/camera.ts';
import { playerView } from '../../src/render/valley/movement.ts';

const worldFor = (id: number) => createWorld(missionById(id), 1999, loadoutFor([], 0));

function instanced(root: Group, name: string): InstancedMesh {
  const mesh = root.getObjectByName(name);
  assert.ok(mesh instanceof InstancedMesh);
  return mesh;
}

function matrixOf(mesh: InstancedMesh, index = 0): Matrix4 {
  const matrix = new Matrix4();
  mesh.getMatrixAt(index, matrix);
  return matrix;
}

test('valley: delivery moves the active ring and preserves partial hold progress', () => {
  const world = worldFor(2);
  const { objective } = world.m;
  assert.equal(objective.kind, 'deliver');
  const fx = fxNew(false);
  const effects = makeEffects();
  const ring = instanced(effects.root, 'objective-ring');
  const progress = effects.root.getObjectByName('objective-progress');
  assert.ok(progress instanceof Mesh);

  for (const [step, stop] of objective.stops.entries()) {
    world.goal.step = step;
    world.goal.hold = objective.holdSeconds / 2;
    world.p.pos = { x: stop.x, y: stop.y + 120 };
    effects.update(world, fx);
    assert.equal(ring.count, 1);
    assert.equal(matrixOf(ring).elements[12], stop.x / 20);
    assert.equal(matrixOf(ring).elements[14], stop.y / 20);
    assert.equal(progress.visible, true);
    assert.equal(progress.geometry.drawRange.count, 24 * 6);
  }

  world.goal.step = objective.stops.length;
  effects.update(world, fx);
  assert.equal(ring.count, 0);
  assert.equal(progress.visible, false);
});

test('valley: rescue and climb markers respond to carry, sight, and completion', () => {
  const rescue = worldFor(14);
  const { objective } = rescue.m;
  assert.equal(objective.kind, 'rescue');
  const effects = makeEffects();
  const fx = fxNew(false);
  const ring = instanced(effects.root, 'objective-ring');
  effects.update(rescue, fx);
  assert.equal(ring.count, 0);

  const casualty = objective.casualties[0];
  assert.ok(casualty);
  rescue.p.pos = { ...casualty };
  effects.update(rescue, fx);
  assert.equal(ring.count, 1);
  assert.equal(matrixOf(ring).elements[12], casualty.x / 20);
  rescue.p.carrying = 1;
  rescue.goal.step = 1;
  rescue.p.pos = { ...objective.base };
  effects.update(rescue, fx);
  assert.equal(ring.count, 1);
  assert.equal(matrixOf(ring).elements[14], objective.base.y / 20);

  const border = instanced(effects.root, 'objective-border');
  effects.update(worldFor(6), fx);
  assert.equal(border.count, 4);

  const climb = worldFor(9);
  const summit = climb.m.objective;
  assert.equal(summit.kind, 'climb');
  climb.p.pos.y = summit.summitY + 100;
  effects.update(climb, fx);
  assert.equal(border.count, 1);
  assert.equal(matrixOf(border).elements[14], summit.summitY / 20);
  climb.p.pos.y = summit.summitY;
  effects.update(climb, fx);
  assert.equal(border.count, 0);
});

test('valley: pickups are reused, culled in darkness, and cleared when collected', () => {
  const world = worldFor(12);
  const { x, y } = world.p.pos;
  world.pickups = [
    { kind: 'dawai', pos: { x: x + 40, y }, value: 1 },
    { kind: 'goli', pos: { x: x - 40, y: y - 350 }, value: 1 },
    { kind: 'roshni', pos: { x, y: y - 40 }, value: 1 },
  ];
  const fx = fxNew(false);
  const effects = makeEffects();
  const cases = instanced(effects.root, 'pickup-cases');
  const canisters = instanced(effects.root, 'pickup-canisters');
  const before = structuredClone(world);
  effects.update(world, fx);
  assert.deepEqual(world, before);
  assert.equal(cases.count, 9);
  assert.equal(canisters.count, 3);
  assert.equal(matrixOf(cases).elements[12], (x + 40) / 20);

  world.p.reveal = 1;
  effects.update(world, fx);
  assert.equal(cases.count, 18);
  assert.equal(instanced(effects.root, cases.name), cases);

  world.pickups = [];
  effects.update(world, fx);
  assert.equal(cases.count, 0);
  assert.equal(canisters.count, 0);
});

test('valley: pickups retain all 48 field cases and their markings in a full batch', () => {
  const world = worldFor(1), effects = makeEffects();
  const { x, y } = world.p.pos;
  world.pickups = Array.from({ length: 48 }, (_, i) => ({
    kind: i % 2 ? 'goli' : 'dawai', pos: { x: x + i * 20, y }, value: 0,
  }));
  effects.update(world, fxNew(false));
  const cases = instanced(effects.root, 'pickup-cases'), tint = new Color();
  assert.equal(cases.instanceMatrix.count, 96);
  assert.equal(cases.count, 96);
  for (let i = 0; i < 48; i++) {
    const body = matrixOf(cases, i * 2).elements, band = matrixOf(cases, i * 2 + 1).elements;
    assert.equal(body[12], x / 20 + i);
    assert.ok(body[13] - body[5] / 2 < -.018); // clear the lowest playable snow
    assert.ok(band[10] > body[10]); // visible even at ground level, front and back
    assert.ok(band[13] + band[5] / 2 > body[13] + body[5] / 2);
    cases.getColorAt(i * 2 + 1, tint);
    assert.ok(i % 2 ? tint.g > tint.b * 2 : tint.r > tint.g * 3);
  }
  assert.equal(instanced(effects.root, 'pickup-canisters').count, 0);
});

test('valley: pickups fit raised grips, rubber feet and distinct fastenings without splitting the last kit', () => {
  const world = worldFor(1), effects = makeEffects(), fx = fxNew(false);
  const { x, y } = world.p.pos;
  const cases = instanced(effects.root, 'pickup-cases'), tint = new Color();
  for (const kind of ['dawai', 'goli'] as const) {
    world.pickups = [{ kind, pos: { x, y }, value: 0 }, { kind, pos: { x, y }, value: -1 }];
    effects.update(world, fx);
    assert.equal(cases.count, 9);
    const parts = Array.from({ length: cases.count }, (_, i) => {
      const m = matrixOf(cases, i).elements;
      cases.getColorAt(i, tint);
      return { x: m[12] - x / 20, bottom: m[13] - m[5] / 2, top: m[13] + m[5] / 2,
        width: m[0], depth: m[10], color: tint.getHex() };
    });
    const body = parts[0]!, band = parts[1]!;
    const foot = parts.find(p => p.width > body.width && p.bottom < -.018);
    assert.ok(foot && foot.depth > band.depth && foot.top > .04);
    const grip = parts.find(p => p.bottom > band.top + .06);
    assert.ok(grip && grip.width > .3);
    const mounts = parts.filter(p => p.bottom <= body.top && p.top >= grip.bottom);
    assert.equal(mounts.length, 2);
    assert.ok(mounts.every(p => Math.abs(p.x) > .1 && Math.abs(p.x) < grip.width / 2));
    assert.ok(mounts[0]!.x * mounts[1]!.x < 0);
    assert.equal(parts.filter(p => p.color === band.color).length, kind === 'goli' ? 3 : 1);
  }
  // Eleven visible boxes leave room for ten complete sets of fittings and four spare slots.
  world.pickups = Array.from({ length: 11 }, (_, i) => ({
    kind: 'dawai', pos: { x: x + i * 20, y }, value: 0,
  }));
  effects.update(world, fx);
  assert.equal(cases.count, 92);
  assert.equal(matrixOf(cases, 20).elements[12], x / 20 + 10);
});

test('valley: hostile and friendly effects use world positions and respect night sight', () => {
  const world = worldFor(12);
  const { x, y } = world.p.pos;
  const shot = { pos: { x: x + 30, y }, vel: { x: 700, y: 0 }, damage: 1, pierce: 0, life: 0.5, r: 4, hit: [] };
  world.shots = [
    { ...shot, side: 'us' },
    { ...shot, side: 'them', pos: { x: x - 30, y } },
    { ...shot, side: 'them', pos: { x: x + 290, y } },
    { ...shot, side: 'rock', r: 24 },
  ];
  world.blasts = [
    { side: 'them', pos: { x, y }, r: 80, fuse: 0.5, total: 1, damage: 4, tag: 'shell' },
    { side: 'us', pos: { x, y: y - 350 }, r: 80, fuse: 0.5, total: 1, damage: 4, tag: 'grenade' },
  ];
  const enemy = worldFor(10).enemies[0];
  assert.ok(enemy);
  world.enemies = [
    { ...enemy, pos: { x: x + 30, y }, aimAt: { x: x + 500, y } },
    { ...enemy, pos: { x: x + 290, y }, aimAt: { x, y } },
  ];
  const fx = fxNew(false);
  fx.rails.push({ side: 'us', a: { x, y }, b: { x: x + 500, y }, age: 0.02 });
  const effects = makeEffects();
  effects.update(world, fx);

  const tracers = instanced(effects.root, 'shot-tracers');
  const us = new Color();
  const them = new Color();
  assert.equal(tracers.count, 2);
  tracers.getColorAt(0, us);
  tracers.getColorAt(1, them);
  assert.ok(us.g > them.g);
  assert.equal(instanced(effects.root, 'rockfall').count, 1);
  assert.equal(instanced(effects.root, 'blast-warning').count, 1);
  assert.equal(instanced(effects.root, 'blast-charge').count, 1);

  for (const name of ['aim-warning', 'rail-streaks']) {
    const line = instanced(effects.root, name);
    assert.equal(line.count, 1);
    const endpoint = new Vector3(0, 0, 0.5).applyMatrix4(matrixOf(line));
    assert.ok(Math.abs(endpoint.x - (x + 260) / 20) < 0.00001);
    assert.ok(Math.abs(endpoint.z - y / 20) < 0.00001);
  }
});

test('valley: blast warnings keep a contrasted rim and grow with the fuse', () => {
  const world = worldFor(1);
  world.blasts.push({ side: 'them', pos: { ...world.p.pos }, r: 80, fuse: 1, total: 1, damage: 4, tag: 'shell' });
  const effects = makeEffects(), fx = fxNew(false);
  const rim = instanced(effects.root, 'blast-warning');
  const charge = instanced(effects.root, 'blast-charge');
  effects.update(world, fx);
  assert.equal(rim.count, 1);
  assert.equal(charge.count, 0);
  rim.geometry.computeBoundingBox();
  assert.equal(rim.geometry.boundingBox?.max.x, 1);
  const hues = rim.geometry.getAttribute('color').array;
  assert.ok(hues.some(shade => shade <= 0.1) && hues.some(shade => shade >= 0.95));
  const radius = (mesh: InstancedMesh) => new Vector3().setFromMatrixScale(matrixOf(mesh)).x;
  assert.equal(radius(rim), 4);

  const blast = world.blasts[0]!;
  for (const fuse of [0.75, 0.25]) {
    blast.fuse = fuse;
    effects.update(world, fx);
    assert.equal(rim.count, 1);
    assert.equal(radius(rim), 4);
    assert.equal(charge.count, 1);
    assert.equal(radius(charge), 4 * (1 - fuse));
  }
  blast.fuse = 0;
  effects.update(world, fx);
  assert.equal(rim.count, 0);
  assert.equal(charge.count, 0);
});

test('valley: pooled combat effects age out without rewriting snapshots', () => {
  const world = worldFor(1);
  const { x, y } = world.p.pos;
  world.shots = [{ side: 'us', pos: { x, y }, vel: { x: 450, y: 0 }, damage: 1, pierce: 0, life: 0.25, r: 4, hit: [] }];
  world.blasts = [{ side: 'them', pos: { x, y }, r: 100, fuse: 0.5, total: 1, damage: 3, tag: 'shell' }];
  world.p.weapons.bayonet = 1;
  const fx = fxNew(false);
  fx.booms.push({ x, y, r: 60, age: 0.05 });
  fx.rails.push({ side: 'them', a: { x, y }, b: { x: x + 40, y }, age: 0.05 });
  Object.assign(fx.sparks[0]!, { x, y, vx: 0, vy: 0, life: 0.05, color: '#887766', r: 3 });
  const effects = makeEffects();
  const worldBefore = structuredClone(world);
  const fxBefore = structuredClone(fx);
  effects.update(world, fx);
  assert.deepEqual(world, worldBefore);
  assert.deepEqual(fx, fxBefore);

  const live: [string, number][] = [
    ['shot-tracers', 1], ['blast-warning', 1], ['blast-charge', 1], ['blast-plumes', 2],
    ['rail-streaks', 1], ['impact-sparks', 2], ['bayonet-orbit', (WEAPONS.bayonet.levels[0]?.count ?? 0) * 2],
  ];
  for (const [name, count] of live) assert.equal(instanced(effects.root, name).count, count);

  const shot = world.shots[0];
  const blast = world.blasts[0];
  const boom = fx.booms[0];
  const rail = fx.rails[0];
  const spark = fx.sparks[0];
  assert.ok(shot && blast && boom && rail && spark);
  const tracers = instanced(effects.root, 'shot-tracers');
  world.shots = Array.from({ length: 300 }, () => ({ ...shot }));
  effects.update(world, fx);
  assert.equal(tracers.count, tracers.instanceMatrix.count);

  world.shots = [{ ...shot, life: 0 }];
  blast.fuse = 0;
  boom.age = 0.4;
  rail.age = 0.18;
  spark.life = 0;
  world.p.weapons.bayonet = 0;
  effects.update(world, fx);
  for (const [name] of live) assert.equal(instanced(effects.root, name).count, 0);
  assert.equal(instanced(effects.root, tracers.name), tracers);
});

test('valley: INSAS tracers clear the barrel and retain the live projectile path', () => {
  const w = worldFor(1), fx = fxNew(false);
  const player = playerView();
  const flash = player.flash;
  assert.ok(flash);
  const effects = makeEffects(flash), plain = makeEffects();
  const stream = instanced(effects.root, 'shot-tracers');
  const original = instanced(plain.root, 'shot-tracers');
  spawn(w, 'bhaari', { x: w.p.pos.x - 300, y: w.p.pos.y - 50 }, 0, false);
  player.update(w);
  for (let tick = 1; tick <= 7; tick++) {
    step(w, { mx: -1, my: 0, pick: -1 });
    w.events = [];
    const shot = w.shots[0];
    assert.ok(shot && shot.src === 'insas');
    const before = structuredClone(w);
    player.update(w);
    effects.update(w, fx);
    plain.update(w, fx);
    assert.deepEqual(w, before);
    assert.equal(original.count, 1);
    if (tick === 1) {
      assert.ok(flash.visible);
      assert.equal(stream.count, 0);
      continue;
    }
    assert.equal(stream.count, 1);
    const tip = new Vector3(0, 0, .5).applyMatrix4(matrixOf(stream));
    assert.ok(Math.abs(tip.x - shot.pos.x / 20) < .00001);
    assert.ok(Math.abs(tip.z - shot.pos.y / 20) < .00001);
    if (tick === 2) assert.ok(Math.abs(tip.y - flash.getWorldPosition(new Vector3()).y) < .00001);
    if (tick >= 6) assert.deepEqual(matrixOf(stream), matrixOf(original));
  }
});

test('valley: the lock warning has gaps and both endpoints match the continuous shot', () => {
  const effects = makeEffects();
  for (const [name, expected] of [['aim-warning', 18], ['rail-streaks', 1]] as const) {
    const mesh = instanced(effects.root, name);
    const pos = mesh.geometry.getAttribute('position');
    const ends = new Set<number>();
    for (let i = 0; i < pos.count; i++) ends.add(pos.getZ(i));
    assert.equal(ends.size, 2 * expected);
    assert.ok(Math.abs(Math.min(...ends) + .5) < 1e-6);
    assert.ok(Math.abs(Math.max(...ends) - .5) < 1e-6);
  }
});

test('valley: 16 gold level-up flecks lift clear in each camera through the card delay', () => {
  const world = worldFor(1), fx = fxNew(false), effects = makeEffects();
  const pool = instanced(effects.root, 'impact-sparks');
  const camera = valleyCamera();
  const center = world.p.pos;
  const gold = new Color(PAL.josh), color = new Color();
  fxStep(fx, [{ type: 'levelup', level: 2 }], center);
  let previousRadius = 0, previousHeight = 0;
  for (let frame = 0; frame <= 9; frame++) {
    const before = structuredClone(fx.sparks);
    effects.update(world, fx);
    assert.deepEqual(fx.sparks, before);
    assert.equal(pool.count, 16);
    let height = 0, radius = 0;
    const positions: Vector3[] = [];
    for (let i = 0; i < 16; i++) {
      const matrix = matrixOf(pool, i);
      const p = new Vector3().setFromMatrixPosition(matrix);
      const size = new Vector3().setFromMatrixScale(matrix);
      pool.getColorAt(i, color);
      assert.equal(color.getHex(), gold.getHex());
      assert.ok(size.x <= .065 && size.z > size.x && size.z <= .11);
      radius += Math.hypot(p.x - center.x/20, p.z - center.y/20);
      height += p.y;
      positions.push(p);
    }
    assert.ok(radius > previousRadius && height > previousHeight);
    previousRadius = radius;
    previousHeight = height;
    for (const [tick, close] of [[4, false], [Infinity, false], [Infinity, true]] as const) {
      follow(camera, center, tick, close);
      const projected: Vector3[] = positions.map(p => p.clone().project(camera));
      for (const [i, point] of projected.entries()) {
        assert.ok(Math.abs(point.x) < .94 && point.y < .74 && point.y > -.9, 'keep clear of the view edges and HUD');
        for (let j = 0; j < i; j++) {
          const other = projected[j]!;
          assert.ok(Math.hypot(360*(point.x-other.x),640*(point.y-other.y)) > 12);
        }
      }
    }
    fxStep(fx, []);
  }
  for (let i = 0; i < 3; i++) fxStep(fx, []);
  effects.update(world, fx);
  assert.equal(pool.count, 0);
});

test('valley: gold flecks share the impact pool without changing other sparks', () => {
  const world = worldFor(1), fx = fxNew(false), effects = makeEffects();
  const { x, y } = world.p.pos;
  const pool = instanced(effects.root, 'impact-sparks'), instances = pool.instanceMatrix;
  fxStep(fx, [{ type: 'levelup', level: 2 }], world.p.pos);
  Object.assign(fx.sparks[16]!, { x, y, life: .175, r: 3, color: '#887766' });
  effects.update(world, fx);
  assert.equal(pool.count, 17);
  assert.equal(pool.instanceMatrix, instances);
  const impact = matrixOf(pool, 16), color = new Color();
  pool.getColorAt(16, color);
  assert.equal(color.getHex(), 0x887766);
  const r = 3 / 20 * (.23 + .5 * .30);
  const scale = new Vector3().setFromMatrixScale(impact);
  assert.ok(scale.distanceTo(new Vector3(r, r*.55, r)) < 1e-6);
  const position = new Vector3().setFromMatrixPosition(impact);
  assert.ok(position.distanceTo(new Vector3(x/20, .52, y/20)) < 1e-5);
});

test('valley: enemy blast outlines have twelve gaps while grenades keep a continuous rim', () => {
  const world = worldFor(1), effects = makeEffects(), fx = fxNew(false);
  const blast = { pos: { ...world.p.pos }, r: 80, fuse: .4, total: 1, damage: 4 };
  world.blasts = [{ ...blast, side: 'them', tag: 'shell' }, { ...blast, side: 'us', tag: 'grenade' }];
  effects.update(world,fx);
  const hostile = instanced(effects.root, 'blast-warning');
  const friendly = instanced(effects.root, 'blast-friendly');
  assert.equal(hostile.count,1);
  assert.equal(friendly.count,1);
  assert.deepEqual(matrixOf(friendly),matrixOf(hostile));
  const plain = Array.from(friendly.geometry.index!.array);
  assert.equal(plain.length, 48 * 6 * 3);
  assert.deepEqual(Array.from(hostile.geometry.index!.array),plain.filter((_,i) => i%24 < 18));
  world.blasts.length = 0;
  effects.update(world,fx);
  assert.equal(hostile.count + friendly.count,0);
});

test('valley: sniper dashes widen during lock without shifting the end of the warning', () => {
  const world = worldFor(1), effects = makeEffects(), fx = fxNew(false);
  const { x,y } = world.p.pos;
  const enemy = spawn(world,'sniper',{ x, y },0,false);
  enemy.aimAt = { x: x + 300, y };
  const aim = instanced(effects.root,'aim-warning');
  for (const [remaining, width] of [[1.4,.083],[.7,.14525],[.001,.20741]] as const) {
    enemy.aimT = remaining;
    effects.update(world,fx);
    assert.equal(aim.count,1);
    const transform = matrixOf(aim);
    assert.ok(Math.abs(new Vector3().setFromMatrixScale(transform).x - width) < .0001);
    const tip = new Vector3(0,0,.5).applyMatrix4(transform);
    assert.ok(Math.abs(tip.x - (x+560)/20) < .00001);
    assert.ok(Math.abs(tip.z-y/20) < .00001);
  }
});

test('valley: nearby cases cast and receive light on the snow without a permanent shadow pass', () => {
  const world = worldFor(1), effects = makeEffects(), fx = fxNew(false);
  const cases = instanced(effects.root, 'pickup-cases');
  const { x, y } = world.p.pos;
  world.pickups = [{ kind: 'dawai', pos: { x: x + 320, y }, value: 1 }];
  effects.update(world, fx);
  assert.equal(cases.count, 9);
  assert.equal(cases.castShadow, false);
  world.pickups[0]!.pos.x = x + 45;
  effects.update(world, fx);
  assert.ok(cases.castShadow && cases.receiveShadow);
  world.pickups[0]!.value = -1;
  effects.update(world, fx);
  assert.equal(cases.castShadow, false);
  assert.equal(cases.count, 0);
});

test('valley: case edges catch light and worn paint stays on the case batch', () => {
  const effects = makeEffects();
  const cases = instanced(effects.root, 'pickup-cases');
  const { geometry, material } = cases;
  assert.ok(material instanceof MeshStandardMaterial && material.map instanceof DataTexture);
  assert.notEqual(material, instanced(effects.root, 'pickup-canisters').material);
  assert.notEqual(geometry, instanced(effects.root, 'objective-border').geometry);
  geometry.computeBoundingBox();
  assert.deepEqual(geometry.boundingBox!.getSize(new Vector3()).toArray(), [1, 1, 1]);
  const normal = geometry.getAttribute('normal');
  let chamfer = 0;
  for (let i = 0; i < normal.count; i++) {
    if (Math.abs(normal.getX(i) * normal.getZ(i)) > .1) chamfer++;
  }
  assert.ok(chamfer > 0 && normal.count <= 324);
  const { data, width, height } = material.map.image;
  assert.ok(data instanceof Uint8Array);
  assert.ok(width === 128 && height === width && material.map.generateMipmaps);
  const average = (row: number) => {
    let sum = 0;
    for (let i = 0; i < width; i++) sum += data[4 * (row * width + i)]!;
    return sum / width;
  };
  assert.ok(average(64) > average(10) + 28);
  assert.ok(average(125) > average(64));
  let freed = 0;
  material.map.addEventListener('dispose', () => freed++);
  release(effects.root);
  assert.equal(freed, 1);
});

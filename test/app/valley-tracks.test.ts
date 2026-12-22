import assert from 'node:assert/strict';
import { test } from 'node:test';
import { BufferAttribute, Group, InstancedBufferGeometry, Matrix4, Mesh, PlaneGeometry, Vector3, type Object3D } from 'three';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { MissionDef } from '../../src/core/types.ts';
import { bootContact } from '../../src/render/valley/boot-contact.ts';
import { missionBridge } from '../../src/render/valley/bridge.ts';
import { playerView } from '../../src/render/valley/movement.ts';
import { release } from '../../src/render/valley/release.ts';
import { footTracks, type FootSurface } from '../../src/render/valley/tracks.ts';

const snow = [0.70, 0.80, 0.93];
const earth = [0.25, 0.17, 0.11];
const elevation = (x: number, z: number) => x * 0.001 - z * 0.0003;

function terrain(tint: number[]): Group {
  const group = new Group();
  const geometry = new PlaneGeometry(120, 120, 60, 60).rotateX(-Math.PI / 2).translate(30, 0, 30);
  const position = geometry.getAttribute('position');
  const colors = new Float32Array(position.count * 3);
  for (let i = 0; i < position.count; i++) {
    position.setY(i, elevation(position.getX(i), position.getZ(i)));
    colors.set(tint, i * 3);
  }
  geometry.setAttribute('color', new BufferAttribute(colors, 3));
  const floor = new Mesh(geometry);
  floor.name = 'Valley floor';
  group.add(floor);
  return group;
}

function trial(mission: MissionDef, land: Group, bridge: Group | null = null, onPlant?: (surface: FootSurface) => void,
  reducedMotion = false,
) {
  const world = createWorld(mission, 13, expectedLoadout(mission.id));
  const figure = playerView();
  const tracks = footTracks(figure.root, land, mission, bridge, onPlant, reducedMotion);
  function update() {
    figure.update(world);
    tracks.update(world.tick);
  }
  function travel(dx = 0, dz = -5) {
    world.tick++;
    world.p.pos.x += dx;
    world.p.pos.y += dz;
    update();
  }
  function dispose() {
    const scene = new Group();
    scene.add(figure.root, land, tracks.mesh);
    if (bridge) scene.add(bridge);
    release(scene);
  }
  update();
  return { world, figure, tracks, update, travel, dispose };
}

function powderLayer(tracks: Object3D) {
  const mesh = tracks.getObjectByName('Snow powder at planted boots');
  assert.ok(mesh instanceof Mesh && mesh.geometry instanceof InstancedBufferGeometry);
  return { mesh, origin: mesh.geometry.getAttribute('origin') };
}

test('valley tracks: snow spray follows both planted boots at running pace', () => {
  const mission = { ...missionById(1), obstacles: [] };
  const { tracks, travel, world, figure, dispose } = trial(mission, terrain(snow));
  const { mesh, origin } = powderLayer(tracks.mesh);
  const feet = ['left.foot', 'right.foot'].map(name => figure.root.getObjectByName(name)!);
  const emitting = new Set<string>();
  const sole = new Vector3();
  for (let tick = 0; tick < 52; tick++) {
    const count = tracks.mesh.count;
    travel();
    if (tracks.mesh.count === count) continue;
    assert.equal(mesh.visible, true);
    const index = Array.from({ length: origin.count }, (_, i) => i).find(i => origin.getW(i) === world.tick);
    assert.notEqual(index, undefined);
    const x = origin.getX(index!), y = origin.getY(index!), z = origin.getZ(index!);
    const foot = feet.find(joint => {
      joint.updateWorldMatrix(true, false);
      sole.set(0, -.08, -.065).applyMatrix4(joint.matrixWorld);
      return Math.hypot(sole.x - x, sole.z - z) < 1e-5;
    });
    assert.ok(foot);
    emitting.add(foot.name);
    assert.ok(Math.abs(y - elevation(x, z)) < 1e-5);
  }
  assert.equal(emitting.size, 2);
  dispose();
});

test('valley tracks: shuffles leave prints without powder', () => {
  const mission = { ...missionById(1), obstacles: [] };
  const { tracks, travel, dispose } = trial(mission, terrain(snow));
  const { mesh } = powderLayer(tracks.mesh);
  for (let i = 0; i < 50; i++) {
    travel(0, -2.5);
    assert.equal(mesh.visible, false);
  }
  assert.ok(tracks.mesh.count > 0);
  dispose();
});

test('valley tracks: particles freeze on redraw, settle after a gap and respect reduced motion', () => {
  const mission = { ...missionById(1), obstacles: [] };
  const live = trial(mission, terrain(snow));
  const { mesh, origin } = powderLayer(live.tracks.mesh);
  for (let i = 0; i < 40 && !mesh.visible; i++) live.travel();
  assert.equal(mesh.visible, true);
  const before = origin.array.slice();
  const count = live.tracks.mesh.count;
  live.update();
  assert.deepEqual(origin.array, before);
  assert.equal(live.tracks.mesh.count, count);
  live.world.tick += 24;
  live.world.p.pos.y -= 120;
  live.update();
  assert.equal(mesh.visible, false);
  live.dispose();

  const sounds: FootSurface[] = [];
  const reduced = trial(mission, terrain(snow), null, surface => sounds.push(surface), true);
  for (let i = 0; i < 40; i++) reduced.travel();
  assert.ok(reduced.tracks.mesh.count > 0 && sounds.length > 0);
  assert.equal(reduced.tracks.mesh.getObjectByName('Snow powder at planted boots'), undefined);
  reduced.dispose();
});

test('valley tracks: stamp the actual grounded boot on the snow surface', () => {
  const mission = { ...missionById(1), obstacles: [] };
  const steps: FootSurface[] = [];
  const { tracks, travel, figure, dispose } = trial(mission, terrain(snow), null, surface => steps.push(surface));
  const bothFeet = ['left.foot', 'right.foot'].map((name) => figure.root.getObjectByName(name)!);
  const matrix = new Matrix4(), impression = new Vector3(), planted = new Vector3();
  assert.equal(tracks.mesh.count, 0);
  for (let i = 0; i < 52; i++) {
    const previous = tracks.mesh.count;
    travel();
    assert.equal(steps.length, tracks.mesh.count);
    for (let j = previous; j < tracks.mesh.count; j++) {
      tracks.mesh.getMatrixAt(j, matrix);
      impression.setFromMatrixPosition(matrix);
      assert.ok(bothFeet.some((foot) => {
        foot.updateWorldMatrix(true, false);
        return foot.matrixWorld.elements[13]! <= 0.0815
          && Math.hypot(impression.x - planted.set(0, -0.08, -0.065).applyMatrix4(foot.matrixWorld).x,
            impression.z - planted.z) < 0.0001;
      }));
      assert.ok(impression.y > elevation(impression.x, impression.z));
      assert.ok(impression.y - elevation(impression.x, impression.z) < 0.005);
    }
  }
  assert.ok(tracks.mesh.count >= 5 && tracks.mesh.count < 16);
  assert.ok(steps.every(surface => surface === 'snow'));
  dispose();
});

test('valley tracks: stop, turn and redraw without stamping, then recycle a fixed trail', () => {
  const mission = { ...missionById(1), obstacles: [] };
  const steps: FootSurface[] = [];
  const { world, tracks, travel, update, dispose } = trial(mission, terrain(snow), null, surface => steps.push(surface));
  for (let i = 0; i < 25; i++) travel();
  const count = tracks.mesh.count;
  const audible = steps.length;
  assert.ok(count > 0);
  const before = tracks.mesh.instanceMatrix.array.slice();
  world.p.face = Math.PI / 2;
  for (let i = 0; i < 20; i++) travel(0, 0);
  const saved = structuredClone(world);
  for (let i = 0; i < 4; i++) update();
  assert.equal(tracks.mesh.count, count);
  assert.equal(steps.length, audible);
  assert.deepEqual(tracks.mesh.instanceMatrix.array, before);
  assert.deepEqual(world, saved);
  for (let i = 0; i < 160; i++) travel(i < 80 ? 5 : -5, 0);
  assert.equal(tracks.mesh.count, tracks.mesh.instanceMatrix.count);
  assert.notDeepEqual(tracks.mesh.instanceMatrix.array.slice(0, count * 16), before.slice(0, count * 16));
  dispose();
});

test('valley tracks: skip exposed ground, ice and bridge decks', () => {
  const clear = { ...missionById(1), obstacles: [] };
  const wintry = { ...clear, obstacles: [{ kind: 'ice', pos: { x: clear.start.x, y: clear.start.y - 95 }, r: 160 }] } as const;
  const bridgeMission = missionById(16);
  const crossing = terrain(snow);
  const bridge = missionBridge(bridgeMission, crossing);
  assert.ok(bridge);
  for (const [mission, land, deck] of [[clear, terrain(earth), null], [wintry, terrain(snow), null], [bridgeMission, crossing, bridge]] as const) {
    const steps: FootSurface[] = [];
    const view = trial(mission, land, deck, surface => steps.push(surface));
    const { mesh } = powderLayer(view.tracks.mesh);
    for (let i = 0; i < 38; i++) {
      view.travel();
      assert.equal(mesh.visible, false);
    }
    assert.equal(view.tracks.mesh.count, 0);
    assert.equal(view.tracks.mesh.getObjectByName('Boot contact')?.visible, false);
    if (deck) assert.ok(steps.length > 0 && steps.every(surface => surface === 'timber'));
    else assert.deepEqual(steps, []);
    view.dispose();
  }
});

test('valley tracks: one soft contact layer follows both boots and fades with clearance without stamping', () => {
  const plays: FootSurface[] = [];
  const { tracks, figure, dispose } = trial(missionById(1), terrain(snow), null, surface => plays.push(surface));
  const contact = tracks.mesh.getObjectByName('Boot contact');
  assert.ok(contact instanceof Mesh);
  assert.ok(contact.visible && !contact.castShadow && !contact.material.depthWrite);
  const color = contact.geometry.getAttribute('color');
  const position = contact.geometry.getAttribute('position');
  assert.equal(color.itemSize, 4);
  const peak = (index: number) => {
    let peak = 0;
    for (let i = color.count * index / 2; i < color.count * (index + 1) / 2; i++) {
      peak = Math.max(peak, color.getW(i));
      if (color.getW(i) > 0) assert.ok(Math.abs(position.getY(i) - elevation(position.getX(i), position.getZ(i))) < 0.015);
    }
    return peak;
  };
  const left = figure.root.getObjectByName('left.foot')!;
  const right = figure.root.getObjectByName('right.foot')!;
  const planted = peak(0);
  assert.ok(planted > 0.1 && planted < 0.75 && peak(1) > 0.1);
  left.position.y += 0.075;
  tracks.update(1);
  assert.ok(peak(0) > 0 && peak(0) < planted / 2);
  assert.equal(peak(1), planted);
  const held = color.array.slice();
  left.position.y += 0.22;
  tracks.update(1);
  assert.deepEqual(color.array, held);
  tracks.update(2);
  assert.equal(peak(0), 0);
  assert.ok(peak(1) > 0);
  right.position.y += 0.22;
  tracks.update(3);
  assert.equal(contact.visible, false);
  assert.deepEqual(plays, []);
  assert.equal(tracks.mesh.count, 0);
  dispose();
});

test('valley tracks: toe-off shades only the toe and clears when the whole foot lifts', () => {
  const layer = bootContact(() => 0);
  const angle = 0.8;
  const ankle = 0.08 * Math.cos(angle) + 0.216 * Math.sin(angle);
  const foot = new Matrix4().makeRotationX(-angle).setPosition(0, ankle, 0);
  layer.place(0, foot);
  layer.finish();
  const position = layer.mesh.geometry.getAttribute('position');
  const color = layer.mesh.geometry.getAttribute('color');
  assert.ok(layer.mesh.visible);
  for (let i = 0; i < color.count; i++) {
    if (color.getW(i) > 0) assert.ok(position.getZ(i) < 0);
  }
  foot.setPosition(0, ankle + 0.12, 0);
  layer.place(0, foot);
  layer.finish();
  assert.equal(layer.mesh.visible, false);
  release(layer.mesh);
});

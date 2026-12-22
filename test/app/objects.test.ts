import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Box3, Mesh, MeshStandardMaterial, Raycaster, Vector3, type Object3D } from 'three';
import { missionById } from '../../src/core/data/missions.ts';
import { missionCover } from '../../src/render/valley/cover.ts';
import { makeCover, makeMachine } from '../../src/render/valley/objects.ts';
import { release } from '../../src/render/valley/release.ts';

function meshes(model: Object3D): Mesh[] {
  const found: Mesh[] = [];
  model.traverse((child) => { if (child instanceof Mesh) found.push(child); });
  return found;
}

function coverBounds(model: Object3D, radius: number): Box3 {
  const box = new Box3().setFromObject(model);
  const parts = meshes(model);
  assert.ok(parts.length > 0 && parts.length <= 2, 'cover draw call budget');
  let extent = 0;
  for (const part of parts) {
    assert.ok(part.material instanceof MeshStandardMaterial);
    assert.ok(part.receiveShadow);
    const vertices = part.geometry.getAttribute('position');
    for (let i = 0; i < vertices.count; i++) extent = Math.max(extent, Math.hypot(vertices.getX(i), vertices.getZ(i)));
  }
  assert.ok(extent >= radius * 0.72 && extent <= radius * 1.02, `footprint ${extent} at radius ${radius}`);
  assert.ok(Math.abs(box.min.y) < 0.08, `ground contact ${box.min.y}`);
  return box;
}

test('cover boulders and sandbags match the obstacle radius and sit on the ground', () => {
  for (const [kind, radius] of [['rock', 2.3], ['sandbag', 1.1]] as const) {
    const first = makeCover(kind, radius, 47);
    const same = makeCover(kind, radius, 47);
    const changed = makeCover(kind, radius, 61);
    assert.ok(coverBounds(first, radius).max.y > 0.6);
    const values = (model: Object3D) => meshes(model)[0]?.geometry.getAttribute('position').array;
    assert.deepEqual(values(first), values(same));
    assert.notDeepEqual(values(first), values(changed));
  }
});

test('cover rock facets share scene granite and their bases meet the snow', () => {
  const mission = missionById(1);
  const rocks = mission.obstacles.filter(({ kind }) => kind === 'rock').slice(0, 2);
  assert.equal(rocks.length, 2);
  const { root } = missionCover({ ...mission, obstacles: rocks });
  const [first, second] = meshes(root).filter(({ name }) => name === 'Snow-dusted slate outcrop');
  assert.ok(first?.material instanceof MeshStandardMaterial && second?.material instanceof MeshStandardMaterial);
  const granite = first.material.map;
  assert.ok(granite);
  assert.equal(first.material.bumpMap, granite);
  assert.equal(second.material.map, granite);
  assert.equal(second.material.bumpMap, granite);
  for (const mesh of [first, second]) {
    assert.equal(mesh.position.y, -0.025);
    assert.ok(Math.abs(new Box3().setFromObject(mesh).min.y + 0.025) < 1e-6);
    const { position, uv } = mesh.geometry.attributes;
    assert.ok(position && uv && position.count === uv.count && position.count / 3 < 200);
  }

  let releases = 0;
  granite.addEventListener('dispose', () => { releases++; });
  release(root);
  assert.equal(releases, 1);
});

test('outcrops vary their profiles while keeping snow aloft and rock at the base', () => {
  const heights: number[] = [];
  for (let seed = 1; seed <= 16; seed++) {
    const rock = makeCover('rock', 1, seed);
    const height = coverBounds(rock, 1).max.y;
    heights.push(height);
    const [mesh, ...others] = meshes(rock);
    assert.ok(mesh && others.length === 0, 'one draw per outcrop');
    const { position, color } = mesh.geometry.attributes;
    assert.ok(position && color && position.count === color.count);
    assert.ok(position.count / 3 <= 153, 'original boulder triangle budget');
    let crown = 0, foot = 0;
    for (let i = 0; i < position.count; i++) {
      const y = position.getY(i) / height;
      const light = color.getY(i);
      if (y > .85 && light > .55) crown++;
      if (y < .2 && light < .25) foot++;
    }
    assert.ok(crown > 3 && foot > 3, 'powdered crown above weathered stone');
  }
  assert.ok(Math.max(...heights) - Math.min(...heights) > .24, 'mix low slabs with tall blocks');
});

test('timber posts and disabled trucks have grounded distinct cover footprints', () => {
  const postModel = makeCover('post', 2.3, 16);
  const [postMesh, ...extraPostMeshes] = meshes(postModel);
  assert.ok(postMesh);
  assert.equal(extraPostMeshes.length, 0, 'post draw call budget');
  assert.ok(postMesh.geometry.getAttribute('position').count / 3 <= 2_964, 'post triangle budget');
  const post = coverBounds(postModel, 2.3);
  const truckModel = makeCover('truck', 2.1, 18);
  const [truckMesh, ...otherMeshes] = meshes(truckModel);
  assert.ok(truckMesh);
  assert.equal(otherMeshes.length, 0, 'truck draw call budget');
  assert.ok(truckMesh.geometry.getAttribute('position').count / 3 <= 2_200, 'truck triangle budget');
  const truck = coverBounds(truckModel, 2.1);
  assert.ok(post.max.x - post.min.x > truck.max.x - truck.min.x);
  assert.ok(truck.max.z - truck.min.z > post.max.z - post.min.z);
  assert.ok(truck.max.y > 1.45 && post.max.y > 1.75);
});

test('timber shelter shutters leave both rows of panes exposed', () => {
  const post = makeCover('post', 1, 16);
  const direction = new Vector3(0, 0, -1);
  for (const y of [.511, .649]) for (const x of [.14, .265, .43]) {
    const [hit] = new Raycaster(new Vector3(x, y, .8), direction).intersectObject(post);
    assert.ok(hit && Math.abs(hit.point.z - .5715) < 1e-5, `window pane at ${x}, ${y}`);
  }
});

test('timber post glazing sits behind the crossbars and the door brace stands off its boards', () => {
  const post = makeCover('post', 1, 1);
  const front = (x: number, y: number) => {
    const [hit] = new Raycaster(new Vector3(x, y, .8), new Vector3(0, 0, -1)).intersectObject(post);
    assert.ok(hit);
    return hit.point.z;
  };
  const pane = front(.265, .649);
  for (const x of [.2025, .3275]) assert.ok(front(x, .649) > pane + .01);
  assert.ok(front(.265, .58) > pane + .01);
  assert.ok(front(.265, .728) > pane + .03);
  assert.ok(front(-.24, .384) > front(-.31, .384) + .01);
});

test('ice lies flat with a bright surface while wire remains raised', () => {
  const ice = makeCover('ice', 3, 22);
  const wire = makeCover('wire', 2.1, 22);
  const iceMesh = meshes(ice)[0];
  const wireMesh = meshes(wire)[0];
  assert.ok(iceMesh?.material instanceof MeshStandardMaterial);
  assert.ok(wireMesh?.material instanceof MeshStandardMaterial);
  assert.ok(iceMesh.material.roughness < wireMesh.material.roughness);
  assert.equal(iceMesh.castShadow, false);
  assert.ok(coverBounds(ice, 3).max.y < 0.05);
  assert.ok(coverBounds(wire, 2.1).max.y > 0.6);
});

test('the three machine models share a placement origin and turn about the vertical axis', () => {
  for (const kind of ['bunker', 'top', 'drone'] as const) {
    const model = makeMachine(kind);
    const parts = meshes(model);
    assert.equal(parts.length, 1, `draw budget for ${kind}`);
    assert.ok(parts[0]?.material instanceof MeshStandardMaterial);
    const bounds = new Box3().setFromObject(model, true);
    assert.ok(kind === 'drone' ? bounds.min.y > 1.6 && bounds.max.y < 2.1 : Math.abs(bounds.min.y) < 0.02);
    model.position.set(5, 0, -8);
    model.rotation.y = Math.PI / 2;
    const turned = new Box3().setFromObject(model, true);
    assert.ok(Math.abs(turned.min.x - (5 + bounds.min.z)) < 1e-5);
    assert.ok(Math.abs(turned.max.z - (-8 - bounds.min.x)) < 1e-5);
    assert.ok(Math.abs(turned.min.y - bounds.min.y) < 1e-5);
  }
});

test('bunker: two courses of sandbags wrap a forward-facing barrel in one draw', () => {
  const model = makeMachine('bunker');
  const pieces = meshes(model);
  assert.equal(pieces.length, 1);
  const points = pieces[0]!.geometry.getAttribute('position');
  assert.ok(points.count / 3 < 5200);
  const sectors = [new Set<number>(), new Set<number>()];
  let tip = 0;
  for (let i = 0; i < points.count; i++) {
    const x = points.getX(i), y = points.getY(i), z = points.getZ(i);
    if (z < -1.8) {
      assert.ok(Math.abs(x) < .08 && y > .57 && y < .74);
      tip = Math.min(tip, z);
    }
    if (y < .5 && Math.hypot(x,z) > 1.44) {
      const sector = Math.floor((Math.atan2(x,z) / Math.PI + 1) * 6) % 12;
      sectors[y < .25 ? 0 : 1]!.add(sector);
    }
  }
  assert.ok(tip < -1.9);
  assert.deepEqual(sectors.map(row => row.size), [12,12]);
  release(model);
});

test('artillery: both crouched crew silhouettes share the carriage draw', () => {
  const model = makeMachine('top');
  const parts = meshes(model);
  assert.equal(parts.length, 1);
  const mesh = parts[0]!;
  assert.ok(mesh.material instanceof MeshStandardMaterial && mesh.material.vertexColors);
  assert.ok(mesh.geometry.getAttribute('position').count / 3 < 4200);
  const bounds = new Box3().setFromObject(model, true);
  assert.ok(bounds.max.y > 1.10 && bounds.max.y < 1.20);

  // Above the shield there are two separated heads, one on each side of the gun.
  const direction = new Vector3(0, 0, 1);
  const trace = (x: number) => new Raycaster(new Vector3(x, 1.075, -2), direction, 0, 3).intersectObject(mesh);
  assert.ok(trace(-0.74).length > 0);
  assert.equal(trace(0).length, 0);
  assert.ok(trace(0.68).length > 0);
});

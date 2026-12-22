import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Box3, BoxGeometry, DataTexture, Group, Mesh, MeshStandardMaterial, Vector3 } from 'three';
import { missionById } from '../../src/core/data/missions.ts';
import { missionBridge } from '../../src/render/valley/bridge.ts';
import { METRE } from '../../src/render/valley/camera.ts';
import { makeLandscape } from '../../src/render/valley/landscape.ts';
import { release } from '../../src/render/valley/release.ts';

for (const id of [6, 16]) test(`valley bridge: Mission ${id} deck carries the whole walkable route at simulation height`, () => {
  const mission = missionById(id);
  assert.equal(mission.objective.kind, 'hold');
  const width = mission.size.w / METRE;
  const landscape = makeLandscape(width, mission.size.h / METRE);
  const bridge = missionBridge(mission, landscape);
  assert.ok(bridge);
  assert.equal(bridge.name, mission.name);

  const deck = bridge.getObjectByName('Weathered timber deck');
  assert.ok(deck instanceof Mesh && deck.material instanceof MeshStandardMaterial);
  const { zone } = mission.objective;
  const board = new Box3();
  const point = new Vector3();
  const positions = deck.geometry.getAttribute('position');
  const box = new BoxGeometry();
  const plankVertices = box.getAttribute('position').count;
  box.dispose();
  const rows = new Map<number, Box3[]>();
  for (let i = 0; i < positions.count; i += plankVertices) {
    board.makeEmpty();
    for (let j = i; j < i + plankVertices; j++) {
      board.expandByPoint(point.set(positions.getX(j), positions.getY(j), positions.getZ(j)));
    }
    assert.ok(board.max.y > 0 && board.max.y < 0.04);
    const row = rows.get(board.min.z) ?? [];
    row.push(board.clone());
    rows.set(board.min.z, row);
  }
  let coveredZ = zone.y / METRE;
  for (const [z, planks] of rows) {
    assert.ok(Math.abs(z - coveredZ) < 0.02, 'only narrow seams separate plank rows');
    let coveredX = -0.24;
    for (const plank of planks) {
      assert.ok(Math.abs(plank.min.x - coveredX) < 0.02, 'planks span the full path');
      coveredX = plank.max.x;
      coveredZ = plank.max.z;
    }
    assert.ok(coveredX >= width);
  }
  assert.ok(Math.abs(coveredZ - (zone.y + zone.h) / METRE) < 0.02);

  const map = deck.material.map;
  assert.ok(map instanceof DataTexture && deck.material.bumpMap === map);
  const { data, width: pixels } = map.image;
  assert.ok(data);
  const bandMean = (u: number) => {
    let total = 0;
    for (let v = 0; v < pixels; v++) total += data[(v * pixels + Math.floor(u * pixels)) * 4 + 1]!;
    return total / pixels;
  };
  assert.ok(bandMean(0.055) > bandMean(0.52) * 1.35, 'snow builds up on the deck side away from traffic');

  const trusses = bridge.getObjectByName('Steel trusses and cable rails');
  assert.ok(trusses instanceof Mesh);
  const beams = trusses.geometry.getAttribute('position');
  for (let i = 0; i < beams.count; i++) {
    const x = beams.getX(i), y = beams.getY(i);
    if (x >= 0 && x <= width) assert.ok(y < 0 || y > 2.2, 'the playable deck stays clear');
  }
  release(bridge);
  release(landscape);
});

test('valley bridge: only bridge missions get a ravine, and the scenery releases with the view', () => {
  const mission = missionById(16);
  const width = mission.size.w / METRE;
  const landscape = makeLandscape(width, mission.size.h / METRE);
  const floor = landscape.getObjectByName('Valley floor');
  assert.ok(floor instanceof Mesh);
  const floorVertices = floor.geometry.getAttribute('position');
  const unchanged = floorVertices.clone();
  assert.equal(missionBridge(missionById(7), landscape), null);
  assert.deepEqual(floorVertices.array, unchanged.array);
  const bridge = missionBridge(mission, landscape);
  assert.ok(bridge);
  assert.equal(bridge.children.length, 4);
  landscape.add(bridge);

  const water = bridge.getObjectByName('Glacial whitewater');
  assert.ok(water instanceof Mesh && !Array.isArray(water.material));
  const deck = bridge.getObjectByName('Weathered timber deck');
  assert.ok(deck instanceof Mesh && deck.material instanceof MeshStandardMaterial && deck.material.map);
  const level = new Box3().setFromObject(water).max.y;
  assert.ok(level < -4);
  let bedPoints = 0;
  for (let i = 0; i < floorVertices.count; i++) {
    const z = floorVertices.getZ(i);
    if (z < 31 || z > 57) assert.equal(floorVertices.getY(i), unchanged.getY(i));
    else if (floorVertices.getY(i) < level && floorVertices.getX(i) < 0) bedPoints++;
  }
  assert.ok(bedPoints > 0, 'carved river bed extends beyond the deck');
  let disposed = false, weatherDisposed = false;
  water.geometry.addEventListener('dispose', () => { disposed = true; });
  deck.material.map.addEventListener('dispose', () => { weatherDisposed = true; });
  release(landscape);
  assert.equal(disposed, true);
  assert.equal(weatherDisposed, true);
  assert.equal(landscape.children.length, 0);
});

test('valley bridge: both rivers advect foam and ripples by tick without replacing their resources', () => {
  for (const id of [6, 16]) {
    const bridge = missionBridge(missionById(id), new Group());
    assert.ok(bridge);
    const river = bridge.getObjectByName('Glacial whitewater');
    assert.ok(river instanceof Mesh && river.material instanceof MeshStandardMaterial);
    const { map, bumpMap } = river.material;
    assert.ok(map && bumpMap);
    assert.notEqual(map.offset, bumpMap.offset);
    assert.equal(map.source, bumpMap.source);
    const positions = river.geometry.getAttribute('position');
    const version = map.source.version;
    const offsets = () => [map.offset.x, map.offset.y, bumpMap.offset.x, bumpMap.offset.y];

    bridge.updateWater(15);
    const paused = offsets();
    assert.ok(map.offset.x < bumpMap.offset.x && bumpMap.offset.x < 0);
    bridge.updateWater(15);
    assert.deepEqual(offsets(), paused);
    bridge.updateWater(45);
    assert.ok(map.offset.x < paused[0]! && bumpMap.offset.x < paused[2]!);
    assert.notEqual(bumpMap.offset.y, paused[3]);
    bridge.updateWater(15);
    assert.deepEqual(offsets(), paused);
    bridge.updateWater(10_000_000);
    assert.ok(map.offset.x > -1 && bumpMap.offset.x > -1);
    assert.equal(map.source.version, version, 'flow does not upload texture data again');
    assert.equal(river.geometry.getAttribute('position'), positions);
    assert.equal(bridge.children.length, 4);
    release(bridge);
  }
});

import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Box3, InstancedMesh, Matrix4, Mesh } from 'three';
import { missionById } from '../../src/core/data/missions.ts';
import { missionBridge } from '../../src/render/valley/bridge.ts';
import { METRE } from '../../src/render/valley/camera.ts';
import { makeLandscape } from '../../src/render/valley/landscape.ts';
import { release } from '../../src/render/valley/release.ts';

test('valley bridge: Mission 16 deck carries the whole walkable route at simulation height', () => {
  const mission = missionById(16);
  assert.equal(mission.objective.kind, 'hold');
  const width = mission.size.w / METRE;
  const landscape = makeLandscape(width, mission.size.h / METRE);
  const bridge = missionBridge(mission, landscape);
  assert.ok(bridge);

  const deck = bridge.getObjectByName('Weathered timber deck');
  assert.ok(deck instanceof InstancedMesh);
  const { zone } = mission.objective;
  const board = new Box3();
  const matrix = new Matrix4();
  deck.geometry.computeBoundingBox();
  assert.ok(deck.geometry.boundingBox);
  const rows = new Map<number, Box3[]>();
  for (let i = 0; i < deck.count; i++) {
    deck.getMatrixAt(i, matrix);
    board.copy(deck.geometry.boundingBox).applyMatrix4(matrix);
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

test('valley bridge: only the designated mission gets a ravine, and the scenery releases with the view', () => {
  const mission = missionById(16);
  const width = mission.size.w / METRE;
  const landscape = makeLandscape(width, mission.size.h / METRE);
  const floor = landscape.getObjectByName('Valley floor');
  assert.ok(floor instanceof Mesh);
  const floorVertices = floor.geometry.getAttribute('position');
  const unchanged = floorVertices.clone();
  assert.equal(missionBridge(missionById(6), landscape), null);
  assert.deepEqual(floorVertices.array, unchanged.array);
  const bridge = missionBridge(mission, landscape);
  assert.ok(bridge);
  assert.equal(bridge.children.length, 4);
  landscape.add(bridge);

  const water = bridge.getObjectByName('Glacial whitewater');
  assert.ok(water instanceof Mesh && !Array.isArray(water.material));
  const level = new Box3().setFromObject(water).max.y;
  assert.ok(level < -4);
  let bedPoints = 0;
  for (let i = 0; i < floorVertices.count; i++) {
    const z = floorVertices.getZ(i);
    if (z < 31 || z > 57) assert.equal(floorVertices.getY(i), unchanged.getY(i));
    else if (floorVertices.getY(i) < level && floorVertices.getX(i) < 0) bedPoints++;
  }
  assert.ok(bedPoints > 0, 'carved river bed extends beyond the deck');
  let disposed = false;
  water.geometry.addEventListener('dispose', () => { disposed = true; });
  release(landscape);
  assert.equal(disposed, true);
  assert.equal(landscape.children.length, 0);
});

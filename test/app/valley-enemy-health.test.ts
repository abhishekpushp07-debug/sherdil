import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Matrix4, MeshBasicMaterial, Vector3 } from 'three';
import { vision } from '../../src/core/combat.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { EnemyKind, World } from '../../src/core/types.ts';
import { follow, valleyCamera } from '../../src/render/valley/camera.ts';
import { enemyHealth } from '../../src/render/valley/enemy-health.ts';

function field(id: number) {
  const world = createWorld(missionById(id), 7, expectedLoadout(id));
  world.enemies.length = 0;
  return world;
}

function add(world: World, kind: EnemyKind, dx = 0, dy = -190, fraction = 0.5) {
  spawn(world, kind, { x: world.p.pos.x + dx, y: world.p.pos.y + dy }, 0, false);
  const enemy = world.enemies.at(-1)!;
  enemy.hp *= fraction;
  return enemy;
}

test('valley enemy health: both cameras show damaged heavy enemies and emplacements', () => {
  const world = field(2);
  for (const [index, kind] of (['bhaari', 'bunker', 'top', 'boss'] as const).entries()) {
    add(world, kind, (index - 1.5) * 42);
  }
  add(world, 'sipahi', -120);
  add(world, 'bunker', 130, -240, 1);
  add(world, 'bhaari', 100, -300, 0);
  const bars = enemyHealth(world.m.maxAlive);
  assert.ok(bars.mesh.material instanceof MeshBasicMaterial);
  assert.equal(bars.mesh.material.depthTest, true);
  assert.equal(bars.mesh.material.fog, true);
  const camera = valleyCamera();
  const scale = (index: number) => {
    const transform = new Matrix4();
    bars.mesh.getMatrixAt(index, transform);
    return new Vector3().setFromMatrixScale(transform);
  };
  for (const close of [false, true]) {
    follow(camera, world.p.pos, Infinity, close);
    bars.update(world, camera, vision(world), false);
    assert.equal(bars.mesh.count, 8);
    for (let index = 0; index < 8; index += 2) {
      const track = scale(index), fill = scale(index + 1);
      assert.ok(Math.abs(fill.y / track.y - 3 / 7) < 1e-6);
      assert.ok(fill.x < track.x / 2 && fill.x > track.x * 0.4);
    }
  }
});

test('valley enemy health: respects sight, the camera and the boss mission HUD', () => {
  const world = field(20);
  assert.equal(world.m.objective.kind, 'boss');
  const target = add(world, 'bunker');
  add(world, 'boss', 60);
  add(world, 'top', 360, -70); // Beyond the right edge.
  add(world, 'bhaari', 10, 450); // Behind the eye.
  const camera = valleyCamera();
  follow(camera, world.p.pos);
  const bars = enemyHealth(world.m.maxAlive);
  bars.update(world, camera, vision(world), false);
  assert.equal(bars.mesh.count, 2);

  bars.update(world, camera, 100, false);
  assert.equal(bars.mesh.count, 0);

  target.pos.y = world.p.pos.y + 79; // Below the radio's top edge.
  bars.update(world, camera, vision(world), false);
  assert.equal(bars.mesh.count, 2);
  bars.update(world, camera, vision(world), true);
  assert.equal(bars.mesh.count, 0);
});

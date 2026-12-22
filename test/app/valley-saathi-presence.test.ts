import assert from 'node:assert/strict';
import test from 'node:test';
import { DT, PLAYER, SAATHI_SPEED } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import { cast } from '../../src/render/valley/cast.ts';
import { release } from '../../src/render/valley/release.ts';

function rehearsal() {
  const world = createWorld(missionById(4), 1999, expectedLoadout(4));
  world.enemies.length = 0;
  const ally = { kind: 'rifle' as const, pos: { x: world.p.pos.x - 36, y: world.p.pos.y + 30 }, cd: 0 };
  world.saathi.push(ally);
  const squad = cast();
  squad.update(world);
  const actor = squad.root.getObjectByName('ally--1')!;
  return { world, ally, squad, actor };
}

test('saathi presence: a search retry has no recoil and a recorded volley still does', () => {
  function rifleAt(cooldown: number) {
    const { world, ally, squad, actor } = rehearsal();
    ally.cd = cooldown;
    world.tick = 1;
    squad.update(world);
    const rifle = actor.getObjectByName('rifle')!;
    const pose = [rifle.position.toArray(), rifle.quaternion.toArray()];
    release(squad.root);
    return pose;
  }
  const resting = rifleAt(0);
  assert.deepEqual(rifleAt(.2), resting);
  assert.notDeepEqual(rifleAt(.45), resting);
});

test('saathi presence: formation steps stay taller than full catch-up strides', () => {
  function averageHeight(speed: number) {
    const { world, ally, squad, actor } = rehearsal();
    const hips = actor.getObjectByName('hips')!;
    let samples = 0;
    for (world.tick = 1; world.tick <= 75; world.tick++) {
      ally.pos.x += speed * DT;
      squad.update(world);
      if (world.tick > 15) samples += hips.position.y;
    }
    release(squad.root);
    return samples / 60;
  }
  assert.ok(averageHeight(PLAYER.speed) > averageHeight(SAATHI_SPEED) + .025);
});

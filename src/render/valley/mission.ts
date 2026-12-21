import { vision } from '../../core/combat.ts';
import type { World } from '../../core/types.ts';
import type { Fx } from '../draw.ts';
import { atmosphere } from './atmosphere.ts';
import { METRE } from './camera.ts';
import { cast, inSight } from './cast.ts';
import { makeEffects } from './effects.ts';
import { makeLandscape } from './landscape.ts';
import { playerView } from './movement.ts';
import { makeCover } from './objects.ts';
import { makeSoldier } from './soldier.ts';

export function missionScene(image: HTMLImageElement, world: World) {
  const sky = atmosphere(image, false);
  const { scene } = sky;
  const { size, obstacles, objective } = world.m;
  const player = playerView();
  const actors = cast();
  const effects = makeEffects();
  scene.add(makeLandscape(size.w / METRE, size.h / METRE), player.root, actors.root, effects.root);
  obstacles.forEach(({ kind, pos, r }, i) => {
    const item = makeCover(kind, r / METRE, i + 1);
    item.position.set(pos.x / METRE, 0, pos.y / METRE);
    scene.add(item);
  });

  const rescue = objective.kind === 'rescue' ? makeSoldier('ally') : null;
  if (rescue) {
    rescue.root.name = 'casualty';
    scene.add(rescue.root);
  }
  function update(fx: Fx): void {
    const { p, goal, m } = world;
    const sight = vision(world);
    const dark = !!m.modifiers.night && goal.flare <= 0 && p.reveal <= 0;
    sky.light(p.pos, sight, dark);
    player.update(world);
    actors.update(world);
    effects.update(world, fx);
    if (rescue && objective.kind === 'rescue') {
      const person = objective.casualties[Math.floor(goal.step / 2)];
      rescue.root.visible = !!person && (p.carrying > 0 || inSight(world, person, sight));
      if (person && rescue.root.visible) {
        rescue.pose(world.tick / 30, 0, 0, true);
        if (p.carrying) {
          rescue.root.rotation.set(0, player.root.rotation.y, Math.PI / 2, 'YXZ');
          rescue.root.position.copy(player.root.position);
          rescue.root.translateY(-0.95);
          rescue.root.translateZ(0.09);
          rescue.root.position.y = 1.5;
        } else {
          rescue.root.rotation.set(-Math.PI / 2, -0.35, 0, 'YXZ');
          rescue.root.position.set(person.x / METRE, 0.29, person.y / METRE + 0.8);
        }
      }
    }
  }
  return { world, scene, camera: player.camera, update, dispose: sky.dispose };
}

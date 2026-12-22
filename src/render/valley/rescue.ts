import { SkinnedMesh, type Group } from 'three';
import type { Vec } from '../../core/types.ts';
import { METRE } from './camera.ts';
import { makeSoldier } from './soldier.ts';

export function rescueView(player: Group) {
  const { root } = makeSoldier('ally');
  root.name = 'casualty';
  const support = player.getObjectByName('chest')!;
  const mesh = root.getObjectByName('uniform');
  // The resting and draped poses occupy a lower, wider volume than a standing ally.
  if (mesh instanceof SkinnedMesh && mesh.boundingSphere) {
    mesh.boundingSphere.center.y = 0.3;
    mesh.boundingSphere.radius = 1.35;
  }
  const bone = (name: string) => root.getObjectByName(name)!;
  const hips = bone('hips'), chest = bone('chest'), head = bone('head');

  // Only this skeleton is unarmed. Its hands now follow the wrists instead of rifle grips.
  const limbs = [-1, 1].map(side => {
    const key = side < 0 ? 'left.' : 'right.';
    const forearm = bone(key + 'forearm'), hand = bone(key + 'grip');
    forearm.add(hand);
    hand.position.set(0, -0.297, 0);
    return { side, forearm, arm: bone(key + 'upperArm'), thigh: bone(key + 'thigh'),
      shin: bone(key + 'shin'), foot: bone(key + 'foot') };
  });
  bone('rifle').scale.setScalar(0);

  function update(point: Vec | undefined, carrying: boolean, seconds: number) {
    root.visible = !!point;
    if (!point) return;
    const breath = Math.sin(seconds * 2.4);
    if (carrying) {
      // Rest across the shoulder straps behind the neck, inheriting the carrier's stride.
      support.updateWorldMatrix(true, false);
      support.matrixWorld.decompose(root.position, root.quaternion, root.scale);
      const sway = Math.sin(seconds * 8.5);
      hips.position.set(0.212, 0.613, 0.266);
      hips.rotation.set(-Math.PI / 2, 0, Math.PI / 2);
      chest.rotation.set(-0.31 + 0.017 * breath, 0, 0.12);
      head.rotation.set(-0.48 + 0.028 * sway, -0.31, 0.08);
      for (const { side, arm, forearm, thigh, shin, foot } of limbs) {
        arm.rotation.set(2.22 + 0.08 * side, 0, 0.11 * side);
        forearm.rotation.set(-0.42 + 0.047 * sway, 0, -0.16 * side);
        thigh.rotation.set(1.34 + 0.12 * side, 0, 0.05 * side);
        shin.rotation.set(-0.54 + 0.055 * sway, 0, 0);
        foot.rotation.set(-0.43, 0.09 * side, 0);
      }
    } else {
      // Sit back against the pack. One arm braces on the ground, the other crosses the chest.
      root.position.set(point.x / METRE, 0, point.y / METRE);
      root.rotation.set(0, -0.35, 0);
      hips.position.set(0, 0.146, 0);
      hips.rotation.set(1.18, 0, 0);
      chest.rotation.set(-0.49 + 0.014 * breath, 0, 0);
      head.rotation.set(-0.49 + 0.02 * breath, 0.22, 0.16);
      for (const { side, arm, forearm, thigh, shin, foot } of limbs) {
        const bent = side < 0;
        arm.rotation.set(bent ? -1.484 - 0.022 * breath : 0.24, 0, side * 0.21);
        forearm.rotation.set(bent ? 0.04 : 1.88, 0, bent ? -0.08 : -0.90);
        const leg = bent ? 2.29 : 1.52;
        const boot = bent ? 0.43 : 1.04;
        const ankle = 0.08 * Math.cos(boot) + 0.086 * Math.sin(boot);
        const knee = hips.position.y + shin.position.y * Math.cos(leg);
        const lower = Math.acos((ankle - knee) / foot.position.y);
        thigh.rotation.set(leg - hips.rotation.x, 0, 0);
        shin.rotation.set(lower - leg, 0, 0);
        foot.rotation.set(boot - lower, 0, 0);
      }
    }
  }
  return { root, update };
}

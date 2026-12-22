import { MathUtils, Quaternion, SkinnedMesh, Vector3, type Group } from 'three';
import { dist2 } from '../../core/geom.ts';
import type { Vec } from '../../core/types.ts';
import { METRE } from './camera.ts';
import { makeSoldier } from './soldier.ts';

const { clamp, lerp, smoothstep } = MathUtils;
const seat = 0.146, recline = 1.18, contact = 1.4;

export function rescueBrace(carrier: Vec, patient: Vec | undefined, base: Vec, progress: number, carrying: boolean): number {
  if (carrying) return .38 * (1 - smoothstep(dist2(carrier, base), 62 ** 2, 154 ** 2));
  if (!patient) return 0;
  const near = 1 - smoothstep(dist2(carrier, patient), (contact * METRE) ** 2, 42 ** 2);
  return .72 * near * smoothstep(progress, .56, .94);
}

export function rescueView(player: Group, reducedMotion = false) {
  const { root } = makeSoldier('ally');
  root.name = 'casualty';
  const support = player.getObjectByName('chest')!;
  const carrierHead = player.getObjectByName('head')!;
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
    // Solve once for a grounded heel. The left knee is bent, the right leg extended.
    const shin = bone(key + 'shin'), foot = bone(key + 'foot');
    const leg = side < 0 ? 2.29 : 1.52;
    const boot = side < 0 ? 0.43 : 1.04;
    const ankle = 0.08 * Math.cos(boot) + 0.086 * Math.sin(boot);
    const knee = seat + shin.position.y * Math.cos(leg);
    const lower = Math.acos((ankle - knee) / foot.position.y);
    return { side, forearm, arm: bone(key + 'upperArm'), thigh: bone(key + 'thigh'), shin, foot,
      restingThigh: leg - recline, restingShin: lower - leg, restingFoot: boot - lower };
  });
  bone('rifle').scale.setScalar(0);

  const anchor = new Vector3(), witness = new Vector3(), turn = new Quaternion();
  const resting = new Quaternion().setFromAxisAngle(new Vector3(0, 1, 0), -0.35);
  let previous: Vec | undefined, last = -1, lift = 0, lowering = false;

  function update(point: Vec | undefined, carrying: boolean, seconds: number, hold?: number) {
    root.visible = !!point;
    const fresh = point !== previous || seconds < last;
    const elapsed = fresh ? 0 : seconds - last;
    previous = point;
    last = seconds;
    if (!point) return;
    const x = point.x / METRE, z = point.y / METRE;
    const dx = player.position.x - x, dz = player.position.z - z;
    const distanceSquared = dx * dx + dz * dz;
    const close = distanceSquared <= contact * contact;

    // Hold is cumulative. If contact breaks, lower back to the original spot from
    // the last supported position instead of dragging the ally after the player.
    if (fresh || hold === undefined) {
      lift = carrying ? 1 : 0;
      lowering = false;
    }
    if (carrying) lowering = false;
    else if (!close && lift > 0) lowering = true;
    const wanted = carrying ? 1 : close && !lowering ? 0.79 * smoothstep(hold ?? 0, 0.75, 1) : 0;
    lift = Math.max(lift - 2.5 * elapsed, Math.min(wanted, lift + 1.32 * elapsed));
    if (lift === 0) lowering = false;
    if (lift > 0 && !lowering) {
      support.updateWorldMatrix(true, false);
      support.matrixWorld.decompose(anchor, turn, root.scale);
    }

    // Draw close, then rise beside the pack and settle across the shoulders.
    const reach = smoothstep(lift, 0, 0.45), rise = smoothstep(lift, 0, 0.87);
    const roll = smoothstep(lift, 0.11, 0.96), trail = smoothstep(lift, 0.36, 1);
    const brace = smoothstep(lift, 0.1, 0.53) * (1 - smoothstep(lift, 0.65, 1));
    const grip = smoothstep(lift, 0.16, 0.305) * (1 - smoothstep(lift, 0.34, 0.64));
    root.position.set(lerp(x, anchor.x, reach), anchor.y * rise, lerp(z, anchor.z, reach));
    root.quaternion.slerpQuaternions(resting, turn, reach);
    const breath = reducedMotion ? 0 : Math.sin(seconds * 2.4);
    const sway = reducedMotion ? 0 : Math.sin(seconds * 8.5);
    hips.position.set(0.212 * reach + 0.23 * brace, lerp(seat, 0.613, rise) + 0.08 * brace,
      0.266 * reach + 0.32 * brace);
    hips.rotation.set(lerp(recline, -Math.PI / 2, roll), 0, Math.PI / 2 * roll);
    chest.rotation.set(lerp(-0.49 + 0.014 * breath, -0.31 + 0.017 * breath, roll), 0, 0.12 * roll);
    let pitch = lerp(-0.49 + 0.02 * breath, -0.48 + 0.028 * sway, trail);
    let yaw = lerp(0.22, -0.31, roll);
    const attention = (1 - smoothstep(distanceSquared, 2.25, 25)) * (1 - smoothstep(lift, .05, .40));
    if (attention > 0 && !carrying) {
      chest.worldToLocal(carrierHead.getWorldPosition(witness)).sub(head.position);
      const level = Math.hypot(witness.x, witness.z);
      // Acknowledge the approaching carrier without turning the planted torso.
      yaw = lerp(yaw, -.65 * witness.x / Math.max(.12, level), attention);
      pitch = lerp(pitch, clamp(Math.atan2(witness.y, level), -.7, .23), attention);
    }
    head.rotation.set(pitch, yaw, 0.16 - 0.08 * roll);
    for (const { side, arm, forearm, thigh, shin, foot, restingThigh, restingShin, restingFoot } of limbs) {
      const left = side < 0;
      const hands = smoothstep(lift, left ? 0.22 : 0.11, left ? 0.84 : 0.76);
      // The bracing hand comes up first to catch the carrier's webbing.
      const bend = lerp(left ? -1.484 - 0.022 * breath : 0.24, 2.22 + 0.08 * side, hands);
      const elbow = lerp(left ? 0.04 : 1.88, -0.42 + 0.047 * sway, hands) + 0.43 * brace;
      arm.rotation.set(left ? lerp(bend, 0.8, grip) : bend, 0, side * (0.21 - 0.1 * hands + 0.18 * brace));
      forearm.rotation.set(left ? lerp(elbow, 1.88, grip) : elbow, 0, lerp(left ? -0.08 : -0.9, -0.16 * side, hands));
      thigh.rotation.set(lerp(restingThigh, 1.34 + 0.12 * side, roll), 0, 0.05 * side * roll);
      shin.rotation.set(lerp(restingShin, -0.54 + 0.055 * sway, trail) - 0.24 * brace, 0, 0);
      foot.rotation.set(lerp(restingFoot, -0.43, trail), 0.09 * side * trail, 0);
    }
  }
  return { root, update };
}

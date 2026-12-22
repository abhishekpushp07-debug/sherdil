import { Quaternion, Vector3 } from 'three';
import type { Rig } from './soldier.ts';
import { gripPose } from './soldier-rifle.ts';

export const BREATH_RATE = 2.8; // radians per second
const unit = (n: number) => Math.max(0, Math.min(1, n));

function smooth(value: number) {
  const t = unit(value);
  return t * t * (3 - 2 * t);
}

export type TravelPose = {
  phase: number; cycleLength: number; stance: number; x: number; z: number; blend: number;
  reducedMotion?: boolean; watch?: number; brace?: number; twist?: number; lead?: number; atEase?: number;
  support?: { x: number; z: number; turn: number; active: boolean; toe?: boolean };
};

// Glance across the pass, settle, then make a shorter check the other way.
function glance(t: number) {
  return smooth((t - .86) / .58) - smooth((t - .08) / .42)
    + .74 * (smooth((t - 4.08) / .56) - smooth((t - 5.26) / .76));
}

function travelLegs({ hips, limbs }: Rig) {
  const feet = limbs.map((leg) => ({ ...leg, target: new Vector3(), yaw: 0, roll: 0, planted: false, back: 0 }));
  const down = new Vector3(0, -1, 0), up = new Vector3(0, 1, 0), right = new Vector3(1, 0, 0);
  const axis = new Vector3(), knee = new Vector3(), shinDirection = new Vector3();
  const shinTurn = new Quaternion(), footTurn = new Quaternion(), pitch = new Quaternion();

  return (travel: TravelPose, run: number, settled: number, drive: number): void => {
    for (const leg of feet) {
      const { side, thigh, shin, foot, target } = leg;
      const px = target.x, pz = target.z, priorYaw = leg.yaw;
      const phase = (travel.phase + (side < 0 ? 0.5 : 0)) % 1;
      const half = travel.cycleLength * travel.stance / 2;
      let reach = half - phase * travel.cycleLength;
      let lift = 0;
      const swing = Math.max(0, (phase - travel.stance) / (1 - travel.stance));
      if (swing > 0) {
        const ease = smooth(swing);
        // Match the stance's backwards foot velocity at both ends of the swing.
        const arc = swing * (1 - swing);
        const follow = arc * (1 - 2 * swing) * (1 - 3.5 * arc);
        reach = -half + 2 * half * ease - travel.cycleLength * (1 - travel.stance) * follow;
        const recovery = 1 + 0.7 * drive * (1 - swing) ** 2;
        lift = Math.sin(Math.PI * swing) ** 2 * (0.05 + 0.19 * run - 0.07 * drive) * recovery * travel.blend;
      }
      // Land closer to the hips and let the back leg finish the stride.
      reach = (reach - 0.34 * half * drive) * travel.blend;
      const lateral = Math.abs(travel.x) * travel.blend;
      target.set(side * (0.102 + 0.027 * lateral + 0.082 * settled) + travel.x * reach,
        0.08 + lift, side * (0.044 * (1 - travel.blend) + 0.102 * lateral + 0.115 * settled) + travel.z * reach);

      // Roll about the sole's front edge (-0.216 m from the ankle) into push-off.
      // Fold the heel early in flight and unwind the boot before landing.
      const push = smooth((phase / travel.stance - 0.52) / 0.8);
      const roll = 1.08 * drive * push * (1 - smooth((swing - 0.16) / 0.66));
      leg.yaw = -0.42 * travel.x * travel.blend - side * (0.07 + 0.09 * settled);
      leg.roll = roll + lift * 2.4 * (1 - drive);
      const rise = Math.sin(roll), turn = 1 - Math.cos(roll);
      const back = 0.216 * turn + 0.08 * rise;
      target.x -= Math.sin(leg.yaw) * back;
      target.z -= Math.cos(leg.yaw) * back;
      target.y += 0.216 * rise - 0.08 * turn;

      // Hold the previous flat sole in world space during a turn. Release
      // before crossing legs, overextending the hip or wrenching the ankle.
      const extension = -shin.position.y - foot.position.y - 0.009;
      const frame = travel.support;
      const plant = frame?.active === true && (frame.toe ? !swing : target.y <= .08 + 1e-6);
      if (plant && leg.planted) {
        const c = Math.cos(frame.turn), s = Math.sin(frame.turn);
        const yaw = priorYaw - frame.turn;
        let x = c*px - s*pz - frame.x, z = s*px + c*pz - frame.z;
        let reach2 = .50**2;
        // At the saathi's faster pace a flat sole can last just one tick.
        // Hold the toe through push-off and let the ankle roll around it.
        if (frame.toe) {
          const shift = back - leg.back;
          x -= Math.sin(yaw) * shift;
          z -= Math.cos(yaw) * shift;
          // Let a raised heel extend the stride without dragging the hips below 80 cm.
          reach2 = extension ** 2 - (.80 - target.y) ** 2;
        }
        const across = x - hips.position.x - thigh.position.x, forward = z - hips.position.z;
        if (side*x > .02 && across*across + forward*forward < reach2 && Math.abs(yaw) < 1.1) {
          target.x = x;
          target.z = z;
          leg.yaw = yaw;
        }
      }
      if (plant && frame.toe) leg.back = back;
      leg.planted = plant;

      // Lower the hips as needed so a long cross-step keeps its boot on the snow.
      const across = target.x - hips.position.x - thigh.position.x;
      const forward = target.z - hips.position.z;
      const height = Math.sqrt(Math.max(0, extension * extension - across * across - forward * forward));
      hips.position.y = Math.min(hips.position.y, target.y + height);
    }

    for (const { thigh, shin, foot, target, yaw, roll } of feet) {
      axis.copy(target).sub(hips.position).sub(thigh.position);
      const distance = axis.length();
      const upper = -shin.position.y, lower = -foot.position.y;
      axis.multiplyScalar(1 / distance);
      const along = (upper * upper + distance * distance - lower * lower) / (2 * distance);
      knee.set(0, 0, -1).addScaledVector(axis, axis.z)
        .setLength(Math.sqrt(Math.max(0, upper * upper - along * along))).addScaledVector(axis, along);
      shinDirection.copy(axis).multiplyScalar(distance).sub(knee).normalize();
      thigh.quaternion.setFromUnitVectors(down, knee.normalize());
      shinTurn.setFromUnitVectors(down, shinDirection);
      shin.quaternion.copy(thigh.quaternion).invert().multiply(shinTurn);
      footTurn.setFromAxisAngle(up, yaw);
      pitch.setFromAxisAngle(right, -roll);
      foot.quaternion.copy(shinTurn).invert().multiply(footTurn).multiply(pitch);
    }
  };
}

function loadMotion({ pack, left, right }: NonNullable<Rig['load']>) {
  const anchor = new Vector3(), joints = [pack, left, right];
  function pivot(joint: typeof pack, x: number, y: number, z: number, pitch: number, roll: number) {
    joint.rotation.set(pitch, 0, roll);
    anchor.set(x, y, z);
    joint.position.copy(anchor).applyQuaternion(joint.quaternion).negate().add(anchor);
  }
  return (phase: number, run: number, carrying: boolean, travel?: TravelPose) => {
    if (!travel || travel.reducedMotion || !run || !travel.blend) {
      for (const joint of joints) {
        joint.position.set(0, 0, 0);
        joint.quaternion.identity();
      }
      return;
    }
    const weight = run * travel.blend * (carrying ? 0.4 : 1);
    // Relative lag at each footfall, analytic in stride phase so a pause or seek
    // never adds momentum. The shoulder straps take a little of the vertical load.
    const step = phase - travel.stance * Math.PI;
    const rebound = Math.sin(2 * step - 0.32) * weight;
    const sway = Math.sin(step - 0.28) * weight;
    pivot(pack, 0, 0.35, 0.145, 0.039 * rebound, 0.037 * sway);
    pack.position.x += 0.004 * sway;
    pack.position.y -= 0.009 * rebound;

    // Each pouch hangs from its belt loop and rocks with the thigh under it.
    const kick = 0.135 * Math.cos(phase - 0.22) * weight;
    pivot(left, -0.186, 0.098, 0.042, -kick, 0.081 * sway - 0.04 * weight);
    pivot(right, 0.186, 0.098, 0.042, kick, 0.081 * sway + 0.04 * weight);
  };
}

export function movement(r: Rig) {
  const load = r.load && loadMotion(r.load);
  const aim = gripPose(r);
  let plant: ReturnType<typeof travelLegs> | undefined;
  const { hips, chest, head, limbs, rifle } = r;
  const rifleY = rifle.position.y, shoulderY = limbs[0]!.upperArm.position.y;
  const axis = new Vector3(), mount = new Quaternion();
  return function pose(timeSeconds: number, runAmount: number, recoil: number, carrying: boolean, travel?: TravelPose) {
    const run = unit(runAmount), kick = unit(recoil);
    const phase = travel ? travel.phase * (2 * Math.PI) : timeSeconds * (2 * Math.PI / 0.54);
    load?.(phase, run, carrying, travel);
    const stride = Math.sin(phase), swing = Math.cos(phase);
    let breath = Math.sin(timeSeconds * BREATH_RATE) * (1 - 0.75 * run);
    const watch = travel?.watch ? smooth(travel.watch) : 0;
    let scan = 0, shoulder = 0;
    if (watch) {
      const t = timeSeconds % 11.8;
      scan = watch * glance(t);
      // The shoulders follow the eyes, but yield immediately to a step or recoil.
      if (!run && !kick) {
        shoulder = watch * glance(t - .13);
        // Exhale into the existing cold-air plume during the opening pullback.
        const exhale = watch * (1 - smooth((timeSeconds - .8) / 1.2));
        breath -= exhale * (Math.sin(timeSeconds * 1.96) + breath);
      }
    }
    const height = 0.962 - run * (0.123 + 0.032 * Math.cos(2 * phase));
    chest.position.y = 0.105 + breath * 0.004;
    const pitch = -0.04 - 0.008 * breath + 0.045 * kick - (carrying ? 0.1 : 0);

    let raise = 0, gaze = 0, bow = 0;
    if (travel) {
      // Use the same ankle solver through the last step. The left boot leads at rest.
      const settled = 1 - smooth(travel.blend);
      const drive = run * unit(-travel.z) * travel.blend;
      // Stay shouldered through acceleration. Drop the barrel gently with speed,
      // independent of torso lean, and leave the carrier's low-ready pose intact.
      const lean = carrying ? 0 : 0.078 * settled;
      const turn = carrying ? 0 : 0.18 + 0.08 * run;
      if (!carrying) {
        raise = 0.15 + lean + 0.008 * breath - (0.15 * travel.z + 0.025) * run;
        gaze = 0.23 * turn + (0.02 * Math.sin(timeSeconds * 0.94) - 0.008) * settled;
      }
      if (travel.atEase) {
        // Ease the weapon and both elbows down together between volleys.
        raise -= .40 * travel.atEase;
        if (!travel.reducedMotion) gaze += .12 * travel.atEase * settled * Math.sin(timeSeconds * 1.14);
      }
      const support = Math.cos(phase - travel.stance * Math.PI);
      const weight = Math.sin(timeSeconds * 1.06);
      const bounce = 0.891 - 0.046 * support * support;
      hips.position.set((0.032 * support + 0.015 * travel.x) * run + (-0.024 + 0.007 * weight) * settled,
        height + (bounce - height) * drive - 0.052 * settled, 0.025 * travel.z * run - 0.021 * settled);
      chest.rotation.set(pitch + 0.15 * travel.z * run - lean,
        (0.092 * stride - 0.045 * travel.x) * run * (carrying ? 1 : 0.5) - turn,
        (-0.034 * support - 0.085 * travel.x) * run + (0.013 + 0.012 * weight) * settled + .019 * shoulder);
      if (travel.brace) {
        // Sit back on bent knees. Yield to a new stride without moving either ankle target.
        const brace = smooth(travel.brace);
        hips.position.x += .052 * brace * settled;
        hips.position.y -= brace * (.25 - .16 * run);
        hips.position.z += brace * (.238 - .208 * run);
        bow = brace * (.41 - .23 * run);
      }
      (plant ??= travelLegs(r))(travel, run, settled, drive);
    } else {
      hips.position.set(-0.024 * swing * run, height, 0);
      chest.rotation.set(pitch - 0.2 * run, 0.136 * stride * run, 0.039 * swing * run);
      for (const { side, thigh, shin, foot } of limbs) {
        const lift = run * Math.max(0, side * swing) * (0.193 - 0.082 * side * stride);
        const ankleHeight = height - 0.08 - lift;
        const reach = side * (0.355 * stride * run - 0.044 * (1 - run));
        const a = -shin.position.y, b = -foot.position.y;
        const d = Math.sqrt(ankleHeight * ankleHeight + reach * reach);
        const bend = Math.acos(Math.min(1, (d*d - a*a - b*b) / (2*a*b)));
        const turn = Math.atan2(reach, ankleHeight) + Math.atan2(b * Math.sin(bend), a + b * Math.cos(bend));
        thigh.rotation.set(turn, 0, 0);
        shin.rotation.set(-bend, 0, 0);
        foot.rotation.set(bend - turn - lift * 2.95, 0, 0);
      }
    }

    head.rotation.set(-0.8 * chest.rotation.x + 0.01 * breath + .045 * Math.abs(scan),
      -0.77 * chest.rotation.y + gaze + .32 * scan, -0.65 * chest.rotation.z + .018 * scan);
    if (bow) {
      // Hinge at the waist and tuck the chin. Counter the local pitch at the
      // shoulder so the weapon and both solved arms retain their aim together.
      chest.rotateX(-bow);
      head.rotateX(-.4 * bow);
      raise += bow;
    }
    rifle.position.y = rifleY;
    if (r.runningKit) {
      // The left hand pumps against the right foot. The blade stays forward
      // while both elbows are solved against the independently moving grips.
      const pump = run * (travel ? Math.sin(Math.PI * travel.stance - phase) : stride);
      limbs[0]!.grip.position.set(-.381, -.241 + .078 * pump, -.196 - .144 * pump);
      limbs[1]!.grip.position.set(.163, -.116 - .052 * pump, -.371 + .049 * pump);
    }
    aim(run, kick, carrying);
    if (raise !== 0) {
      // Rotate the solved rifle and arms together about the line joining both shoulders.
      // Counter the breathing pitch without cancelling recoil or changing either grip.
      mount.setFromAxisAngle(axis.set(1,0,0), raise);
      rifle.position.y -= shoulderY;
      rifle.position.applyQuaternion(mount);
      rifle.position.y += shoulderY;
      rifle.quaternion.premultiply(mount);
      for (const { upperArm } of limbs) upperArm.quaternion.premultiply(mount);
    }
    // Turn the complete, solved shoulder assembly about the vertical axis.
    // The planted legs remain in the travel frame under the hips.
    if (travel?.lead) chest.quaternion.premultiply(mount.setFromAxisAngle(axis.set(0,1,0), travel.lead));
    if (travel?.twist !== undefined) {
      let twist = travel.twist;
      if (kick) {
        // Cancel the horizontal offset of the angled stock on discharge.
        // Preserve recoil pitch and ease the correction out with the kick.
        axis.set(0,0,-1).applyQuaternion(rifle.quaternion).applyQuaternion(chest.quaternion);
        twist -= Math.atan2(-axis.x,-axis.z) * kick;
      }
      if (twist) chest.quaternion.premultiply(mount.setFromAxisAngle(axis.set(0,1,0), twist));
    }
  };
}

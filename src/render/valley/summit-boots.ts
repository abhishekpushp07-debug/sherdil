import { type Object3D, Quaternion, Vector3 } from 'three';
import { smooth } from './land-noise.ts';
import { snowLine } from './summit-land.ts';

// Retain the authored stride and toe roll. Fit each boot to its own patch
// of the shelf, then solve both knees before reaching for the mast.
export function summitBoots(root: Object3D, approach?: (seconds: number) => void) {
  const hips = root.getObjectByName('hips')!;
  const legs = ['left.', 'right.'].map(side => ({
    thigh: root.getObjectByName(side + 'thigh')!,
    shin: root.getObjectByName(side + 'shin')!,
    foot: root.getObjectByName(side + 'foot')!,
    ankle: new Vector3(), boot: new Quaternion(),
  }));
  const down = new Vector3(0,-1,0), slopeAxis = new Vector3(), tilt = new Quaternion();
  const offset = new Vector3(), axis = new Vector3(), knee = new Vector3(), lower = new Quaternion();
  // Sample the last planted left toe and the final stance once, so the
  // transition is identical on a seek, a dropped frame or a repeat view.
  const toePoint = (foot: Object3D) => foot.localToWorld(new Vector3(0,-.08,-.216));
  const left = legs[0]!;
  function anchors(pose: (t: number) => void) {
    pose(2.60);
    const launch = toePoint(left.foot);
    pose(3.25);
    return { launch, landing: legs.map(leg => toePoint(leg.foot)) };
  }
  const step = approach && anchors(approach);
  return (t = 0) => {
    const x = Math.cos(root.rotation.y), z = Math.sin(root.rotation.y);
    slopeAxis.set(x,0,z);
    let height = hips.position.y;
    for (const leg of legs) {
      const { thigh, shin, foot, ankle, boot } = leg;
      boot.copy(thigh.quaternion).multiply(shin.quaternion).multiply(foot.quaternion);
      ankle.copy(foot.position).applyQuaternion(shin.quaternion).add(shin.position)
        .applyQuaternion(thigh.quaternion).add(thigh.position).add(hips.position);
      // Keep the toe's horizontal contact through push-off. The trailing boot
      // can still be on the ramp when the leading one reaches the flat top.
      ankle.add(offset.set(0,-.08,-.216).applyQuaternion(boot));
      if (step && t >= 2.56 && t <= 3.25) {
        // The right boot bears the weight while the left clears the lip.
        const leading = leg === left;
        const blend = leading ? smooth((t - 2.56) / .04) : smooth((t - 2.68) / .10);
        offset.copy(step.landing[leading ? 0 : 1]!);
        if (leading) {
          const u = smooth((t - 2.76) / .24);
          offset.lerp(step.launch, 1 - u);
          ankle.y += .11 * Math.sin(Math.PI * u);
        }
        offset.sub(root.position);
        ankle.x += blend * (x * offset.x - z * offset.z - ankle.x);
        ankle.z += blend * (z * offset.x + x * offset.z - ankle.z);
      }
      const toe = root.position.z + x * ankle.z - z * ankle.x;
      offset.set(0,0,.302).applyQuaternion(boot);
      const heel = toe + x * offset.z - z * offset.x;
      const rise = snowLine(toe) - snowLine(heel);
      tilt.setFromAxisAngle(slopeAxis, Math.atan2(rise, heel - toe));
      boot.premultiply(tilt);
      ankle.y += snowLine(toe) - root.position.y - .004;
      ankle.sub(offset.set(0,-.08,-.216).applyQuaternion(boot));
      const reach = -shin.position.y - foot.position.y - .009;
      axis.copy(ankle).sub(hips.position).sub(thigh.position);
      const room = Math.sqrt(Math.max(0, reach*reach - axis.x*axis.x - axis.z*axis.z));
      height = Math.min(height, ankle.y + room);
    }
    hips.position.y = height;
    for (const { thigh, shin, foot, ankle, boot } of legs) {
      axis.copy(ankle).sub(hips.position).sub(thigh.position);
      const d = axis.length(), a = -shin.position.y, b = -foot.position.y;
      axis.multiplyScalar(1 / d);
      const along = (a*a + d*d - b*b) / (2*d);
      knee.set(0,0,-1).addScaledVector(axis,axis.z)
        .setLength(Math.sqrt(Math.max(0,a*a - along*along))).addScaledVector(axis,along);
      lower.setFromUnitVectors(down, axis.multiplyScalar(d).sub(knee).normalize());
      thigh.quaternion.setFromUnitVectors(down,knee.normalize());
      shin.quaternion.copy(thigh.quaternion).invert().multiply(lower);
      foot.quaternion.copy(lower).invert().multiply(boot);
    }
  };
}

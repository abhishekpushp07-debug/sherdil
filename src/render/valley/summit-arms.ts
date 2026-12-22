import { type Object3D, Quaternion, Vector3 } from 'three';
import { smooth } from './land-noise.ts';

// Keep both gloves connected to the arms while the muzzle is lowered.
// At the summit the lead soldier lets go with his right hand to work
// the telescoping mast while his left hand keeps the rifle across his body.
export function ceremonialArms(root: Object3D, lead: boolean) {
  const rifle = root.getObjectByName('rifle')!;
  const chest = root.getObjectByName('chest')!;
  const hands = ([-1, 1] as const).map(side => {
    const prefix = side < 0 ? 'left.' : 'right.';
    const upper = root.getObjectByName(prefix + 'upperArm')!;
    const lower = root.getObjectByName(prefix + 'forearm')!;
    const glove = root.getObjectByName(prefix + 'grip')!;
    return { side, upper, lower, glove, hold: glove.position.clone() };
  });
  const down = new Vector3(0, -1, 0), end = new Vector3(), direction = new Vector3();
  const elbow = new Vector3(), q = new Quaternion(), contact = new Vector3();
  return (time: number): void => {
    rifle.position.set(.177, .231, -.18);
    rifle.rotation.set(-.81, .97, .08, 'YXZ');
    const grasp = lead ? smooth((time - 3.16) / .29) * smooth((4.97 - time) / .47) : 0;
    if (grasp) {
      // The top is higher than the glove before contact begins.
      // The pole sits between the tips of the glove ridges and the thumb.
      contact.set(-.061, .96 + .52 * smooth((time - 3.44) / .92), .056);
      chest.worldToLocal(contact);
    }
    for (const { side, upper, lower, glove, hold } of hands) {
      end.copy(hold).applyQuaternion(rifle.quaternion).add(rifle.position);
      if (lead && side === 1) {
        glove.quaternion.identity();
        if (grasp) {
          end.lerp(contact, grasp);
          // Keep the fingers stacked along the mast as the shoulders breathe.
          glove.quaternion.slerp(rifle.getWorldQuaternion(q).invert(), grasp);
        }
      }
      direction.subVectors(end, upper.position);
      const d = Math.min(.614, direction.length());
      direction.normalize();
      end.copy(upper.position).addScaledVector(direction, d);
      glove.position.copy(end).sub(rifle.position).applyQuaternion(q.copy(rifle.quaternion).invert());
      const along = (d * d + .307 ** 2 - .308 ** 2) / (2 * d);
      elbow.set(side * .51, -1, .12);
      elbow.addScaledVector(direction, -elbow.dot(direction)).setLength(Math.sqrt(.307 ** 2 - along ** 2));
      elbow.addScaledVector(direction, along);
      q.setFromUnitVectors(down, direction.multiplyScalar(d).sub(elbow).normalize());
      upper.quaternion.setFromUnitVectors(down, elbow.normalize());
      lower.quaternion.copy(upper.quaternion).invert().multiply(q);
    }
  };
}

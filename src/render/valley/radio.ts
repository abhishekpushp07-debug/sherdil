import { type Object3D, Quaternion, Vector3 } from 'three';

// The support hand stays on the fore-end. Work in the frame of the chest,
// so turning or breathing cannot pull the right glove off the ear cup.
export function radioHand(root: Object3D) {
  const head = root.getObjectByName('head')!, rifle = root.getObjectByName('rifle')!;
  const upper = root.getObjectByName('right.upperArm')!, lower = root.getObjectByName('right.forearm')!;
  const glove = root.getObjectByName('right.grip')!;
  const stock = glove.position.clone(), down = new Vector3(0,-1,0);
  const endpoint = new Vector3(), cup = new Vector3(), axis = new Vector3(), elbow = new Vector3();
  const q = new Quaternion(), turn = new Quaternion();
  const palm = new Quaternion().setFromAxisAngle(new Vector3(1,0,0), 1.19);
  const humerus = -lower.position.y;
  // Restore the stock contact before each pose, including skipped frames.
  function reset() {
    glove.position.copy(stock);
    glove.quaternion.identity();
  }
  function reach(t: number) {
    if (t === 0) return;
    // Turn into the receiver so the earpiece comes forward of the shoulder.
    // Leave a little of the watch movement visible while listening.
    head.rotation.y += t * (.68 - .95 * head.rotation.y);
    cup.set(.17,.09,-.01).applyQuaternion(head.quaternion).add(head.position);
    endpoint.copy(stock).applyQuaternion(rifle.quaternion).add(rifle.position).lerp(cup,t);
    const arc = 4 * t * (1 - t);
    endpoint.x += .166 * arc;
    endpoint.z -= .068 * arc;
    q.copy(rifle.quaternion).invert();
    glove.position.copy(endpoint).sub(rifle.position).applyQuaternion(q);
    glove.quaternion.slerp(turn.copy(q).multiply(head.quaternion).multiply(palm),t);
    // Start with the solved elbow. Carry the bend forward as the wrist rises,
    // keeping the forearm on the outside of the harness.
    axis.subVectors(endpoint,upper.position);
    const d = axis.length();
    axis.normalize();
    const along = (d*d + humerus*humerus - .308*.308)/(2*d);
    elbow.copy(lower.position).applyQuaternion(upper.quaternion);
    elbow.lerp(cup.set(.103,-.238,-.295),t);
    elbow.addScaledVector(axis,-elbow.dot(axis)).setLength(Math.sqrt(Math.max(0,humerus*humerus-along*along)));
    elbow.addScaledVector(axis,along);
    q.setFromUnitVectors(down,axis.multiplyScalar(d).sub(elbow).normalize());
    upper.quaternion.setFromUnitVectors(down,elbow.normalize());
    lower.quaternion.copy(upper.quaternion).invert().multiply(q);
  }
  return { reset, reach };
}

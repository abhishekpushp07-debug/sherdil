import { type Object3D, Quaternion, Vector3 } from 'three';

const shoulderAxis = new Vector3(1, 0, 0);
const mount = new Quaternion();

function smooth(value: number): number {
  const t = Math.max(0, Math.min(1, value));
  return t * t * (3 - 2 * t);
}

/** Apply after figure.pose. The rig faces -Z, with its soles on Y = 0. */
export function applyStance(root: Object3D, crouch: number, prone: number): void {
  const lower = smooth(crouch + 2 * prone);
  if (lower === 0) return;
  const lay = smooth(prone);
  const joint = (name: string) => root.getObjectByName(name)!;
  const hips = joint('hips');
  const chest = joint('chest');
  const head = joint('head');
  const rifle = joint('rifle');
  const baseHeight = hips.position.y + (0.60 - hips.position.y) * lower;
  const back = 0.19 * lower;
  // Let the knees come down first, then extend both legs behind the pelvis.
  const extension = Math.max(0, 2.74 * lay - 1.28);
  hips.position.y = baseHeight - 0.45 * (1 - Math.cos(extension));
  hips.position.z += back - 0.41 * lay;

  const lean = 0.36 * lower + 1.08 * lay;
  chest.rotateX(-lean);
  head.rotateX(lean * 0.9);
  // Counter-pitch the solved arms and weapon as one unit about the shoulder line.
  mount.setFromAxisAngle(shoulderAxis, lean + 0.065 * lower + 0.068 * lay);
  const shoulderY = joint('left.upperArm').position.y;
  rifle.position.y -= shoulderY;
  rifle.position.applyQuaternion(mount);
  rifle.position.y += shoulderY;
  rifle.quaternion.premultiply(mount);

  const toe = 1.46 * lay;
  const ankle = 0.08 * Math.cos(toe) + 0.216 * Math.sin(toe);
  for (const side of [-1, 1]) {
    const prefix = side < 0 ? 'left.' : 'right.';
    joint(prefix + 'upperArm').quaternion.premultiply(mount);
    const thigh = joint(prefix + 'thigh');
    const shin = joint(prefix + 'shin');
    const foot = joint(prefix + 'foot');
    const a = -shin.position.y, b = -foot.position.y;
    const reach = back - side * 0.044;
    const h = baseHeight - 0.08;
    const d = Math.sqrt(reach * reach + h * h);
    const bend = Math.acos(Math.min(1, (d * d + a * a - b * b) / (2 * a * d)));
    const turn = (Math.atan2(reach, h) + bend) * (1 - lay) - 1.46 * lay;
    const knee = hips.position.y - a * Math.cos(turn);
    const calf = -Math.acos(Math.max(-1, Math.min(1, (knee - ankle) / b)));
    thigh.rotation.set(turn, side * (0.38 * lay - 0.16 * lower), 0, 'YXZ');
    shin.rotation.set(calf - turn, 0, 0);
    foot.rotation.set(-toe - calf, 0, 0);
  }
}

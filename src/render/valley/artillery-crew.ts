import { BufferAttribute, BufferGeometry, Color, LatheGeometry, Quaternion, SphereGeometry, Vector2, Vector3 } from 'three';
import { block, grain, part, type Paint, type Parts } from './object-geometry.ts';

type Point = readonly [number, number, number];
type Limb = readonly [bend: Point, end: Point];
type Pose = {
  hip: Point;
  chest: Point;
  head: Point;
  arms: readonly [Limb, Limb];
  legs: readonly [Limb, Limb];
};

const JACKET = [[0, 0], [0.01, 0.8], [0.27, 0.93], [0.64, 1], [0.86, 1.04], [1, 0.65], [1, 0]] as const;
const SLEEVE = [[0, 0], [0.02, 0.9], [0.38, 1], [0.71, 0.87], [0.99, 0.74], [1, 0]] as const;
const TROUSER = [[0, 0], [0.02, 1], [0.32, 0.95], [0.74, 0.78], [0.99, 0.74], [1, 0]] as const;
const HELMET = [[0, 0], [0.01, 0.89], [0.09, 1.03], [0.19, 1], [0.64, 0.83], [0.93, 0.48], [1, 0]] as const;
const UP = new Vector3(0, 1, 0);

function cloth(colour: string, light: string, seed: number): Paint {
  const base = new Color(colour), thread = new Color(light);
  return (out, x, y, z, up) => {
    const flecks = grain(x * 2.3, y * 3.1, z * 2.7, seed);
    const fold = Math.cos(y * 39 + x * 11 - z * 14);
    out.copy(base).lerp(thread, 0.32 + 0.32 * flecks + 0.07 * fold + Math.max(0, up) * 0.12);
  };
}

function loft(
  pieces: Parts, from: Point, to: Point, width: number, depth: number,
  profile: readonly (readonly [number, number])[], paint: Paint | string, sides: number,
): void {
  const axis = new Vector3(to[0] - from[0], to[1] - from[1], to[2] - from[2]);
  const length = axis.length();
  const shape = new LatheGeometry(profile.map(([height, radius]) => new Vector2(radius, height)), sides);
  // A closed end has one triangle per sector, not a full quad. Drop its
  // collapsed half before de-indexing the parts into the carriage.
  const stride = (profile.length - 1) * 6;
  const start = profile[0]![1] ? 0 : 3;
  const end = profile.at(-1)![1] ? stride : stride - 3;
  if (start || end < stride) {
    const faces = new Uint16Array(sides * (end - start));
    const source = shape.index!.array;
    for (let i = 0; i < sides; i++) {
      faces.set(source.subarray(i * stride + start, i * stride + end), i * (end - start));
    }
    shape.setIndex(new BufferAttribute(faces, 1));
  }
  shape.scale(width, length, depth).applyQuaternion(new Quaternion().setFromUnitVectors(UP, axis.normalize()));
  part(pieces, shape.translate(...from), paint);
}

function oval(pieces: Parts, at: Point, size: Point, paint: Paint | string): void {
  part(pieces, new SphereGeometry(1, 8, 4).scale(...size).translate(...at), paint);
}

function along(a: Point, b: Point, t: number): Point {
  return [a[0]+t*(b[0]-a[0]), a[1]+t*(b[1]-a[1]), a[2]+t*(b[2]-a[2])];
}

function gauntlet(pieces: Parts, elbow: Point, hand: Point, side: number) {
  const cuff = along(elbow, hand, .73);
  loft(pieces, cuff, along(elbow,hand,1.19), .059,.057,
    [[0,1],[.23,1.01],[.34,.74],[.69,.82],[.88,.69],[1,0]], '#342d28', 7);
  loft(pieces, cuff, along(elbow,hand,.795), .061,.06, [[0,1],[1,1]], '#796346', 7);
  const grip = new SphereGeometry(1,5,4).scale(.024,.035,.028);
  part(pieces, grip.translate(hand[0]-side*.033,hand[1]+.012,hand[2]-.007), '#4c4030');
}

function kneeGuard(pieces: Parts, thigh: Point, knee: Point, foot: Point) {
  // Face the pad out of the bend, including the knee touching the snow.
  const k = new Vector3(...knee);
  const axis = k.clone().sub(new Vector3(...thigh)).normalize()
    .add(k.clone().sub(new Vector3(...foot)).normalize()).normalize();
  k.addScaledVector(axis,.049);
  const shell = new SphereGeometry(1,8,4).scale(.091,.088,.045);
  shell.applyQuaternion(new Quaternion().setFromUnitVectors(new Vector3(0,0,-1), axis));
  part(pieces, shell.translate(k.x,k.y,k.z), cloth('#312a26', '#655649', 5));
  loft(pieces, along(knee,foot,.2), along(knee,foot,.295), .088,.076, [[0,1],[1,.98]], '#6d5c49', 7);
}

function winterKit(pieces: Parts, [x, y, z]: Point) {
  const helmet = cloth('#44382f', '#8a7659', 49);
  const scarf = cloth('#40312a', '#896c50', 8);
  // A loose lower fold turns over the collar and tucks under the goggle strap.
  loft(pieces, [x,y-.156,z+.034], [x,y-.018,z-.015], .114,.103,
    [[0,.85],[.26,1.05],[.43,.88],[.54,.96],[.7,.85],[.86,.92],[1,.78],[1,0]], scarf, 10);
  loft(pieces, [x,y-.049,z-.008], [x,y+.042,z], .094,.097,
    [[0,.94],[.24,1],[.84,1],[1,.94]], '#2c2926', 10);
  const lens: Paint = (out, _x, _y, _z, up) => {
    out.setHex(up > .82 ? 0x192426 : up > .1 ? 0x59716f : 0x102022);
  };
  for (const s of [-1,1]) {
    const glass = new SphereGeometry(1, 8, 5).scale(.046,.026,.024).rotateY(-s*.29);
    part(pieces, glass.translate(x+s*.041,y-.006,z-.087), lens);
  }
  loft(pieces, [x,y+.012,z-.002], [x,y+.141,z+.01], .104,.112, HELMET, helmet, 12);
  loft(pieces, [x,y+.035,z], [x,y+.061,z+.003], .107,.116,
    [[0,1],[1,.945]], '#392e24', 12);
}

function harness(pieces: Parts, hip: Point, chest: Point) {
  // Fit in the jacket's own frame so the pouches lean with each torso.
  const kit: Parts = [];
  const axis = new Vector3(...chest).sub(new Vector3(...hip));
  const h = axis.length();
  const turn = new Quaternion().setFromUnitVectors(UP, axis.normalize());
  const pack = cloth('#473b2e', '#746347', 31);
  const webbing = cloth('#6a5138', '#b59970', 5);
  loft(kit, [0,.084,.151], [0,h-.044,.151], .151,.082,
    [[0,0],[.03,.91],[.16,1],[.91,.98],[1,.81],[1,0]], pack, 8);
  block(kit, [.239,.064,.057], [0,h-.11,.194], '#786249');
  block(kit, [.26,.20,.052], [0,.186,-.117], '#47392c');
  // One folded strip from the front pouch over the shoulder to the
  // pack. Widen the buckle sections directly within the webbing.
  const path = [[.226,-.149],[.246,-.149],[.247,-.154],[.274,-.154],[.275,-.148],
    [h-.027,-.105],[h+.004,-.063],[h+.002,.055],[h-.045,.116],[h-.065,.195],
    [h-.082,.227],[h-.127,.226],[h-.128,.232],[h-.16,.232],[h-.161,.226],
    [.119,.224],[.082,.172]] as const;
  const buckle = (z: number) => z < -.153 || z > .231;
  const trim: Paint = (out,x,y,z,up) => {
    if (buckle(z)) out.setHex(0x372f27);
    else webbing(out,x,y,z,up);
  };
  for (const s of [-1,1]) {
    const x = s*.063;
    block(kit, [.114,.116,.055], [x,.165,-.157], pack);
    block(kit, [.117,.043,.063], [x,.206,-.161], '#846946');
    block(kit, [.023,.059,.012], [x,.17,-.19], '#38332a');
    const tape = new BufferGeometry(), points: number[] = [], faces: number[] = [];
    for (const [y,z] of path) {
      const i = points.length / 3;
      const w = buckle(z) ? .026 : .021;
      points.push(s*.091-w,y,z, s*.091+w,y,z);
      if (i) faces.push(i-2,i,i-1, i-1,i,i+1);
    }
    tape.setAttribute('position', new BufferAttribute(new Float32Array(points), 3));
    tape.setIndex(faces);
    tape.computeVertexNormals();
    part(kit, tape, trim);
  }
  for (const piece of kit) pieces.push(piece.applyQuaternion(turn).translate(...hip));
}

const kneeling: Pose = {
  hip: [0, 0.53, 0.075], chest: [0, 0.92, -0.034], head: [0, 1.025, -0.10],
  arms: [
    [[-0.24, 0.69, -0.09], [-0.185, 0.48, -0.235]],
    [[0.25, 0.75, -0.21], [0.19, 0.69, -0.39]],
  ],
  legs: [
    [[-0.19, 0.105, -0.05], [-0.19, 0.071, 0.275]],
    [[0.19, 0.385, -0.255], [0.20, 0.065, -0.265]],
  ],
};

const crouching: Pose = {
  hip: [-0.032, 0.56, 0.09], chest: [-0.047, 0.876, -0.13], head: [-0.071, 0.972, -0.18],
  arms: [
    [[-0.25, 0.754, -0.273], [-0.23, 0.73, -0.442]],
    [[0.142, 0.671, -0.239], [0.058, 0.59, -0.421]],
  ],
  legs: [
    [[-0.265, 0.318, -0.181], [-0.26, 0.065, -0.241]],
    [[0.163, 0.238, -0.119], [0.192, 0.067, 0.146]],
  ],
};

function crewMember(parts: Parts, pose: Pose, x: number, z: number, turn: number, jacketColour: string): void {
  const pieces: Parts = [];
  const jacket = cloth(jacketColour, '#7c7350', 11);
  const trousers = cloth('#3a3b2c', '#60593c', 27);
  const { hip, chest, head } = pose;
  loft(pieces, hip, chest, 0.211, 0.125, JACKET, jacket, 10);
  oval(pieces, [hip[0], hip[1] + 0.015, hip[2]], [0.167, 0.105, 0.12], trousers);
  for (const [i, side] of ([-1, 1] as const).entries()) {
    const [elbow, hand] = pose.arms[i]!;
    const [knee, foot] = pose.legs[i]!;
    const shoulder: Point = [chest[0] + side * 0.16, chest[1] - 0.045, chest[2] + 0.005];
    loft(pieces, shoulder, along(shoulder,elbow,1.10), 0.084, 0.082, SLEEVE, jacket, 7);
    loft(pieces, along(elbow,hand,-.10), along(elbow,hand,.81), 0.068, 0.064, SLEEVE, jacket, 7);
    gauntlet(pieces, elbow, hand, side);
    const thigh: Point = [hip[0] + side * 0.106, hip[1], hip[2]];
    loft(pieces, thigh, knee, 0.107, 0.096, TROUSER, trousers, 7);
    loft(pieces, knee, foot, 0.085, 0.072, TROUSER, trousers, 7);
    kneeGuard(pieces, thigh, knee, foot);
    loft(pieces, [foot[0],0,foot[2]-.045], [foot[0],.142,foot[2]-.045], .079,.142,
      [[0,0],[0,.96],[.25,1],[.59,.91],[.94,.55],[1,0]],
      (out,_x,y) => { out.setHex(y < .028 ? 0x241f1a : 0x493933); },8);
  }
  winterKit(pieces, head);
  harness(pieces, hip, chest);
  for (const piece of pieces) parts.push(piece.rotateY(turn).translate(x, 0, z));
}

export function addArtilleryCrew(parts: Parts): void {
  crewMember(parts, kneeling, -0.77, 0.43, -0.45, '#443f2f');
  crewMember(parts, crouching, 0.83, 0.32, 0.62, '#4e4535');
}

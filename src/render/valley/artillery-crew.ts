import { Color, LatheGeometry, Quaternion, SphereGeometry, Vector2, Vector3 } from 'three';
import { grain, link, part, type Paint, type Parts } from './object-geometry.ts';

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
  shape.scale(width, length, depth).applyQuaternion(new Quaternion().setFromUnitVectors(UP, axis.normalize()));
  part(pieces, shape.translate(...from), paint);
}

function oval(pieces: Parts, at: Point, size: Point, paint: Paint | string): void {
  part(pieces, new SphereGeometry(1, 9, 6).scale(...size).translate(...at), paint);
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
  const helmet = cloth('#3e4034', '#746d53', 49);
  const { hip, chest, head } = pose;
  loft(pieces, hip, chest, 0.211, 0.125, JACKET, jacket, 10);
  oval(pieces, [hip[0], hip[1] + 0.015, hip[2]], [0.167, 0.105, 0.12], trousers);
  for (const [i, side] of ([-1, 1] as const).entries()) {
    const [elbow, hand] = pose.arms[i]!;
    const [knee, foot] = pose.legs[i]!;
    const shoulder: Point = [chest[0] + side * 0.16, chest[1] - 0.045, chest[2] + 0.005];
    loft(pieces, shoulder, elbow, 0.084, 0.082, SLEEVE, jacket, 8);
    loft(pieces, elbow, hand, 0.068, 0.064, SLEEVE, jacket, 8);
    oval(pieces, hand, [0.043, 0.048, 0.060], '#39362f');
    const thigh: Point = [hip[0] + side * 0.106, hip[1], hip[2]];
    loft(pieces, thigh, knee, 0.107, 0.096, TROUSER, trousers, 8);
    loft(pieces, knee, foot, 0.085, 0.072, TROUSER, trousers, 8);
    oval(pieces, [foot[0], 0.066, foot[2] - 0.053], [0.078, 0.066, 0.133], '#312e27');
  }
  loft(pieces, [head[0], chest[1] - 0.02, chest[2] - 0.026], head, 0.095, 0.078, SLEEVE, '#585143', 8);
  oval(pieces, [head[0], head[1] - 0.015, head[2] - 0.015], [0.079, 0.103, 0.079], '#9d765a');
  loft(pieces, [head[0], head[1] + 0.015, head[2]], [head[0], head[1] + 0.141, head[2] + 0.01],
    0.102, 0.108, HELMET, helmet, 12);
  // Weathered webbing sits proud of the jacket.
  oval(pieces, [chest[0], chest[1] - 0.15, chest[2] + 0.155], [0.136, 0.16, 0.068], '#6a5c3c');
  for (const side of [-1, 1]) {
    link(pieces, [chest[0] + side * 0.118, chest[1] - 0.04, chest[2] - 0.09],
      [hip[0] + side * 0.09, hip[1] + 0.09, hip[2] - 0.114], 0.013, '#746248');
  }
  for (const piece of pieces) parts.push(piece.rotateY(turn).translate(x, 0, z));
}

export function addArtilleryCrew(parts: Parts): void {
  crewMember(parts, kneeling, -0.77, 0.43, -0.45, '#443f2f');
  crewMember(parts, crouching, 0.83, 0.32, 0.62, '#4e4535');
}

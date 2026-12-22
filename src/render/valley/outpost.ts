import { BoxGeometry, BufferAttribute, Color } from 'three';
import { grain as surface, tile } from './land-grain.ts';
import { block, grain, object, part, type Paint, type Parts } from './object-geometry.ts';

const CEDAR = new Color(0x603b28), SUN = new Color(0xc39060), STONE = new Color(0x887c6f);
const frame = '#4a2e20';

// A small timber post with stone infill, a broken shutter and a snow-loaded tin roof.
// Work in fractions of the solid obstacle. Even the overhang sits inside its radius.
export function makePost(radius: number, seed: number) {
  const parts: Parts = [];
  const wood: Paint = (out, x, y, z, up) => {
    const variation = grain(x, y, z, seed);
    out.copy(CEDAR).lerp(SUN, .08 + variation * .32).multiplyScalar(up < -.4 ? .44 : .96);
  };
  const stone: Paint = (out, x, y, z) => {
    out.copy(STONE).multiplyScalar(.48 + grain(x, y, z, seed) * .78);
  };
  block(parts, [1.15, .85, .98], [0, .425, 0], '#352a25');
  for (const side of [-1, 1]) {
    for (let row = 0; row < 4; row++) {
      const n = row % 2 ? 8 : 7;
      for (let i = 0; i < n; i++) {
        const x = (i + .5) / n - .5;
        const y = .037 + .072 * row;
        block(parts, [1.18 / n - .007, .067, .087], [x * 1.18, y, side * (.494 + .01 * grain(i, row, side, seed))], stone);
        block(parts, [.065, .067, .99 / n - .007], [side * .57, y, x * .99], stone);
      }
    }
    for (let i = 0; i < 7; i++) {
      const y = .345 + i * .079;
      block(parts, [.036, .074, .99], [side * .58, y, 0], wood);
      block(parts, [1.16, .074, .033], [0, y, side * .495], wood);
    }
    for (let i = 0; i < 6; i++) {
      block(parts, [1.13 - .178 * i, .07, .054], [0, .912 + i * .073, side * .49], wood);
    }
    for (const end of [-1, 1]) {
      block(parts, [.071, .93, .076], [side * .564, .465, end * .502], frame);
    }
    for (const y of [.298, .87]) {
      block(parts, [1.27, .056, .062], [0, y, side * .53], frame);
      block(parts, [.05, .056, 1.12], [side * .602, y, 0], wood);
    }
    const slope = -side * .533;
    const beam = (length: number, h: number, d: number, y: number, z: number, paint: Paint | string) =>
      part(parts, new BoxGeometry(length, h, d).rotateZ(slope).translate(.35 * side, y, z), paint);
    beam(.81, .062, 1.266, 1.072, 0, '#413633');
    beam(.81, .046, 1.27, 1.121, 0, '#cedee8');
    for (const z of [-.57, -.25, .08, .38, .576]) beam(.787, .068, .05, 1.013, z, wood);
    for (let i = 0; i < 16; i++) {
      const snow = grain(i, side, 6, seed);
      beam(.789 + .064 * snow, .037 + .042 * snow, .081, 1.152, (i - 7.5) * .079, '#e6f2fa');
    }
    for (let i = 0; i < 4; i++) {
      block(parts, [.05, .123 + i * .073, .048], [side * (.45 - i * .102), .935 + i * .036, .528], frame);
    }
  }

  block(parts, [.41, .817, .055], [-.246, .41, .565], '#251f19');
  for (let i = 0; i < 5; i++) block(parts, [.062, .733, .029], [-.38 + .067 * i, .378, .594], wood);
  for (const y of [.14, .627]) block(parts, [.347, .048, .022], [-.24, y, .614], frame);
  block(parts, [.04, .036, .044], [-.127, .406, .623], '#c2a46c');
  block(parts, [.447, .336, .042], [.265, .579, .54], '#231e1b');
  for (let i = 0; i < 3; i++) for (let j = 0; j < 2; j++) {
    const glass = i === 2 && j === 0 ? '#151617' : j ? '#81a1ae' : '#596872';
    block(parts, [.11, .12, .027], [.14 + i * .125, .511 + j * .138, .558], glass);
  }
  block(parts, [.482, .04, .124], [.265, .41, .558], frame);
  block(parts, [.456, .021, .068], [.265, .44, .583], '#d1d9dc');
  part(parts, new BoxGeometry(.108, .353, .03).rotateZ(-.28).translate(.463, .526, .6), wood);
  block(parts, [.082, .414, .08], [0, 1.021, .546], frame);
  const post = object(parts, 'Damaged timber guard post');
  const geometry = post.geometry;
  const pos = geometry.getAttribute('position'), normal = geometry.getAttribute('normal');
  const uv = new Float32Array(pos.count * 2);
  for (let i = 0; i < pos.count; i++) {
    const x = pos.getX(i), y = pos.getY(i), z = pos.getZ(i);
    uv[i * 2] = (Math.abs(normal.getX(i)) > .7 ? z : x) * 1.8;
    uv[i * 2 + 1] = (Math.abs(normal.getY(i)) > .7 ? z : y) * 1.8;
  }
  geometry.setAttribute('uv', new BufferAttribute(uv, 2));
  geometry.scale(radius, radius, radius);
  const map = surface(256, (u, v) => {
    const warp = tile(u, v, 4);
    const fibres = tile(u * .125, v + .047 * warp, 128);
    return .65 + .31 * fibres + .34 * tile(u, v, 256) - .14 * warp;
  });
  post.material.map = post.material.bumpMap = map;
  post.material.bumpScale = .024;
  return post;
}

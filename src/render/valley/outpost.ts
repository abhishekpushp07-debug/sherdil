import { BoxGeometry, BufferAttribute, Color } from 'three';
import { grain as surface, tile } from './land-grain.ts';
import { block, grain, object, part, type Paint, type Parts } from './object-geometry.ts';

const CEDAR = new Color(0x603b28), SUN = new Color(0xc39060), STONE = new Color(0x887c6f);
const SILVERED = new Color(0x8c8071), FROST = new Color(0xe3edf3), PACKED = new Color(0xaabdc8);
const frame = '#4a2e20';

function snowCap(parts: Parts, side: number, slope: number, seed: number): void {
  const snow = new BoxGeometry(.78, .056, 1.252, 5, 1, 5);
  const positions = snow.getAttribute('position');
  const phase = grain(0, side, 6, seed) * Math.PI * 2;
  for (let i = 0; i < positions.count; i++) {
    const x = positions.getX(i), y = positions.getY(i), z = positions.getZ(i);
    const rim = Math.max(0, (side * x - .23) / .16);
    const scallop = .5 + .5 * Math.sin(9 * z + phase);
    const ripples = Math.sin(11 * z + 7 * x + phase) * .009 + Math.sin(11 * x - 4 * z) * .008;
    const drift = y > 0 ? .011 + ripples : 0;
    const ends = Math.max(0, (Math.abs(z) - .38) / .246);
    const recession = ends * (.007 + .012 * Math.sin(13 * x + phase));
    positions.setXYZ(i, x + side * rim * (.004 + .018 * scallop),
      y + drift - rim * (.007 + .011 * scallop), z - Math.sign(z) * recession);
  }
  snow.computeVertexNormals();
  const paint: Paint = (out, x, _y, z, up) => {
    const shade = up > .45 ? .92 + .07 * Math.sin(8 * z + 4 * x + phase) : .21;
    out.copy(PACKED).lerp(FROST, shade);
  };
  part(parts, snow.rotateZ(slope).translate(.35 * side, 1.142, 0), paint);
}

// A timber post with a stone plinth, open shutters and a snow-loaded roof.
// Work in fractions of the solid obstacle. Even the overhang sits inside its radius.
export function makePost(radius: number, seed: number) {
  const parts: Parts = [];
  const wood: Paint = (out, x, y, z, up) => {
    const variation = grain(x, y, z, seed);
    const silvering = Math.max(0, .65 - y) * (.1 + .19 * variation);
    out.copy(CEDAR).lerp(SUN, .08 + variation * .32).lerp(SILVERED, silvering)
      .multiplyScalar(up < -.4 ? .44 : .96);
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
    beam(.815, .022, 1.268, 1.111, 0, '#566269');
    for (const z of [-.57, -.25, .08, .38, .576]) beam(.787, .068, .05, 1.013, z, wood);
    snowCap(parts, side, slope, seed);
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
    const glass = j ? '#81a1ae' : i === 2 ? '#485b66' : '#596872';
    block(parts, [.11, .12, .027], [.14 + i * .125, .511 + j * .138, .558], glass);
  }
  block(parts, [.482, .04, .124], [.265, .41, .558], frame);
  block(parts, [.21, .016, .054], [.148, .436, .586], '#c3d2da');
  block(parts, [.142, .013, .044], [.373, .435, .59], '#d1dce3');
  for (const x of [-.007, .535]) {
    block(parts, [.071, .342, .029], [x, .575, .574], wood);
    for (const y of [.493, .666]) block(parts, [.074, .016, .014], [x, y, .591], '#393839');
  }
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

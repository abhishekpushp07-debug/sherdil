import { BoxGeometry, BufferAttribute, Color, Matrix4, PlaneGeometry } from 'three';
import { grain as surface, tile } from './land-grain.ts';
import { block, grain, link, object, part, type Paint, type Parts } from './object-geometry.ts';
import { foundation } from './outpost-masonry.ts';

const CEDAR = new Color(0x603b28), SUN = new Color(0xc39060);
const SILVERED = new Color(0x8c8071), FROST = new Color(0xe3edf3), PACKED = new Color(0xaabdc8);
const SHADE = new Color(0x84a7bf), DAWN = new Color(0xffdfba);
const frame = '#4a2e20';

// Reserve the last 96 texels across the existing grain map for the six panes.
// A reflected tree line crosses the muntins, while frost forms on each pane's edge.
function glazing(x: number, y: number): number {
  const speck = tile(x, y, 64);
  const mist = tile(x, y, 16) + .5 * speck;
  const edge = Math.min(.5 - Math.abs(x * 3 % 1 - .5), .5 - Math.abs(y * 2 % 1 - .5));
  // Condensation freezes against the cold spacers first. Grow the thicker
  // fringe at the sill, leaving the reflected tree line clear in the centre.
  const ice = Math.min(1, Math.max(0, 1.14 - edge * 4.85 + (mist - .8) * .82 - .23*y));
  const ridge = .45 + .15 * Math.sin(4 * x - 1.5) + .15 * tile(x, 0, 8);
  const branches = Math.abs(x * 13 % 1 - .5) * (1.7 + .4 * Math.sin(y * 147));
  const pine = (1 - branches) * (.05 + .18 * tile(x, .1, 16));
  const sky = Math.min(1, Math.max(0, (y - ridge - pine) * 48));
  const reflection = .075 + .115 * mist + .66 * sky + .1 * Math.sin(6 * y);
  return reflection * (1 - .87*ice) + ice*.91 + .07*speck;
}

// A continuous snow sheet over the ridge. Roll the last two rows back
// under the drifts on all four sides, right into the roof timbers.
function snowCap(parts: Parts, seed: number): void {
  const slope = [[0,1.398],[.072,1.378],[.21,1.308],[.374,1.211],
    [.534,1.118],[.665,1.04],[.708,1.009],[.729,.966],[.686,.913]] as const;
  const gable = [[0,0],[.229,0],[.44,0],[.618,.006],[.649,.039],[.622,.084]] as const;
  const snow = new PlaneGeometry(1,1,16,10);
  const positions = snow.getAttribute('position');
  const phase = grain(0,1,6,seed)*Math.PI*2;
  for (let i = 0; i < positions.count; i++) {
    const u = i%17-8, v = Math.floor(i/17)-5;
    const [width,height] = slope[Math.abs(u)]!, [end,drop] = gable[Math.abs(v)]!;
    const x = Math.sign(u)*width, z = Math.sign(v)*end;
    const drift = Math.sin(13*z + 9*x + phase)*.012 + Math.sin(13*x - 4*z)*.009;
    const rim = Math.max(0,Math.abs(u)-5)/3;
    const edge = Math.max(0,Math.abs(v)-2)/3;
    // Bring the return inside the rake board even at a crest of blown snow.
    const turn = Math.abs(v) === 5;
    const top = turn ? 1.296 - .55*width : height + drift - drop*(1-rim*.76);
    positions.setXYZ(i, turn ? x*.93 : x + Math.sign(x)*rim*drift,top,
      turn ? Math.sign(v)*.595 : z + Math.sign(z)*edge*(drift-.016*rim));
  }
  snow.computeVertexNormals();
  const paint: Paint = (out, x, _y, z, up) => {
    const shade = .2 + .72*Math.max(0,up) + .08*Math.sin(8*z + 4*x + phase);
    out.copy(PACKED).lerp(FROST, shade);
  };
  part(parts,snow,paint);
}

// Wind packs loose snow against the foundation. The path through the
// doorway is kept lower and narrower by footsteps.
function bank(parts: Parts, seed: number) {
  for (const side of [-1,0,1]) {
    const columns = side ? 5 : 8, rows = side ? 2 : 3;
    const sheet = new PlaneGeometry(1,1,columns,rows);
    const pos = sheet.getAttribute('position');
    for (let i = 0; i < pos.count; i++) {
      const column = i % (columns+1), row = Math.floor(i / (columns+1));
      const offset = column / columns - .5;
      const x = offset * (side ? .986 : 1.17);
      const drift = grain(column, side, 0, seed);
      const path = side ? 1 : Math.min(1, .1 + 13*(x+.226)**2);
      const distance = row/rows;
      const depth = side ? .568 : .476;
      const width = side ? .105 : .18;
      const edge = depth + distance*(width + .048*drift);
      const perimeter = row === rows || column === 0 || column === columns;
      const h = perimeter ? -.009 : (.042 + .057*drift)*path*(1-distance**1.5);
      pos.setXYZ(i,x,h,edge);
    }
    sheet.computeVertexNormals();
    part(parts,sheet.rotateY(side*Math.PI/2),(out, x, y, z) => {
      out.copy(PACKED).lerp(FROST, .68 + .17*grain(x,y,z,seed) - y*4.5).multiplyScalar(.85);
    });
  }
}

// A timber post with a stone plinth, open shutters and a snow-loaded roof.
// Work in fractions of the solid obstacle. Even the overhang sits inside its radius.
export function makePost(radius: number, seed: number) {
  const parts: Parts = [], upright: Parts = [], rough: Parts = [], panes: Parts = [];
  const wood: Paint = (out, x, y, z, up) => {
    const variation = grain(x, y, z, seed);
    const course = y < .874 ? Math.round((y - .345) / .079) : 7 + Math.round((y - .912) / .073);
    const board = grain(course, 3, 7, seed);
    const silvering = .08 + .18 * board + Math.max(0, .67 - y) * (.27 + .27 * variation);
    const eaves = Math.max(0, Math.min(1, (y + .48 * Math.abs(x) - 1.06) * 6));
    // The lower edges keep their damp colour and the wood under the eaves
    // is less bleached. A board shares the same base stain along its length.
    const damp = Math.max(0, Math.min(1, (.46 - y) * 6));
    out.copy(CEDAR).lerp(SUN, .04 + board * .21 + variation * .15)
      .lerp(SILVERED, silvering * (1 - .65 * eaves))
      .multiplyScalar(up < -.4 ? .39 : 1.02 - .59 * eaves - .33 * damp);
  };
  const trim: Paint = (out, x, y, z, up) => {
    wood(out, x, y, z, up);
    out.multiplyScalar((.51 + .21 * grain(x, y, z, seed)) * (up > .7 ? 1.4 : 1));
  };
  foundation(rough,seed);
  snowCap(rough,seed);
  const count = (list: Parts) => list.reduce((sum, mesh) => sum + mesh.getAttribute('position').count, 0);
  const bankOffset = count(rough);
  bank(rough,seed);
  block(parts, [1.15, .85, .98], [0, .425, 0], '#352a25');
  for (const side of [-1, 1]) {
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
    for (let i = 0; i < 4; i++) {
      block(upright, [.05, .123 + i * .073, .048], [side * (.45 - i * .102), .935 + i * .036, .528], frame);
    }
  }

  block(parts, [.41, .817, .055], [-.246, .41, .565], '#251f19');
  for (let i = 0; i < 5; i++) block(upright, [.062, .733, .029], [-.38 + .067 * i, .378, .594], wood);
  for (const y of [.14, .627]) block(parts, [.347, .048, .022], [-.24, y, .614], frame);
  block(parts, [.044, .105, .013], [-.127, .406, .615], '#383537');
  link(parts, [-.127,.406,.617], [-.127,.406,.643], .014, '#73604a', 5);
  link(parts, [-.124,.406,.643], [-.204,.397,.645], .009, '#bb9b66', 5);
  const brace = new BoxGeometry(.047, .439, .022);
  brace.applyMatrix4(new Matrix4().makeShear(0, 0, .64, 0, 0, 0));
  part(upright, brace.translate(-.24, .3835, .614), trim);
  block(parts, [.447, .336, .042], [.265, .579, .54], '#231e1b');
  const glass: Paint = (out, x, y) => {
    const high = (y - .45) / .26;
    out.copy(SHADE).lerp(FROST, high).lerp(DAWN, high * (.59 - x))
      .multiplyScalar(y > .69 || y < .46 ? .8 : 1.32);
  };
  for (let i = 0; i < 3; i++) for (let j = 0; j < 2; j++) {
    const pane = new PlaneGeometry(.11, .12).translate(.14 + i * .125, .511 + j * .138, .5715);
    part(panes, pane, glass);
  }
  for (const x of [.063, .467]) block(upright, [.046, .305, .072], [x, .579, .57], trim);
  for (const x of [.2025, .3275]) block(parts, [.019, .293, .043], [x, .58, .568], frame);
  block(parts, [.39, .024, .048], [.265, .58, .569], trim);
  block(parts, [.491, .045, .107], [.265, .728, .563], trim);
  block(parts, [.482, .04, .124], [.265, .41, .558], frame);
  block(parts, [.21, .016, .054], [.148, .436, .586], '#c3d2da');
  block(parts, [.142, .013, .044], [.373, .435, .59], '#d1dce3');
  for (const x of [-.007, .535]) {
    const yaw = x > .265 ? -.34 : .34;
    block(upright, [.071, .342, .029], [x, .575, .574], wood, yaw);
    for (const y of [.493, .666]) block(parts, [.074, .016, .014], [x, y, .591], '#393839', yaw);
  }
  block(upright, [.082, .414, .08], [0, 1.021, .546], frame);
  // Separate grain directions in the same atlas and draw call.
  const uprightStart = count(parts), roughStart = uprightStart + count(upright), glassStart = roughStart + count(rough);
  const post = object([...parts, ...upright, ...rough, ...panes], 'Damaged timber guard post');
  const geometry = post.geometry;
  const pos = geometry.getAttribute('position'), normal = geometry.getAttribute('normal');
  const uv = new Float32Array(pos.count * 2);
  for (let i = 0; i < pos.count; i++) {
    const x = pos.getX(i), y = pos.getY(i), z = pos.getZ(i);
    const across = Math.abs(normal.getX(i)) > .7 ? z : x;
    const along = Math.abs(normal.getY(i)) > .7 ? z : y;
    if (i >= glassStart) {
      uv[i * 2] = x + .5475;
      uv[i * 2 + 1] = .125 + (y - .442) * .906;
    } else if (i >= roughStart + bankOffset) {
      // Planar grain across the two side banks as well as the front.
      uv[i * 2] = .8125 + x*.235;
      uv[i * 2 + 1] = .664 + z*.38;
    } else if (i >= roughStart) {
      const ground = y < .3;
      uv[i * 2] = .8125 + across * (ground ? .24 : .21);
      uv[i * 2 + 1] = ground ? .46 + y*1.6 : .626 + along * .24;
    } else {
      uv[i * 2] = .31 + (i >= uprightStart ? along - .62 : across) * .39;
      uv[i * 2 + 1] = (i >= uprightStart ? across : along) * 1.8;
    }
  }
  geometry.setAttribute('uv', new BufferAttribute(uv, 2));
  geometry.scale(radius, radius, radius);
  const map = surface(256, (u, v) => {
    if (u >= .625) {
      if (v < .43) return glazing((u - .625) / .375, Math.max(0, Math.min(1, (v - .125) * 4)));
      return .59 + .45 * tile(u, v, 256) + .22 * tile(u, v, 64);
    }
    // Bend the growth rings and finer fibres together, with occasional
    // long dark splits. This table is shared by siding, gables and door.
    const warp = tile(u, v, 8);
    const ring = v + .036 * warp + .009 * tile(u, v, 16);
    const fibre = tile(u * .105, ring, 128);
    const split = Math.max(0, 1 - 17 * Math.abs(fibre - .32));
    return .5 + .43 * fibre + .22 * tile(u * .125, ring, 256)
      + .12 * tile(u, v, 256) - .17 * warp - .24 * split;
  });
  post.material.map = post.material.bumpMap = map;
  post.material.bumpScale = .024;
  return post;
}

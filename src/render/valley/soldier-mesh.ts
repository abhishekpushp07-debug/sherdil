import { Bone, BufferGeometry, Color, Float32BufferAttribute, Uint16BufferAttribute, Vector3 } from 'three';
import { canvasU, webbingU } from './soldier-fabric.ts';

export type Point = [number, number, number];
type Ring = [y: number, width: number, depth: number, z?: number, x?: number];
const curve = (v: number, power: number) => Math.sign(v) * Math.abs(v) ** power;

// Work in local joint axes. Bake each part once in bind space into a single indexed skin.
export function tailor(bones: Bone[], detail: boolean, omitCollapsed = false, crowd = false) {
  const optical: number[] = [];
  const positions: number[] = [], colors: number[] = [], uv: number[] = [], indices: number[] = [];
  const joints: number[] = [], weights: number[] = [], joins: number[] = [];
  const offset = new Vector3(), color = new Color();
  let joint = 0;

  function bind(bone: Bone, tint: number) {
    offset.setFromMatrixPosition(bone.matrixWorld);
    joint = bones.indexOf(bone);
    color.setHex(tint);
  }

  function vertex(x: number, y: number, z: number, light: number, u: number, v: number) {
    positions.push(offset.x + x, offset.y + y, offset.z + z);
    colors.push(color.r * light, color.g * light, color.b * light);
    joints.push(joint, 0, 0, 0);
    weights.push(1, 0, 0, 0);
    uv.push(u, v);
  }

  function stitch(base: number, count: number, lowerTip = false, upperTip = false) {
    for (let i = 0; i < count; i++) {
      const a = base + i, b = a + count + 1;
      // A ring collapsed to a pole has no edge. Only the opposite
      // half of each quad contributes to the closed surface.
      if (!lowerTip) indices.push(a, b, a + 1);
      if (!upperTip) indices.push(a + 1, b, b + 1);
    }
  }

  // Chevron lugs face opposite ways at the heel and toe. Keep the gait's
  // pivot points at -216 and +86 mm from the ankle on the same contact plane.
  function tread(foot: Bone) {
    bind(foot, 0x59554d);
    for (const [z, width, bend] of [
      [-.186,.044,-.014], [-.142,.062,-.013], [-.099,.065,-.013],
      [-.056,.062,-.013], [.014,.061,.012], [.056,.046,.014],
    ] as const) {
      const start = positions.length / 3;
      for (const base of [true, false]) {
        for (const [x, end] of [[-1,-1],[0,-1],[1,-1],[1,1],[0,1],[-1,1],[-1,-1]] as const) {
          const along = z + end * .016 + (x === 0 ? bend : 0);
          vertex(x * width, base ? -.08 : -.066, along, base ? 1.6 : .32, canvasU(.5 + x*.32), along*3);
        }
      }
      stitch(start, 6);
      for (let i = 0; i < 2; i++) {
        const a = start + i, b = start + 5 - i;
        indices.push(a, a+1, b, b, a+1, b-1);
      }
    }
  }

  // Insert fabric sections where a loose sleeve or trouser leg compresses around a joint.
  function gathered(rings: Ring[]): Ring[] {
    const result: Ring[] = [];
    for (const [y, w, d, z = 0, x = 0] of rings) {
      const prev = result.at(-1);
      if (prev && w > .04 && prev[1] > .04) {
        const n = Math.ceil((y - prev[0]) / .04);
        for (let i = 1; i < n; i++) {
          const t = i / n, q = 1 - t;
          result.push([y*t + prev[0]*q, w*t + prev[1]*q, d*t + prev[2]*q,
            z*t + (prev[3] ?? 0)*q, x*t + (prev[4] ?? 0)*q]);
        }
      }
      result.push([y,w,d,z,x]);
    }
    return result;
  }

  // Elliptical horizontal sections, bottom to top. Values are half-widths in metres.
  function loft(bone: Bone, tint: number, rings: Ring[], power = 1, cloth: boolean | 'cover' = false, count = detail ? 16 : 8, weave: boolean | 'band' | 'brushed' = false) {
    bind(bone, tint);
    // Preserve every tailoring ring in profile. Trim radial segments on the
    // distant crowd, retaining the same front and back extents at the poles.
    if (crowd) count = Math.max(6, count - 2);
    const depth = crowd && count % 4 === 2 ? 1 / Math.cos(Math.PI / count) : 1;
    const shell = cloth === 'cover';
    const folds = detail && cloth === true && bone.name.includes('.');
    if (folds) rings = gathered(rings);
    for (let j = 0; j < rings.length; j++) {
      const [y, w, d, z = 0, x = 0] = rings[j]!;
      const base = positions.length / 3;
      const edge = j === 0 ? .64 : j === 1 ? .84 : 1;
      for (let i = 0; i <= count; i++) {
        const a = (i / count) * 2 * Math.PI;
        const phase = folds ? 92*y + joint*1.89 + 2.4*Math.sin(2*a + 12*y) + 1.6*Math.cos(a + joint) : 0;
        const crease = folds && w > .04 ? Math.sin(phase) + .45*Math.cos(3*a - y*24) : 0;
        const r = 1 + .07*crease;
        const light = edge + .208*crease + (shell ? .29 + .32*Math.sin(6*a + .85*j) : 0);
        // Project the seam-free centre of a canvas panel onto brushed
        // metal. The grain can cross the crown without pinching at the pole.
        const u = weave === 'brushed' ? (328 + w*Math.cos(a)*151)/512 :
          weave === 'band' ? webbingU(j/(rings.length-1)) :
          cloth ? i/count*.49+.005 : weave ? canvasU(i/count) : 0;
        const v = weave === 'brushed' ? .5 + d*Math.sin(a)*1.8 :
          weave === 'band' ? i/count*1.55 : shell ? .18 + (y-.146)*2.7 : cloth ? y*2.1 : weave ? y*3 : 0;
        vertex(x + w * curve(Math.cos(a), power) * r, y + .0045 * crease,
          z + d * curve(depth * Math.sin(a), power) * r, light, u, v);
      }
      if (detail) joins.push(base,base+count);
      if (j > 0) {
        const lower = rings[j-1]!;
        stitch(base-count-1,count,omitCollapsed && lower[1] === 0 && lower[2] === 0,
          omitCollapsed && w === 0 && d === 0);
      }
    }
  }

  function pad(bone: Bone, tint: number, [x,y,z]: Point, [width,height,depth]: Point, soft = false, slices?: number) {
    const w = width / 2, h = height / 2, d = depth / 2;
    if (crowd && !soft) {
      // Square buckles, webbing ends and rigid equipment need only six faces.
      bind(bone, tint);
      const start = positions.length / 3;
      for (const dy of [-h,h]) {
        for (const [dx,dz] of [[w,d],[-w,d],[-w,-d],[w,-d],[w,d]] as const) {
          vertex(x + dx, y + dy, z + dz, dy > 0 ? 1 : .7, 0, 0);
        }
      }
      stitch(start,4);
      indices.push(start,start+1,start+2,start,start+2,start+3,
        start+5,start+7,start+6,start+5,start+8,start+7);
      return;
    }
    if (!detail) {
      loft(bone, tint, [[y-h,0,0,z,x],[y-h,w,d,z,x],[y+h,w,d,z,x],[y+h,0,0,z,x]],0.43,false,8);
      return;
    }
    // Round the loaded centre of each pocket. Tight rolled edges catch light at the flap.
    bind(bone, tint);
    const count = slices ?? (soft ? (Math.max(w,h,d) > .14 ? 16 : 12) : 8);
    const enamel = bone.name === 'rifle' && !soft;
    const edge = Math.min(h, w, d) * (soft ? .66 : .24);
    const rim = edge / h;
    const profile = soft ? [-1, -1 + rim*.42, -.73 + rim*.62, .73 - rim*.62, 1 - rim*.42, 1]
      : [-1, -1 + rim, 1 - rim, 1];
    // Follow the actual perimeter of a rounded pouch. Equal angular UV steps
    // narrow the weave at the corners and smear it across the exposed flat sides.
    const outline: { a: number; dx: number; dz: number; distance: number }[] = [];
    let distance = 0;
    const seam = soft ? Math.floor(count*.625) : 0; // Hide the UV join against the carrier.
    for (let i = 0; i <= count; i++) {
      const a = 2*Math.PI*(i + .5 + seam) / count;
      const dx = curve(Math.cos(a),soft ? .46 : .18), dz = curve(Math.sin(a),soft ? .46 : .18);
      const prev = outline.at(-1);
      if (prev) distance += Math.hypot(w*(dx-prev.dx),d*(dz-prev.dz));
      outline.push({a,dx,dz,distance});
    }
    const start = positions.length / 3;
    for (let k = 0; k < profile.length; k++) {
      const t = profile[k]!, base = positions.length / 3;
      const end = k === 0 || k === profile.length-1;
      const indent = end ? edge : soft && Math.abs(t) > .74 ? edge*.22 : 0;
      for (const { a, dx, dz, distance: along } of outline) {
        const wrinkle = soft && !end ? Math.sin(3*a + 5*t + 91*z) + .45*Math.sin(a*6 - t*9 + x) : 0;
        const bulge = soft ? .044*(1-t*t) + .022*wrinkle : 0;
        const corner = Math.abs(dx*dz);
        const light = (end ? .52 : 1.01) + .16*t + .19*wrinkle + (soft ? .49*corner : 0);
        const texV = .873 - height*(1-t)*.72 + (end ? .013*dz : 0);
        vertex(x + (w-indent)*dx*(1+bulge),
          y + h*t + .07*edge*wrinkle, z + (d-indent)*dz*(1+bulge),
          light,soft ? canvasU(along/distance) : 0,soft ? texV : enamel ? (end ? -2.9 : -2.1) : 0);
      }
      joins.push(base, base+count);
      if (k > 0) stitch(base-count-1,count);
    }
    // Cap the rings directly, with no degenerate triangles at a collapsed pole.
    const top = positions.length / 3 - count - 1;
    for (let i = 1; i < count-1; i++) {
      indices.push(start,start+i,start+i+1,top,top+i+1,top+i);
    }
  }

  const axis = new Vector3(), u = new Vector3(), v = new Vector3();
  function tube(bone: Bone, tint: number, a: Point, b: Point, radius: number, count = detail ? 6 : 5, canvas = false) {
    bind(bone, tint);
    const barrel = detail && bone.name === 'rifle' && b[2]<-.60;
    if (crowd) count = Math.min(4, count);
    axis.set(b[0]-a[0], b[1]-a[1], b[2]-a[2]).normalize();
    if (Math.abs(axis.z) > 0.9) u.set(0, 1, 0);
    else u.set(0, 0, 1);
    u.cross(axis).normalize();
    v.crossVectors(u, axis);
    const start = positions.length / 3;
    for (const p of [a, b]) {
      for (let i = 0; i <= count; i++) {
        const angle = i * 2 * Math.PI / count, c = Math.cos(angle)*radius, s = Math.sin(angle)*radius;
        vertex(p[0]+u.x*c+v.x*s, p[1]+u.y*c+v.y*s, p[2]+u.z*c+v.z*s,
          1,canvas ? canvasU(i/count) : 0,canvas ? (p === a ? .14 : .86) : barrel ? -2.14 : 0);
      }
    }
    stitch(start, count);
    for (let i = 1; i < count - 1; i++) {
      indices.push(start, start+i, start+i+1);
      const end = start + count + 1;
      indices.push(end, end+i+1, end+i);
    }
  }

  // Lathe a continuous shell around the local -Z axis. Rings can double
  // back over the lip of a lens. Only the two end poles have zero radius.
  function lathe(bone: Bone, y: number, profile: readonly [number, number, number][], x = 0, optic = false) {
    const count = detail ? 12 : 8;
    let pole = true;
    for (let row = 0; row < profile.length; row++) {
      const [depth, radius, tint] = profile[row]!;
      // Keep U at the neutral edge of the fabric map. Both glass faces
      // have a radial interval, separated by the opaque barrel and rims.
      const fromEnd = Math.min(row,profile.length-1-row);
      const surface = optic ? (fromEnd === 0 ? -4 : fromEnd === 1 ? -4.86 : -5) : 0;
      bind(bone, tint);
      const start = positions.length / 3;
      for (let i = 0; i <= count; i++) {
        const a = 2 * Math.PI * i / count;
        vertex(x + radius * Math.cos(a), y + radius * Math.sin(a), -depth, 1, 0, surface);
      }
      if (radius) joins.push(start, start + count);
      if (row) stitch(start - count - 1, count, pole, !radius);
      pole = !radius;
    }
  }

  // Three short embroidered tabs on the outer left sleeve. The backing
  // panel pays for these faces so even a full squad retains its skin budget.
  function shoulderTab(bone: Bone) {
    // The left forearm lifts to the forward grip. Bias the stitch line
    // towards level halfway between that stance and the lowered patrol.
    const tilt = -.57, c = Math.cos(tilt), s = Math.sin(tilt);
    const columns = detail ? [-1, -.46, .46, 1] : [-1, 1];
    for (const [i, tint] of [0xff9933, 0xffffff, 0x138808].entries()) {
      bind(bone, tint);
      const start = positions.length/3, top = .019 - i*.013;
      for (const dy of [0, -.012]) {
        const h = top + dy;
        for (const t of columns) {
          const end = Math.abs(t) === 1;
          const y = (detail ? -.100 : -.115) + h*c - .031*t*s;
          const z = h*s + .031*t*c;
          const x = detail ? (end ? -.1047 : -.1054) : -.107;
          vertex(x, y, z, end && detail ? .71 : 1, 0, 0);
        }
      }
      stitch(start,columns.length-1);
    }
  }

  // Conformal webbing. The path runs along the strap, the vector spans its full width.
  // Rolled selvages catch the light beside the slightly recessed stitching.
  function tape(bone: Bone, tint: number, path: Point[], across: Point, cord = false) {
    bind(bone, tint);
    u.set(...across);
    // A few millimetres of knotted cord only need a raised spine up close.
    const profile = cord ? (detail ? [-.5,0,.5] : [-.5,.5])
      : detail ? [-.5,-.41,-.34,.34,.41,.5] : [-.5,-.34,.34,.5];
    let distance = 0;
    for (let i = 0; i < path.length; i++) {
      const p = path[i]!, prev = path[i-1] ?? p, next = path[i+1] ?? p;
      distance += Math.hypot(p[0]-prev[0],p[1]-prev[1],p[2]-prev[2]);
      axis.set(next[0]-prev[0],next[1]-prev[1],next[2]-prev[2]);
      v.crossVectors(axis,u).normalize().multiplyScalar(Math.min(.002, u.length()*.086));
      const base = positions.length/3;
      for (const t of profile) {
        const edge = Math.abs(t) === .5, welt = Math.abs(t) === .41;
        const rise = edge ? -.65 : welt ? 1 : 0;
        vertex(p[0] + u.x*t + v.x*rise, p[1] + u.y*t + v.y*rise, p[2] + u.z*t + v.z*rise,
          cord ? (detail && edge ? .32 : 1) : edge ? .16 : welt ? 1.88 : 1.02,
          cord ? 0 : webbingU(t+.5), cord ? 0 : .14 + distance*2.8);
      }
      if (i > 0) stitch(base-profile.length,profile.length-1);
    }
  }

  // Sew a shaped panel into bind space, sharing vertices between rows.
  function panel(bone: Bone, across: number, high: number,
    sample: (column: number, row: number) => [number,number,number,number,number?,number?,number?], wrap = false) {
    bind(bone,0);
    for (let j = 0; j <= high; j++) {
      const base = positions.length / 3;
      for (let i = 0; i <= across; i++) {
        const [x,y,z,tint,light = 1,texU = 0,texV = 0] = sample(i,j);
        color.setHex(tint);
        if (texV < -8.09 && texV > -8.92) optical.push(base + i, x, -8-texV);
        vertex(x,y,z,light,texU,texV);
      }
      if (wrap) joins.push(base,base + across);
      if (j) stitch(base-across-1,across);
    }
  }

  // A curved anti-glare lens, with a narrow cold horizon reflected under the brow.
  function lens(bone: Bone, side: number) {
    const steps = crowd ? 6 : 10;
    const shades = [0x101a1d,0x19292a,0x1c363b,0x556a67,0x32474e,0x101718];
    const levels = [-1,-.8,-.18,.04,.39,1];
    for (let row = 0; row < shades.length; row++) {
      bind(bone, shades[row]!);
      const start = positions.length/3;
      for (let i = 0; i <= steps; i++) {
        const p = i*2/steps-1, h = levels[row]!;
        vertex(side*.042 + .039*p, .137 + .021*h*(1-.29*p**4) + .002*p*side,
          -.13 + .009*p*p + .002*h*h, .89 + .35*Math.cos(p*2), 0, 0);
      }
      if (row) stitch(start-steps-1,steps);
    }
  }

  function geometry() {
    const result = new BufferGeometry();
    result.setAttribute('position', new Float32BufferAttribute(positions, 3));
    result.setAttribute('color', new Float32BufferAttribute(colors, 3));
    result.setAttribute('uv', new Float32BufferAttribute(uv, 2));
    result.setAttribute('skinIndex', new Uint16BufferAttribute(joints, 4));
    result.setAttribute('skinWeight', new Float32BufferAttribute(weights, 4));
    result.setIndex(indices);
    result.computeVertexNormals();
    // UV seams split vertices but should not split the smooth lighting on helmets and sleeves.
    const normals = result.getAttribute('normal');
    for (let i = 0; i < joins.length; i += 2) {
      const a = joins[i]!, b = joins[i+1]!;
      u.fromBufferAttribute(normals, a).add(v.fromBufferAttribute(normals, b)).normalize();
      normals.setXYZ(a,u.x,u.y,u.z);
      normals.setXYZ(b,u.x,u.y,u.z);
    }
    // Facet normals near the gasket would bend the reflected skyline into
    // streaks. Follow the tangent to the molded lens across its clear aperture.
    for (let i = 0; i < optical.length; i += 3) {
      const x = optical[i+1]!, h = optical[i+2]!;
      const t = Math.asin(x*Math.sin(1.2)/.097) / 1.2;
      const slope = .128*t*Math.sin(1.2)/(.097*1.2*Math.cos(t*1.2));
      u.set(slope,.29*(2*h-1),-1).normalize();
      normals.setXYZ(optical[i]!,u.x,u.y,u.z);
    }
    return result;
  }
  return { loft, pad, shoulderTab, tube, lathe, tape, lens, panel, tread, geometry, detail };
}

export type Tailor = ReturnType<typeof tailor>;

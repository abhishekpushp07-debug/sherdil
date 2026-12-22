import type { Bone } from 'three';
import { canvasU } from './soldier-fabric.ts';
import type { Cloth } from './soldier-gear.ts';
import type { Tailor } from './soldier-mesh.ts';

// Chamfer the corners of a stamped frame and roll its inner and outer
// edges away from the light. Webbing can pass through the open centre.
function slider({ panel }: Tailor, chest: Bone, x: number, y: number, z: number,
  w: number, h: number, rail: number) {
  const rim = [[-1,-1],[1,-1],[1,1],[-1,1],[-1,-1]] as const;
  const profile = [[0,.007,.33],[0,.002,.86],[.002,0,1.5],[rail,0,1],[rail,.008,.35]] as const;
  panel(chest,8,4,(i,j) => {
    const [sx,sy] = rim[i >> 1]!, [inset,recess,light] = profile[j]!;
    const vertical = (sx === sy) === (i%2 === 0);
    const up = sy*(h-inset-(vertical ? .003 : 0));
    const across = sx*(w-inset-(vertical ? 0 : .003));
    return [x+across,y+up,z+recess+up*.13,0x555447,light];
  },true);
}

export function shoulder(cut: Tailor, chest: Bone, side: number, { web }: Cloth) {
  const x = side*.12;
  slider(cut,chest,x,.302,-.17,.039,.023,.007);
  cut.tube(chest,0x68634f,[x-.035,.302,-.166],[x+.035,.302,-.166],.005,5);
  cut.tape(chest,web,[
    [side*.138,.344,.145],[side*.14,.416,.104],[side*.141,.448,.043],
    [side*.138,.452,-.01],[side*.135,.44,-.072],[side*.128,.402,-.128],
    [x,.329,-.156],[x,.298,-.156],
  ],[-.055,0,0]);
  cut.tape(chest,web,[
    [x,.176,-.137],[x,.261,-.154],[x,.283,-.158],
    [x,.297,-.172],[x,.305,-.173],[x,.31,-.164],[x,.305,-.151],
  ],[.045,0,0]);
}

// A loaded canvas pocket, from the tucked base up under the flap, around
// the rolled lip and back to the carrier. Each row is height, half-width,
// half-depth, centre depth and occlusion, in the chest's local axes.
const pocket = [
  [.083,.036,.002,-.121,.42],[.073,.039,.028,-.171,.58],
  [.087,.042,.034,-.174,.97],[.124,.041,.032,-.176,1.1],
  [.153,.042,.034,-.175,.52],[.158,.043,.038,-.176,.69],
  [.164,.044,.039,-.176,1.2],[.19,.043,.037,-.176,1],
  [.223,.042,.035,-.171,1.14],[.235,.04,.023,-.154,.98],
  [.228,.038,.002,-.117,.61],
] as const;

export function pouches({ panel, tape, tube }: Tailor, chest: Bone, { canvas, web, olive }: Cloth) {
  for (const side of [-1,0,1]) {
    const x = .092*side, z = .008*Math.abs(side);
    panel(chest,12,pocket.length-1,(i,j) => {
      const [y,w,d,centre,light] = pocket[j]!;
      const a = (i/6-1)*Math.PI, s = Math.sin(a), c = Math.cos(a);
      const dx = w*Math.sign(s)*Math.abs(s)**.46;
      const ripple = Math.sin(3*a + 79*y + 1.6*side);
      const depth = centre-d*Math.sign(c)*Math.abs(c)**.46 + .0017*ripple;
      const tuck = j >= 8 ? .006*s*s : 0;
      return [x+dx,y+.002*ripple-tuck,z+depth+.22*side*dx,
        j < 5 ? canvas : web,light+.18*ripple,canvasU(.04+.92*i/12),.828+(y-.234)*2.2];
    },true);
    tape(chest,olive,[[x,.118,z-.209],[x,.136,z-.214],[x,.16,z-.219],
      [x,.189,z-.216],[x,.213,z-.205]],[.026,0,.0057*side]);
    tube(chest,0x383630,[x,.135,z-.211],[x,.135,z-.218],.007,6);
  }
}

// A side-release buckle. The sleeve is wider at the mouth and narrows
// around the two spring ears. The two straps fold behind the end bars.
export function sternum({ panel, tape, tube }: Tailor, chest: Bone, { web }: Cloth) {
  for (const side of [-1,1]) {
    tape(chest,web,[
      [side*.145,.348,-.137],[side*.133,.347,-.151],[side*.105,.344,-.157],
      [side*.061,.339,-.16],[side*.031,.338,-.164],[side*.026,.338,-.155],
    ],[0,side*.027,0]);
    tube(chest,0x383934,[side*.028,.321,-.164],[side*.028,.355,-.164],.004,5);
  }
  // Longitudinal sections through the tongue and housing.
  const body = [
    [-.028,.017,.158,.42],[-.024,.018,.17,1.25],[-.018,.018,.171,.93],
    [-.015,.014,.168,.56],[-.007,.013,.168,.78],[-.006,.017,.171,1.04],
    [-.003,.018,.175,1.37],[.014,.017,.174,.98],[.02,.017,.169,.72],[.027,.016,.161,.49],
  ] as const;
  panel(chest,5,body.length-1,(i,j) => {
    const [x,h,depth,light] = body[j]!;
    const edge = i === 0 || i === 5;
    const y = edge ? 1 : i === 1 || i === 4 ? .94 : .68;
    const z = edge ? -.155 : -depth + (y > .9 ? .003 : 0);
    return [x,.338+(i < 3 ? h : -h)*y,z,0x343631,light*(edge ? .27 : 1)];
  });
  for (const s of [-1,1]) {
    tube(chest,0x666354,[-.018,.338+s*.015,-.166],[-.006,.338+s*.015,-.168],.003,4);
  }
}

// Tuck the insert behind the pouches and under the collar. The span
// tightens under the chest strap, gathering at its two anchor points.
const bib = [
  [.21,.121,.14,.54],[.245,.125,.155,.84],[.279,.124,.155,1.04],
  [.309,.122,.152,.92],[.339,.121,.15,.48],[.363,.119,.151,.99],
  [.385,.111,.139,1.14],[.399,.106,.131,1.18],[.406,.098,.104,.56],
] as const;

export function breastplate({ panel }: Tailor, chest: Bone, { olive }: Cloth) {
  panel(chest,6,bib.length-1,(i,j) => {
    const [y,width,depth,light] = bib[j]!;
    const t = i/3-1, side = Math.abs(t);
    const pull = Math.sin(91*y + 3*t + 6*side);
    const rise = .004*pull + .006*side;
    const recess = (j >= 5 ? .028 : .015)*side**3 + .002*pull;
    return [t*width,y+rise,recess-depth,olive,light+.17*pull,canvasU(.604+t*.366),.32+(y-.21)*2.8];
  });
}

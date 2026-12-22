import type { Bone } from 'three';
import { canvasU } from './soldier-fabric.ts';
import type { Tailor } from './soldier-mesh.ts';

// Horizontal tailoring measurements in the head's axes. The cloth pulls
// tight over the bridge, hangs clear of the lips, then turns under the jaw.
// Height, half-width, half-depth, fore/aft shift, nose relief, ambient light.
const folds = [
  [-.060,.112,.107, .002,0,.58],
  [-.035,.104,.098, .003,0,.72],
  [-.027,.109,.103, .001,0,1.0],
  [-.016,.105,.100, .000,0,.64],
  [-.006,.112,.104,-.002,0,1.15],
  [ .007,.101,.096, .001,0,.42],
  [ .015,.092,.096,-.004,0,.58],
  [ .026,.086,.099,-.011,0,.91],
  [ .036,.084,.101,-.017,0,1.07],
  [ .048,.085,.099,-.016,0,.85],
  [ .056,.088,.098,-.014,0,.92],
  [ .068,.091,.103,-.012,.002,1.12],
  [ .077,.092,.101,-.011,.004,.78],
  [ .087,.093,.101,-.009,.014,.86],
  [ .100,.092,.100,-.008,.027,1.1],
  [ .108,.091,.101,-.007,.023,.95],
  [ .119,.091,.103,-.004,.017,.79],
  [ .133,.093,.103,-.002,.014,.54],
] as const;

export function gaiter({ panel }: Tailor, head: Bone, tint: number) {
  panel(head,24,folds.length-1,(i,j) => {
    const [height,width,depth,z,nose,light] = folds[j]!;
    // A little denser at the nose and looser at the back of the neck.
    const arc = (i/12-1)*Math.PI, a = arc-.28*Math.sin(arc);
    const side = Math.sin(a), c = Math.cos(a), front = Math.max(0,c);
    const relief = front**20;
    const slack = (1-relief)*(.004*Math.sin(3*a+46*height) + .002*Math.sin(6*a-50*height));
    const rise = side*(.007*Math.cos(24*height) + .004*Math.sin(a-52*height));
    // Keep the centre of the gaiter over the canvas piping. Gather the
    // weave at the front so stitches stay fine across the raised bridge.
    return [
      (width+slack)*side, height+rise, z-(depth+slack)*c-nose*relief,
      tint, light + 18*slack, canvasU(.5+.15*(arc+.52*Math.sin(arc))), .38 + height*3.25,
    ];
  },true);
}

// The webbing turns under the jaw and disappears behind the ear seal.
// Two brushed-metal bars capture the weave where it lies flat on the cheek.
export function chinStrap({ tape, tube }: Tailor, head: Bone, side: number) {
  tape(head,0x575449,[
    [side*.019,.007,-.078],[side*.035,.016,-.096],[side*.052,.032,-.098],
    [side*.070,.058,-.082],[side*.086,.082,-.060],[side*.095,.107,-.044],
    [side*.099,.124,-.029],
  ],[.009,-side*.014,side*.011]);
  tube(head,0x86816f,[side*.064,.061,-.092],[side*.075,.044,-.080],.0022,4);
  tube(head,0x746e59,[side*.070,.071,-.085],[side*.081,.054,-.073],.0022,4);
}

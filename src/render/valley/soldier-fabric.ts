import { DataTexture, LinearFilter, LinearMipmapLinearFilter, RepeatWrapping } from 'three';

// Columns 0–255 cover the camouflage, 256–447 the canvas and 448–511 the webbing.
// Inset the patterned areas by three texels to keep filtering away from adjacent panels.
export const canvasU = (fraction: number) => (259 + 186*fraction) / 512;
export const webbingU = (fraction: number) => (451 + 58*fraction) / 512;

const byte = (v: number) => Math.max(0, Math.min(255, v));
const ridge = (d: number, width: number) => Math.max(0, 1 - Math.abs(d) / width);

// One atlas serves the material's colour and bump channels. Allow enough texels on
// either side of each raised seam to keep its light and shade in the phone mip levels.
export function fabric() {
  const data = new Uint8Array(512 * 256 * 4);
  let seed = 1924;
  const noise = Float32Array.from({ length: 256 * 256 }, () =>
    ((seed = Math.imul(seed, 1664525) + 1013904223 >>> 0) / 4294967296));

  function grain(x: number, y: number, k: number) {
    const i = Math.floor(x*k), j = Math.floor(y*k);
    const u = x*k-i, v = y*k-j;
    const a = j*k + i, b = ((j+1)%k)*k + i;
    const r = (i+1)%k-i;
    return (1-v)*((1-u)*noise[a]! + u*noise[a+r]!) + v*((1-u)*noise[b]! + u*noise[b+r]!);
  }

  for (let iy = 0; iy < 256; iy++) for (let ix = 0; ix < 256; ix++) {
    const x = ix/256, y = iy/256, fiber = noise[iy*256 + ix]! - .5;
    const nap = grain(x,y,62), fleck = grain(x,y,105);
    const field = .47*grain(x,y,6) + .32*grain(x,y,13) + .15*grain(x,y,31) + .06*(fiber+.5);
    const thread = (ix+iy)%3 === 0 ? 22 : -11;
    const rub = Math.max(0, fleck + .62*nap + .3*fiber - .96);
    const j = 4*(iy*512 + ix);

    // Broken olive, lichen and peat patches. Hard parts sample the blank corner.
    const blank = ix < 4 && (iy < 4 || iy >= 252);
    const level = field < .36 ? .18 : field < .48 ? .42 : field < .59 ? .76 : 1;
    const cotton = level*(192 + thread + fiber*70 + (nap-.5)*98) + rub*96;
    data[j] = blank ? 255 : byte(cotton*(level === .42 ? .76 : 1.08));
    data[j+1] = blank ? 255 : byte(cotton*(level === .76 ? .82 : 1.02));
    data[j+2] = blank ? 255 : byte(cotton*.85);
    data[j+3] = 255;

    const m = j + 4*256;
    let shade: number;
    if (ix < 192) {
      // Four panels around each bag. Hem and corner ridges follow its UV seams.
      const edge = Math.min(iy,255-iy);
      const corner = (ix+24)%48 - 24 + (nap-.5)*1.6;
      const seam = Math.min(edge-44, Math.abs(corner)*2.2);
      const piping = 59*ridge(seam-4,3.4) - 110*ridge(seam,3.3);
      const stitches = (ix+iy)%7 < 4 ? 158*ridge(seam-5,2.7) : 0;
      const fold = Math.sin(52*x + 6*grain(x,y,9) + 7*y);
      const dust = 166*rub + 124*(nap-.5) + 75*fiber;
      shade = 145 + 194*(field-.5) + 36*fold + thread + dust + piping + stitches;
    } else {
      // Webbing runs lengthwise. Rows of stitching sit just inside the selvage.
      const edge = Math.min(ix-192,255-ix);
      const stitch = iy%11 < 7 ? 168*ridge(edge-10,4) : 0;
      shade = 156 + 108*(nap-.5) + thread + 62*fiber + 87*rub + stitch
        + 70*ridge(edge-5,4) - 115*ridge(edge-15,4) - (iy%6 < 2 ? 36 : 0);
    }
    data[m] = byte(shade + rub*47);
    data[m+1] = byte(shade);
    data[m+2] = byte(shade - rub*28);
    data[m+3] = 255;
  }
  return atlas(data);
}

// Snow camo keeps the original weave, wear and seams. Remove olive and peat
// hues only from the camouflage half, with no second procedural bake.
export function snowFabric(base: DataTexture) {
  const data = new Uint8Array(base.image.data!.buffer.slice(0));
  for (let y = 0; y < 256; y++) for (let x = 0; x < 256; x++) {
    const i = (y*512 + x)*4;
    const grey = byte(41 + (data[i]! + data[i+1]! + data[i+2]!)*.28);
    data[i] = data[i+1] = data[i+2] = grey;
  }
  return atlas(data);
}

function atlas(data: Uint8Array) {
  const map = new DataTexture(data,512,256);
  map.wrapT = RepeatWrapping;
  map.magFilter = LinearFilter;
  map.minFilter = LinearMipmapLinearFilter;
  map.generateMipmaps = true;
  map.anisotropy = 4;
  map.needsUpdate = true;
  return map;
}

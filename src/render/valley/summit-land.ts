import { Color, Float32BufferAttribute, Mesh, MeshStandardMaterial, PlaneGeometry } from 'three';
import { granite } from './land-grain.ts';
import { noise, smooth } from './land-noise.ts';

// A shallow saddle leading to a narrow snow shelf. Keep the footpath smooth
// and taper the edges into steep, broken rock above the cloud layer.
export function snowLine(z: number): number {
  return -.235 * Math.max(0, z);
}

export function summitLand() {
  const shape = new PlaneGeometry(14, 11, 152, 126);
  shape.rotateX(-Math.PI / 2);
  shape.translate(0, 0, 2.5);
  const v = shape.getAttribute('position');
  const colour = new Color(), shale = new Color(0x42434b);
  const tints = new Float32Array(v.count * 3);
  for (let i = 0; i < v.count; i++) {
    const x = v.getX(i), z = v.getZ(i);
    const grit = noise(12 * x, 13 * z);
    const fault = noise(x * 2.5 + z, z * 4.2);
    const band = noise(1.4 * x, z * 1.6);
    const irregular = noise(x * .67, z * .71);
    const crest = Math.abs(x + .26) - 1.95 + Math.max(0, z) * .15;
    const edge = Math.max(crest - .89 * irregular, -z - .23 - .73 * band);
    const slope = smooth(.83 + edge * 1.12);
    const trail = smooth((Math.abs(x + .475) - .29) * 1.7);
    const stone = band * .57 + fault * .28 + grit * .15;
    const ledge = slope * (.2 + .56 * stone) + Math.max(0, edge) * 1.29;
    const ripple = ((fault - .5) * .049 + .111 * (irregular - .5) + .14 * (band - .5));
    const height = snowLine(z) - ledge + ripple * trail + grit * .011 + slope * (.58 * (band - .4) + .29 * fault);
    v.setY(i, height);
    const exposed = smooth((slope * .95 + trail * (.52 - .57 * band) + .32 * fault - .59) * 4);
    colour.setHex(0xf4faff).lerp(shale, exposed);
    colour.multiplyScalar((.91 + .13 * grit + .12 * fault) * (1 - .33 * slope));
    colour.toArray(tints, 3 * i);
  }
  shape.setAttribute('color', new Float32BufferAttribute(tints, 3));
  shape.computeVertexNormals();
  const map = granite();
  map.repeat.set(4, 3.2);
  const mesh = new Mesh(shape, new MeshStandardMaterial({
    vertexColors: true, roughness: .94, map, bumpMap: map, bumpScale: .038,
  }));
  mesh.name = 'Wind-scoured summit';
  mesh.receiveShadow = true;
  mesh.castShadow = true;
  return mesh;
}

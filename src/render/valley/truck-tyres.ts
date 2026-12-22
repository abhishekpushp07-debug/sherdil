import { BufferAttribute, BufferGeometry, Color, PlaneGeometry } from 'three';
import { grain, part, type Paint, type Parts } from './object-geometry.ts';

// Axle offset, radius and colour of the band leading to this ring.
// The shoulder turns over a steel rim with a recessed dish and exposed cap.
const profile = [
  [.354,0,0],[.354,.221,0x1f2120],[.479,.221,0x2e302f],[.505,.192,0x3a3a38],
  [.514,.116,0x302f2d],[.526,.109,0x887e67],[.503,.079,0x766d58],
  [.535,.033,0x4c483c],[.535,0,0x797461],
] as const;

export function wheel(parts: Parts, side: number, z: number, r: number) {
  const pos: number[] = [], normal: number[] = [], colour: number[] = [], uv: number[] = [];
  const tint = new Color();
  const segments = 14;
  for (let band = 1; band < profile.length; band++) {
    const [x0,d0] = profile[band-1]!;
    const [x1,d1,paint] = profile[band]!;
    const length = Math.hypot(x1-x0,d1-d0);
    const radial = (x1-x0)/length, axial = (d0-d1)/length;
    tint.setHex(paint);
    const vertex = (i: number, x: number, d: number, next = false) => {
      // Two tread edges sit on the ground, compressing the tyre under load.
      const angle = (i+.5)*2*Math.PI/segments;
      const c = Math.cos(angle), s = Math.sin(angle)*side;
      const y = Math.max(0,.215-d*c);
      pos.push(side*x*r,y*r,(z+d*s)*r);
      normal.push(axial*side,-radial*c,radial*s);
      if (band === 2) uv.push(.525+(x-.354)*1.6,next ? .725 : .525);
      else uv.push(.75+d*s,.25-d*c);
      const light = (y < .018 ? .36 : y > .35 ? .62 : 1) * (d === .079 ? .48 : 1);
      colour.push(tint.r*light,tint.g*light,tint.b*light);
    };
    for (let i = 0; i < segments; i++) {
      if (d0) {
        vertex(i,x0,d0); vertex(i,x1,d1); vertex(i+1,x0,d0,true);
      }
      if (d1) {
        vertex(i+1,x0,d0,true); vertex(i,x1,d1); vertex(i+1,x1,d1,true);
      }
    }
  }
  const geometry = new BufferGeometry();
  geometry.setAttribute('position',new BufferAttribute(new Float32Array(pos),3));
  geometry.setAttribute('normal',new BufferAttribute(new Float32Array(normal),3));
  geometry.setAttribute('uv',new BufferAttribute(new Float32Array(uv),2));
  geometry.setAttribute('color',new BufferAttribute(new Float32Array(colour),3));
  parts.push(geometry);
}

// Follow the tyre crown with a rolled steel lip and a little clearance
// for jounce. All dimensions are fractions of the obstacle radius.
export function guard(parts: Parts, side: number, z: number, r: number, paint: Paint) {
  const arch = new PlaneGeometry(1,1,3,6);
  const pos = arch.getAttribute('position');
  const lip = [[.39,.275],[.508,.273],[.535,.258],[.535,.233]] as const;
  for (let i = 0; i < pos.count; i++) {
    const [x,d] = lip[i%4]!, a = (Math.floor(i/4) - 3)*.397;
    pos.setXYZ(i,side*x*r,(.215+Math.cos(a)*d)*r,(z+side*Math.sin(a)*d)*r);
  }
  arch.computeVertexNormals();
  part(parts,arch,paint);
  const skirt = new PlaneGeometry(1,1);
  const edge = skirt.getAttribute('position');
  for (let i = 0; i < edge.count; i++) {
    const top = edge.getY(i) > 0;
    const depth = z - side*edge.getX(i)*(top ? .385 : .48);
    edge.setXYZ(i,side*.465*r,(top ? .39 : .312)*r,depth*r);
  }
  skirt.computeVertexNormals();
  part(parts,skirt,'#282922');

  // Windblown snow caught at the sidewalls. Bury the perimeter slightly
  // in the terrain so those edges do not lift off the ground.
  const bank = new PlaneGeometry(1,1,3,2);
  const points = bank.getAttribute('position');
  for (let i = 0; i < points.count; i++) {
    const col = i%4, row = Math.floor(i/4)-1;
    const spread = grain(i,z,side,4);
    const packed = row === 0 && (col === 1 || col === 2);
    const x = .275+.1*col;
    points.setXYZ(i, side*x*r, (packed ? .023+spread*.022 : -.008)*r,
      (z+side*row*(.16+.04*spread))*r);
  }
  bank.computeVertexNormals();
  part(parts,bank,'#8b979d');
}

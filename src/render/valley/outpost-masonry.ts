import { BufferGeometry, Color, Float32BufferAttribute } from 'three';
import { grain, part, type Parts } from './object-geometry.ts';

const slate = new Color(0x64686a), grit = new Color(0xa0927d);

// One bevel and an irregular face. The wall behind fills the deep joints,
// so no stone needs a hidden back. Corners run counter-clockwise from below.
const outline = [[-1,-1],[1,-1],[1,-1],[1,1],[1,1],[-1,1],[-1,1],[-1,-1]] as const;
const faces: number[] = [];
for (let i = 0; i < 8; i++) {
  const n = (i + 1) % 8;
  faces.push(i,n,n+8,i,n+8,i+8);
  if (i > 0 && i < 7) faces.push(8,i+8,n+8);
}

export function foundation(parts: Parts, seed: number) {
  for (let face = 0; face < 4; face++) {
    const width = face % 2 ? .985 : 1.09;
    const depth = face % 2 ? .575 : .49;
    for (let row = 0; row < 3; row++) {
      const count = 5 + row % 2 - face % 2;
      let left = -width/2;
      for (let i = 0; i < count; i++) {
        const key = seed + face*19 + row*7 + i;
        const right = i === count-1 ? width/2
          : width*((i+1)/count-.5) + .046*(grain(i,row,face,seed)-.5);
        const x = (left + right)/2, half = (right-left)/2-.002;
        const y = .047 + .094*row;
        const out = (face % 2 ? .015 : .031) + .01*grain(3,1,0,key);
        const points: number[] = [];
        for (const front of [false,true]) {
          for (let j = 0; j < outline.length; j++) {
            const [sx,sy] = outline[j]!;
            const clip = .007 + .015*grain(j,0,0,key);
            const inset = front ? .005 + .007*grain(j,1,1,key) : 0;
            const horizontal = (sx === sy) === (j%2 === 0);
            const dx = half - inset - (horizontal ? clip : 0);
            const dy = .046 - inset - (horizontal ? 0 : clip);
            points.push(x+sx*dx, y+sy*dy, depth+(front ? out+.007*grain(j,3,0,key) : -.002));
          }
        }
        const block = new BufferGeometry().setAttribute('position',new Float32BufferAttribute(points,3));
        const stone = block.setIndex(faces).toNonIndexed().rotateY(face*Math.PI/2);
        block.dispose();
        stone.computeVertexNormals();
        const shade = grain(i,4,0,key);
        part(parts,stone,(tint,x,y,z,up) => {
          const relief = .74 + .26*grain(x,y,z,seed) + .38*up;
          const shadow = y > .24 ? .6 : y < .045 ? .66 : 1;
          tint.copy(slate).lerp(grit,shade).multiplyScalar(relief*shadow);
        });
        left = right;
      }
    }
  }
}

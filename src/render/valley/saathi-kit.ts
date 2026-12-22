import { Color } from 'three';
import type { SaathiKind } from '../../core/types.ts';
import type { Cloth } from './soldier-gear.ts';
import type { Tailor } from './soldier-mesh.ts';
import type { Rig } from './soldier.ts';

export type PackRole = Exclude<SaathiKind, 'rifle'>;

const pack = {
  marksman: { width: .115, depth: .076, height: .439, flap: 0x607071 },
  gunner: { width: .199, depth: .129, height: .325, flap: 0x575d43 },
  medic: { width: .164, depth: .093, height: .356, flap: 0xb6a888 },
} as const;

/** Keep the different loads inside the existing cloth skin and atlas. */
export function rolePack(cut: Tailor, chest: Rig['chest'], cloth: Cloth, role: PackRole) {
  const { loft, tape, pad } = cut;
  const { width, depth, height, flap } = pack[role];
  const canvas = new Color(cloth.canvas).lerp(new Color(flap), .54).getHex();
  const back = .228 + depth;
  loft(chest, cloth.canvas, [[.02, 0, 0, .208], [.045, width * .87, depth * .72, .224],
    [.083, width, depth, .228], [height * .61, width * .98, depth * .98, .228],
    [height - .03, width * .95, depth * .88, .218], [height, 0, 0, .207]], .58, false, 10, true);
  pad(chest, canvas, [0, height * .70, back - .002], [width * 1.76, .096, .039], true);

  for (const side of [-1, 1]) {
    const x = side * width * .5;
    tape(chest, cloth.web, [[x, .042, back - .048], [x, .104, back + .005],
      [x, height * .71, back + .020], [x, height - .025, back - .032],
      [x, height + .012, .222], [side * .098, .424, .148]], [.026, 0, 0]);
    pad(chest, 0x454438, [x, height * .63, back + .019], [.032, .021, .012]);
  }
}

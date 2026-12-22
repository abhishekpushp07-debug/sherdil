import type { Tailor } from './soldier-mesh.ts';
import type { Rig } from './soldier.ts';

export function runnerGear({ pad, tube, loft }: Tailor, { chest, limbs }: Rig) {
  // A raised fold on the back of a weathered oxblood jacket. No insignia.
  loft(chest, 0x6c302b, [[.096, .19, .146], [.21, .218, .157], [.333, .22, .153], [.373, .198, .146]], .76, true, 12);
  pad(chest, 0x9c4837, [0, .298, .158], [.348, .052, .023], true);
  for (const { grip, side } of limbs) {
    pad(grip, 0x322b24, [0, 0, 0], [.087, .097, .096], true);
    if (side < 0) continue;
    tube(grip, 0x332822, [0, 0, .05], [0, 0, -.073], .019);
    pad(grip, 0x34393c, [0, 0, -.067], [.034, .091, .012]);
    pad(grip, 0x959b9a, [0, .004, -.142], [.012, .036, .144]);
    tube(grip, 0x454a4a, [0, .013, -.17], [0, .016, -.251], .007);
  }
}

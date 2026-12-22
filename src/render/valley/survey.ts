import { PerspectiveCamera } from 'three';
import type { MissionDef } from '../../core/types.ts';
import { METRE } from './camera.ts';

export const approachSeconds = 4.2;

// A short arc behind the starting position stays within the clear area of
// every campaign spawn. No simulation, steering or saved run is involved.
export function approachCamera({start}: Pick<MissionDef,'start'>) {
  const camera = new PerspectiveCamera(42,640/560,.08,420);
  const x = start.x/METRE, z = start.y/METRE;
  function at(seconds: number) {
    const t = Math.min(1,Math.max(0,seconds/approachSeconds));
    const u = t*t*t*(10+t*(6*t-15));
    const angle = .37 - .49*u, radius = 4.34 - .93*u;
    camera.position.set(x+radius*Math.sin(angle),1.85-.76*u,z+radius*Math.cos(angle));
    camera.lookAt(x+.38,1.12,z-.48);
    camera.updateMatrixWorld();
  }
  at(0);
  return { camera,at };
}

import type { Bone } from 'three';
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
    [side*.138,.452,-.01],[side*.135,.44,-.072],[side*.128,.402,-.115],
    [x,.329,-.151],[x,.298,-.156],
  ],[-.055,0,0]);
  cut.tape(chest,web,[
    [x,.176,-.137],[x,.261,-.154],[x,.283,-.158],
    [x,.297,-.172],[x,.305,-.173],[x,.31,-.164],[x,.305,-.151],
  ],[.045,0,0]);
}

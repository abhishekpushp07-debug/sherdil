import { DataTexture, LinearFilter, LinearMipmapLinearFilter, RepeatWrapping } from 'three';
import type { Tailor } from './soldier-mesh.ts';
import type { Rig, Role } from './soldier.ts';

// Soft-edged, staggered patches and a fine twill. Non-cloth vertices sample the white corner.
export function fabric() {
  const n = 256, data = new Uint8Array(n*n*8);
  let seed = 1924;
  const rand = () => ((seed = Math.imul(seed, 1664525) + 1013904223 >>> 0) / 4294967296);
  const noise = Float32Array.from({ length: n*n }, rand);
  function grain(x: number, y: number, k: number) {
    const i = Math.floor(x*k), j = Math.floor(y*k);
    const u = x*k-i, v = y*k-j;
    const a = j*k + i, b = ((j+1)%k)*k + i;
    const r = (i+1)%k-i;
    return (1-v)*((1-u)*noise[a]! + u*noise[a+r]!) + v*((1-u)*noise[b]! + u*noise[b+r]!);
  }
  for (let i = 0; i < n*n; i++) {
    const ix = i%n, iy = Math.floor(i/n), x = ix/n, y = iy/n;
    const field = 0.47*grain(x,y,6) + 0.32*grain(x,y,13) + 0.15*grain(x,y,31) + 0.06*noise[i]!;
    const level = field < 0.36 ? 0.28 : field < 0.48 ? 0.53 : field < 0.59 ? 0.79 : 1;
    const value = level * (0.86 + (rand()-0.5)*0.29 + ((ix+iy)%3 === 0 ? 0.12 : 0));
    const plain = ix < 4 && (iy < 4 || iy >= n-4);
    const j = (iy*2*n + ix)*4;
    const weave = Math.max(0,Math.min(255,178 + field*65 + ((ix-iy)%3 === 0 ? 27 : 0) + 54*(rand()-0.5)));
    data[j+4*n] = data[j+4*n+1] = data[j+4*n+2] = weave;
    data[j+4*n+3] = 255;
    data[j] = plain ? 255 : Math.min(255,value*(level === 0.53 ? 195 : 253));
    data[j+1] = plain ? 255 : Math.min(255,value*(level === 0.79 ? 219 : 251));
    data[j+2] = plain ? 255 : Math.min(255,value*223);
    data[j+3] = 255;
  }
  const map = new DataTexture(data,2*n,n);
  map.wrapT = RepeatWrapping;
  map.magFilter = LinearFilter;
  map.minFilter = LinearMipmapLinearFilter;
  map.generateMipmaps = true;
  map.needsUpdate = true;
  return map;
}

const web = 0x726b4f, edge = 0x968662, seam = 0x3e3c30, dark = 0x282923, rubber = 0x272622;
const olive = 0x545840, canvas = 0x68674e;

function helmet({ loft, pad, tube, detail }: Tailor, { head }: Rig, role: Role) {
  // High collar, wrapped lower face and anti-glare goggles.
  loft(head, seam, [[-0.06,0.114,0.102],[-0.01,0.098,0.108],[0.048,0.1,0.111],[0.056,0,0]],0.93,true);
  loft(head, canvas, [[0.014,0.09,0.094,-0.019],[0.046,0.089,0.12,-0.019],
    [0.066,0.085,0.115,-0.016],[0.08,0.088,0.12,-0.013],[0.104,0.083,0.113,-0.011],
    [0.115,0.067,0.113,-0.009],[0.127,0.036,0.112,-0.007],[0.13,0,0]],0.86,true);
  loft(head, dark, [[0.117,0.093,0.107],[0.148,0.093,0.107]],1);
  for (const side of [-1,1]) {
    pad(head, rubber,[side*0.041,0.137,-0.093],[0.093,0.063,0.051],true);
    pad(head, 0x303e3e,[side*0.041,0.138,-0.1],[0.082,0.046,0.048],true);
    if (detail) {
      tube(head,0x798681,[side*0.017,0.152,-0.123],[side*0.069,0.152,-0.119],0.002);
      pad(head,dark,[side*0.095,0.114,0.008],[0.04,0.089,0.078],true);
      pad(head,olive,[side*0.104,0.114,0.008],[0.041,0.076,0.065],true);
      tube(head,seam,[side*0.098,0.119,-0.021],[side*0.056,0.026,-0.093],0.009);
    }
  }
  if (role === 'foe') {
    loft(head,0x4e3930,[[0.144,0.103,0.126],[0.183,0.107,0.129],[0.239,0.09,0.11],
      [0.278,0.049,0.065],[0.291,0,0]]);
    loft(head,0x865740,[[0.146,0.104,0.13],[0.196,0.11,0.13]]);
    return;
  }
  loft(head, role === 'heavy' ? 0x464953 : 0x77785a, [[0.147,0.109,0.131,0.008],[0.164,0.119,0.15,-0.004],
    [0.203,0.12,0.146],[0.235,0.111,0.136],[0.26,0.095,0.118],[0.281,0.071,0.087],
    [0.296,0.037,0.045],[0.299,0,0]],0.93,true,detail ? 36 : 12);
  loft(head,dark,[[0.149,0.119,0.145,-0.002],[0.157,0.124,0.151,-0.004],[0.166,0.121,0.152,-0.004]]);
  loft(head,role === 'ally' ? 0xbcad7d : web,[[0.18,0.129,0.158],[0.207,0.128,0.156]]);
  if (!detail) return;
  pad(head,seam,[0,0.195,-0.15],[0.054,0.049,0.019]);
  pad(head,dark,[0,0.192,0.148],[0.092,0.039,0.034]);
  pad(head,olive,[0,0.192,0.16],[0.071,0.031,0.02]);
  for (const s of [-1,1]) {
    pad(head,seam,[s*0.121,0.184,0],[0.017,0.032,0.115]);
    for (const z of [-0.035,0.035]) tube(head,edge,[s*0.126,0.184,z],[s*0.132,0.184,z],0.006);
    tube(head,web,[s*0.059,0.288,0.026],[s*0.064,0.266,0.085],0.004);
    tube(head,web,[s*0.064,0.266,0.085],[s*0.065,0.206,0.129],0.004);
  }
}

function pack({ loft, pad, tube, detail }: Tailor, { chest, hips }: Rig, role: Role) {
  // Carrier, belt and paired shoulder straps.
  loft(chest, role === 'foe' ? 0x5f4031 : role === 'heavy' ? 0x36383c : olive, [[0.021,0.18,0.138],[0.085,0.182,0.144],[0.26,0.206,0.15],
    [0.367,0.197,0.141],[0.409,0.143,0.114],[0.42,0,0]],0.69);
  loft(hips, seam, [[0.042,0.195,0.142],[0.104,0.193,0.142]],0.8);
  if (!detail) {
    if (role === 'ally') {
      pad(chest,olive,[0,0.202,0.196],[0.329,0.406,0.184]);
      tube(chest,0xaa9c75,[-0.184,0.37,0.214],[0.184,0.37,0.214],0.071,8);
    } else if (role === 'heavy') {
      pad(chest,0x37393a,[0,0.212,0.198],[0.392,0.442,0.161]);
      pad(chest,0x56534d,[0,0.227,-0.138],[0.324,0.333,0.084]);
    }
    for (const s of [-1,1]) {
      pad(chest,role === 'foe' ? 0x734433 : web,[s*0.08,0.167,-0.153],[0.132,0.167,0.061]);
      tube(chest,web,[s*0.124,0.39,0.09],[s*0.126,0.417,-0.072],0.036);
    }
    return;
  }
  pad(hips,dark,[0,0.072,-0.144],[0.087,0.054,0.022]);
  for (const s of [-1,1]) {
    tube(chest,web,[s*0.143,0.414,0.099],[s*0.144,0.421,-0.061],0.036);
    tube(chest,web,[s*0.144,0.421,-0.061],[s*0.124,0.311,-0.139],0.036);
    pad(chest,web,[s*0.123,0.241,-0.144],[0.067,0.167,0.032],true);
    pad(chest,seam,[s*0.123,0.302,-0.158],[0.065,0.043,0.021]);
    pad(hips,olive,[s*0.194,0.048,0.042],[0.075,0.145,0.119],true);
    pad(hips,web,[s*0.221,0.068,0.042],[0.031,0.058,0.122],true);
  }
  for (const x of [-0.092,0,0.092]) {
    pad(chest,seam,[x,0.163,-0.166],[0.079,0.185,0.05]);
    pad(chest,canvas,[x,0.136,-0.176],[0.084,0.146,0.065],true);
    pad(chest,web,[x,0.192,-0.198],[0.083,0.052,0.03],true);
  }
  pad(chest,olive,[0,0.207,0.199],[0.345,0.474,0.189],true);
  pad(chest,seam,[0,0.224,0.277],[0.318,0.358,0.113],true);
  pad(chest,canvas,[0,0.218,0.283],[0.307,0.35,0.109],true);
  pad(chest,web,[0,0.389,0.25],[0.334,0.125,0.181],true);
  pad(chest,olive,[0,0.082,0.331],[0.297,0.162,0.122],true);
  for (const s of [-1,1]) {
    pad(chest,web,[s*0.164,0.155,0.219],[0.097,0.239,0.148],true);
    pad(chest,olive,[s*0.17,0.237,0.218],[0.094,0.075,0.15],true);
    pad(chest,seam,[s*0.089,0.242,0.341],[0.04,0.257,0.013]);
    pad(chest,web,[s*0.089,0.251,0.348],[0.029,0.264,0.01]);
  }
  if (!detail) return;
  for (const y of [0.188,0.228,0.268,0.308]) {
    pad(chest,web,[0,y,0.34],[0.255,0.024,0.011]);
    for (const x of [-0.046,0,0.046]) pad(chest,seam,[x,y,0.346],[0.003,0.025,0.002]);
  }
  for (const s of [-1,1]) {
    const x = s*0.089;
    for (const y of [0.292,0.333]) pad(chest,dark,[x,y,0.355],[0.043,0.02,0.014]);
    pad(chest,seam,[x,0.314,0.354],[0.039,0.032,0.017]);
    pad(chest,web,[x,0.309,0.366],[0.019,0.027,0.005]);
    pad(chest,seam,[x,0.086,0.39],[0.039,0.138,0.014]);
    pad(chest,web,[x,0.09,0.396],[0.03,0.139,0.01]);
    pad(chest,dark,[x,0.062,0.402],[0.047,0.029,0.012]);
    pad(chest,edge,[x,0.064,0.409],[0.026,0.012,0.006]);
    for (const y of [0.09,0.2]) pad(chest,seam,[s*0.212,y,0.221],[0.013,0.025,0.13]);
    for (const z of [0.18,0.26]) tube(chest,web,[s*0.213,0.064,z],[s*0.213,0.22,z],0.008);
    tube(chest,seam,[s*0.115,0.406,0.337],[s*0.115,0.39,0.342],0.009);
    tube(chest,web,[s*0.056,0.432,0.23],[s*0.046,0.476,0.25],0.011);
    tube(chest,edge,[s*0.103,0.169,0.35],[s*0.103,0.28,0.356],0.0015);
    tube(chest,edge,[s*0.032,0.145,0.387],[s*0.121,0.145,0.369],0.0025);
  }
  tube(chest,web,[-0.046,0.476,0.25],[0.046,0.476,0.25],0.011);
  for (const x of [-0.102,0.102]) {
    tube(chest,dark,[x,0.429,0.313],[x,0.422,0.34],0.006);
    tube(chest,web,[x,0.422,0.34],[x,0.392,0.354],0.004);
    tube(chest,seam,[x,0.048,0.394],[x*0.7,0.024,0.398],0.003);
  }
  for (const y of [0.149,0.36]) {
    tube(chest,seam,[-0.105,y,0.341],[0.105,y,0.341],0.004);
    tube(chest,edge,[-0.105,y+0.004,0.342],[0.105,y+0.004,0.342],0.0015);
  }
  pad(chest,seam,[0,0.387,0.343],[0.103,0.051,0.01],true);
  tube(chest,dark,[-0.169,0.25,0.233],[-0.19,0.482,0.247],0.009);
  tube(chest,dark,[-0.19,0.48,0.247],[-0.196,0.651,0.257],0.0038);
}

export function fieldGear(cut: Tailor, r: Rig, role: Role) {
  helmet(cut, r, role);
  pack(cut, r, role);
  const { loft, pad, tube, detail } = cut;
  for (const { side: s, upperArm, forearm, thigh, shin, foot } of r.limbs) {
    if (role === 'heavy') pad(upperArm,0x393e44,[s*0.063,-0.054,0],[0.139,0.227,0.224],true);
    else pad(upperArm,role === 'foe' ? 0x663726 : olive,[s*0.076,-0.107,0],[0.045,0.146,0.132],true);
    pad(thigh,olive,[s*0.091,-0.233,0],[0.068,0.183,0.181],true);
    pad(thigh,canvas,[s*0.114,-0.174,0],[0.039,0.065,0.177],true);
    pad(shin,seam,[0,-0.021,-0.076],[0.14,0.155,0.058],true);
    pad(shin,olive,[0,-0.017,-0.099],[0.109,0.119,0.048],true);
    loft(forearm,dark,[[-0.337,0,0],[-0.315,0.042,0.057],[-0.284,0.044,0.056],[-0.236,0.045,0.049]]);
    loft(foot,rubber,[[-0.08,0.064,0.151,-0.065],[-0.05,0.067,0.155,-0.065]],0.63);
    if (!detail) continue;
    pad(upperArm,seam,[s*0.096,-0.097,0],[0.014,0.079,0.096],true);
    for (const y of [-0.06,-0.153]) tube(upperArm,web,[s*0.099,y,-0.048],[s*0.099,y,0.048],0.003);
    for (const y of [-0.087,0.008]) loft(shin,seam,[[y-0.009,0.082,0.094],[y+0.009,0.082,0.094]]);
    for (const y of [0.021,0.043,0.065,0.087,0.11]) {
      const z = -0.084 + 0.11*y;
      tube(foot,web,[-0.035,y,z],[0.034,y+0.019,z],0.004);
      tube(foot,web,[0.035,y,z],[-0.034,y+0.019,z],0.004);
    }
    tube(thigh,seam,[s*0.101,-0.078,0.01],[s*0.087,-0.332,0.01],0.003);
    loft(forearm,seam,[[-0.251,0.05,0.057],[-0.212,0.056,0.064]]);
  }
}

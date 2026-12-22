import { BufferGeometry, Color, DoubleSide, Float32BufferAttribute, Mesh, MeshBasicMaterial, Quaternion, Vector3 } from 'three';
import type { Tailor } from './soldier-mesh.ts';
import type { Rig } from './soldier.ts';

const MUZZLE_Z = -.862;

// Cross three tapered fans along the bore. Their amber margins feather out
// against the scene with no light source, texture or screen-space flare.
export function muzzleFlash() {
  const position: number[] = [], color: number[] = [], indices: number[] = [];
  for (let i = 0; i < 3; i++) {
    const angle = i * Math.PI / 3, c = Math.cos(angle), s = Math.sin(angle);
    const start = position.length / 3;
    position.push(0, 0, -.043);
    color.push(1, .94, .58, 1);
    for (const [along, width] of [[0, -.022], [.08, -.087], [.112, -.029], [.254, 0],
      [.104, .023], [.071, .074], [0, .02]] as const) {
      position.push(c * width, s * width, -along);
      color.push(1, .24, .018, 0);
    }
    for (let j = 0; j < 7; j++) indices.push(start, start + j + 1, start + (j + 1) % 7 + 1);
  }
  const geometry = new BufferGeometry();
  geometry.setAttribute('position', new Float32BufferAttribute(position, 3));
  geometry.setAttribute('color', new Float32BufferAttribute(color, 4));
  geometry.setIndex(indices);
  const material = new MeshBasicMaterial({
    transparent: true, vertexColors: true, depthWrite: false, side: DoubleSide, forceSinglePass: true,
  });
  const flash = new Mesh(geometry, material);
  flash.name = 'INSAS flash';
  flash.position.z = MUZZLE_Z;
  flash.matrixAutoUpdate = false;
  flash.updateMatrix();
  flash.visible = false;
  return flash;
}

export function weapon({ pad, tube, lathe, detail }: Tailor, { rifle: b, limbs }: Rig, compact = false, scope = false, finish?: number) {
  // The receiver and enamelled handguard carry the wearer's finish. Leave
  // the ocular glass, controls, rubber, hard edges and gloves undyed.
  const black = 0x202124;
  const coat = (base: number, coverage: number) => finish === undefined ? base
    : new Color(base).lerp(new Color(finish), coverage).getHex();
  const steel = coat(0x393b3b, .62), stock = coat(0x474438, .81), ribs = coat(0x3d4038, .54);
  pad(b, black, [0,-0.013,0],[0.047,0.117,0.019],true);
  tube(b,stock,[0,-0.026,0],[0,-0.005,-0.184],0.028);
  tube(b,stock,[0,0.01,0],[0,0.01,-0.175],0.024);
  pad(b,steel,[0,0,-0.263],[0.055,0.076,0.262]);
  tube(b,black,[0,-0.12,-0.201],[0,0,-0.236],0.023);
  const muzzle = compact ? -.696 : scope ? -1.17 : MUZZLE_Z;
  tube(b,steel,[0,0,-0.387],[0,0,muzzle + .026],0.012);
  pad(b,stock,[0,0.006,-0.495],[0.061,0.06,0.222],true);
  pad(b,black,[0,-0.078,-0.336],[0.042,0.122,0.072]);
  tube(b,black,[0,-0.125,-0.336],[0,-0.201,-0.362],0.029);
  if (detail) {
    // A dark recess and a rolled rim replace the flat black end cap.
    // Reuse the faces from the thin vertical pressings below the receiver.
    const end = -muzzle;
    lathe(b,0,[
      [end-.062,0,black], [end-.062,.016,black], [end-.055,.020,0x343637],
      [end,.020,0x414343], [end,.011,0x171919], [end-.018,0,0x010103],
    ],0,false,8);
  } else tube(b,black,[0,0,muzzle+.062],[0,0,muzzle],0.02);
  pad(b,steel,[0,0.041,compact ? -.592 : -.666],[0.019,0.085,0.023]);
  pad(b,black,[0,0.055,-0.247],[0.034,0.033,0.107]);
  if (scope) {
    tube(b,black,[0,.088,-.129],[0,.088,-.482],.031);
    tube(b,steel,[0,.088,-.414],[0,.088,-.505],.045);
    pad(b,stock,[0,.003,-.68],[.048,.052,.19],true);
  } else if (!compact && !detail) tube(b,black,[0,0.083,-0.18],[0,0.083,-0.321],0.026);
  if (detail) {
    // Recess the blue-green glass within worn rims. The collars, sight and
    // eyepiece share one continuous surface and the existing fabric skin.
    const glass = 0x365860, rim = 0x636457;
    lathe(b,.083,[
      [.158,0,0x162b32], [.159,.024,glass], [.157,.026,black], [.157,.030,rim],
      [.161,.032,steel], [.197,.032,black], [.202,.031,rim], [.208,.025,black],
      [.269,.025,0x333735], [.299,.025,black], [.307,.034,steel], [.313,.035,0x55554d],
      [.347,.035,black], [.356,.034,rim], [.356,.028,black], [.352,.026,glass],
      [.355,0,0x162c34],
    ],0,true);
    tube(b,black,[0,0.031,-0.45],[0,0.031,-0.664],0.01);
    // Rounded flutes replace the nine square blocks. Spend the saved faces
    // where the silhouette is visible above the player's glove.
    for (let i = 0; i < 9; i++) {
      const z = -.394 - .024 * i;
      tube(b,ribs,[0,.006,z+.004],[0,.006,z-.004],.035,8);
    }
    for (const s of [-1,1]) {
      for (let i = 0; i < 3; i++) tube(b,steel,[s*0.021,-0.06,-0.351+0.015*i],[s*0.021,-0.137,-0.351+0.015*i],0.003,4);
      pad(b,black,[s*0.028,0.013,-0.299],[0.008,0.02,0.095]);
      tube(b,black,[s*0.024,0.009,-0.263],[s*0.045,0.009,-0.263],0.007);
    }
  }
  for (const { grip, side } of limbs) {
    pad(grip,0x36352e,[0,0,0],[0.091,0.09,0.085],true);
    if (!detail) continue;
    pad(grip,0x474438,[side*0.032,-0.002,0],[0.051,0.074,0.068],true);
    for (let i = 0; i < 4; i++) {
      const y = 0.031-0.019*i;
      tube(grip,0x292921,[-0.027,y,-0.039],[0.029,y,-0.038],0.011);
    }
    tube(grip,0x464534,[side*0.04,0.014,-0.02],[side*0.012,0.038,0.016],0.016);
  }
}

// Solve each elbow from a fixed upper-arm length, the grip position and an outward pole.
export function gripPose({ rifle, limbs }: Rig) {
  const down = new Vector3(0,-1,0), axis = new Vector3(), elbow = new Vector3();
  const lower = new Quaternion();
  return (run: number, recoil: number, carrying: boolean) => {
    rifle.rotation.set(-0.13 - run*0.06 + recoil*0.14 - (carrying ? 0.125 : 0), 0.195 + run*0.1, 0, 'YXZ');
    rifle.position.z = -0.107 + recoil*0.033;
    for (const { upperArm, forearm, side, grip } of limbs) {
      axis.copy(grip.position).applyQuaternion(rifle.quaternion).add(rifle.position).sub(upperArm.position);
      const length = axis.length(), upper = -forearm.position.y;
      const along = (length*length + upper*upper - 0.308*0.308)/(2*length);
      axis.normalize();
      elbow.set(side*0.52,-1,0.16);
      elbow.addScaledVector(axis,-elbow.dot(axis)).setLength(Math.sqrt(Math.max(0,upper*upper-along*along)));
      elbow.addScaledVector(axis,along);
      lower.setFromUnitVectors(down,axis.multiplyScalar(length).sub(elbow).normalize());
      upperArm.quaternion.setFromUnitVectors(down,elbow.normalize());
      forearm.quaternion.copy(upperArm.quaternion).invert().multiply(lower);
    }
  };
}

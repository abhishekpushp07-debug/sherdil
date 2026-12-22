import { antiGlare } from './visor.ts';
import { Bone, type BufferGeometry, Group, MeshStandardMaterial, Skeleton, SkinnedMesh, Sphere, Vector3 } from 'three';
import type { EnemyKind, SaathiKind } from '../../core/types.ts';
import type { SoldierLook } from '../draw.ts';
import type { PackRole } from './saathi-kit.ts';
import { type Cloth, fabric, fieldCloth, fieldGear, snowFabric } from './soldier-gear.ts';
import { tailor, type Tailor } from './soldier-mesh.ts';

import { movement } from './soldier-motion.ts';
import { runnerGear } from './soldier-runner.ts';
import { weapon } from './soldier-rifle.ts';

export type Role = 'hero' | 'ally' | 'foe' | 'heavy';

function rig(hero: boolean) {
  const root = new Group();
  const bones: Bone[] = [];
  function joint(parent: Group | Bone, name: string, x: number, y: number, z = 0) {
    const bone = new Bone();
    bone.name = name;
    bone.position.set(x, y, z);
    parent.add(bone);
    bones.push(bone);
    return bone;
  }
  const hips = joint(root, 'hips', 0, 0.965);
  const chest = joint(hips, 'chest', 0, 0.105);
  const head = joint(chest, 'head', 0, 0.45, -0.016);
  const rifle = joint(chest, 'rifle', 0.129, 0.354, -0.107);
  function limb(side: number) {
    const prefix = side < 0 ? 'left.' : 'right.';
    const thigh = joint(hips, prefix + 'thigh', side * 0.102, 0);
    const shin = joint(thigh, prefix + 'shin', 0, -0.45);
    const foot = joint(shin, prefix + 'foot', 0, -0.435);
    const upperArm = joint(chest, prefix + 'upperArm', side * 0.199, 0.389);
    const forearm = joint(upperArm, prefix + 'forearm', 0, -0.307);
    const grip = side < 0 ? joint(rifle, prefix+'grip', -0.018, -0.034, -0.446)
      : joint(rifle, prefix+'grip', 0, -0.073, -0.218);
    return { side, thigh, shin, foot, upperArm, forearm, grip };
  }
  const limbs = [limb(-1), limb(1)];
  // Keep the kit in its parent's bind space so the original straps stay fitted.
  const load = hero ? {
    pack: joint(chest, 'pack', 0, 0),
    left: joint(hips, 'left.pouch', 0, 0), right: joint(hips, 'right.pouch', 0, 0),
  } : null;
  root.updateMatrixWorld(true);
  return { root, bones, hips, chest, head, limbs, rifle, load, runningKit: false };
}
export type Rig = ReturnType<typeof rig>;

const fabricTints = {
  hero: [0x787960, 0x73745a], ally: [0x8c9771, 0x6f795c],
  foe: [0x9e765d, 0x725041], heavy: [0x666a71, 0x464850],
} as const;

function uniform({ loft, detail }: Tailor, { hips, chest, head, limbs }: Rig, role: Role, cloth?: Cloth) {
  const [cotton, canvas] = cloth?.body !== undefined ? [cloth.body, cloth.olive] : fabricTints[role];
  loft(hips, canvas, [[-0.079, 0, 0], [-0.062, 0.145, 0.102], [0.012, 0.19, 0.137, 0.017],
    [0.1, 0.175, 0.119], [0.136, 0.165, 0.103], [0.14, 0, 0]], 0.86, true);
  loft(chest, cotton, [[-0.059, 0, 0], [-0.044, 0.183, 0.132], [0.005, 0.191, 0.134],
    [0.068, 0.162, 0.114], [0.108, 0.168, 0.126], [0.232, 0.194, 0.136],
    [0.331, 0.207, 0.131], [0.395, 0.223, 0.108], [0.442, 0.112, 0.082], [0.46, 0, 0]], 0.88, true);
  loft(head, 0x514838, [[-0.046, 0.063, 0.069], [0.07, 0.064, 0.07], [0.112, 0, 0]]);
  loft(head, 0x835a43, [[0.023, 0, 0, -0.061], [0.039, 0.046, 0.062, -0.039],
    [0.07, 0.076, 0.087, -0.018], [0.134, 0.084, 0.105], [0.198, 0.082, 0.098],
    [0.25, 0.055, 0.068], [0.268, 0, 0]]);
  for (const { thigh, shin, foot, upperArm, forearm } of limbs) {
    loft(thigh, cotton, [[-0.504, 0, 0], [-0.482, 0.061, 0.072], [-0.446, 0.084, 0.088, -0.009],
      [-0.405, 0.085, 0.086], [-0.375, 0.078, 0.079], [-0.308, 0.089, 0.093],
      [-0.17, 0.104, 0.111], [-0.077, 0.102, 0.121], [0.036, 0.096, 0.117, 0.012], [0.085, 0, 0]], 0.92, true);
    loft(shin, cotton, [[-0.382, 0, 0], [-0.337, 0.063, 0.07], [-0.302, 0.081, 0.082],
      [-0.279, 0.072, 0.077], [-0.242, 0.079, 0.08], [-0.134, 0.083, 0.09, 0.008],
      [-0.083, 0.077, 0.083], [-0.058, 0.085, 0.081], [-0.021, 0.081, 0.085], [0.043, 0, 0]], 0.93, true);
    if (!detail) loft(foot, 0x443b31, [[-0.08, 0, 0, -0.065], [-0.08, 0.062, 0.149, -0.065],
      [-0.045, 0.065, 0.149, -0.066], [-0.003, 0.064, 0.142, -0.071], [0.018, 0.06, 0.113, -0.046],
      [0.064, 0.06, 0.079], [0.145, 0.064, 0.078], [0.163, 0, 0]], 0.64);
    loft(upperArm, cotton, [[-0.355, 0, 0], [-0.324, 0.063, 0.072], [-0.273, 0.069, 0.074],
      [-0.247, 0.065, 0.07], [-0.162, 0.081, 0.086], [-0.072, 0.089, 0.093],
      [0.012, 0.084, 0.084], [0.06, 0.053, 0.071], [0.073, 0, 0]], 1, true, detail ? 20 : 8);
    loft(forearm, cotton, [[-0.266, 0, 0], [-0.251, 0.049, 0.055], [-0.209, 0.058, 0.06],
      [-0.192, 0.055, 0.054], [-0.134, 0.062, 0.067], [-0.088, 0.073, 0.078],
      [-0.034, 0.069, 0.071], [0.013, 0.064, 0.064], [0.048, 0, 0]], 1, true);
  }
}

const patterns = new Map<string | number, BufferGeometry>();
const surfaces = new Map<boolean, MeshStandardMaterial>();
let weave: ReturnType<typeof fabric> | undefined;

type SpecialKit = 'scope' | 'runner' | 'commander';

function pattern(r: Rig, role: Role, band?: number, cloth?: Cloth, kit: 'field' | SpecialKit = 'field', specialty?: PackRole) {
  const style = cloth ? `${band ?? role}/${kit}/${cloth.body}/${cloth.olive}/${cloth.web}/${cloth.helmet ?? 'standard'}/${cloth.finish}/${!!cloth.patch}`
    : kit === 'field' ? band ?? role : kit;
  const key = specialty ? `${style}/${specialty}` : style;
  const existing = patterns.get(key);
  if (existing) return existing;
  const cut = tailor(r.bones, role === 'hero', role !== 'hero', role === 'foe' || role === 'heavy');
  uniform(cut, r, role, cloth);
  fieldGear(cut, r, role, band, cloth, kit === 'commander', specialty);
  if (kit === 'runner') runnerGear(cut, r);
  else weapon(cut, r, role === 'foe' && kit === 'field', kit === 'scope', cloth?.finish);
  if (role === 'heavy') {
    cut.tube(r.rifle, 0x282c2f, [0,0,-.545], [0,0,-.726], .046, 8);
    cut.pad(r.rifle, 0x383c3b, [0,-.101,-.36], [.133,.164,.131]);
    cut.tube(r.rifle, 0x191c1f, [0,0,-.805], [0,0,-.909], .033, 8);
  }
  if (role === 'foe' || role === 'heavy') {
    for (const { grip, side } of r.limbs) {
      cut.tube(grip,0x474036,[side*.039,.023,-.026],[side*.015,.057,.009],.014,4);
      for (const y of [-.023, 0, .023]) {
        cut.tube(grip,0x302c28,[side*.042,y,.029],[side*.044,y,-.036],.009,4);
      }
    }
  }
  const geometry = cut.geometry();
  patterns.set(key, geometry);
  geometry.addEventListener('dispose', () => patterns.delete(key));
  return geometry;
}

function soldier(role: Role, band?: number, look?: SoldierLook, specialty?: PackRole) {
  const r = rig(role === 'hero');
  const cloth = fieldCloth(look,role === 'hero'), snow = !!cloth?.snow;
  let material = surfaces.get(snow);
  if (!material) {
    weave ??= fabric();
    const map = snow ? snowFabric(weave) : weave;
    material = new MeshStandardMaterial({ vertexColors: true, map, bumpMap: map, bumpScale: .00052, roughness: .86 });
    antiGlare(material);
    surfaces.set(snow,material);
    material.addEventListener('dispose', () => {
      surfaces.delete(snow);
      if (!surfaces.size) weave = undefined;
    });
  }
  const mesh = new SkinnedMesh(pattern(r, role, band, cloth, 'field', specialty), material);
  mesh.name = 'uniform';
  mesh.castShadow = mesh.receiveShadow = true;
  mesh.boundingSphere = new Sphere(new Vector3(0, 0.93, 0), 1.22);
  r.root.add(mesh);
  mesh.bind(new Skeleton(r.bones));
  // A pooled foot soldier can reappear in a different role. Keep the skeleton
  // and borrow one shared, bind-space skin per silhouette. Release traverses
  // inactive skins too, so switching jobs cannot orphan GPU buffers.
  let active = mesh;
  let scoped: typeof mesh | undefined, runner: typeof mesh | undefined, commander: typeof mesh | undefined;
  function fit(kit: SpecialKit, dye?: Cloth) {
    const skin = new SkinnedMesh(pattern(rig(false), role, undefined, dye, kit), mesh.material);
    skin.castShadow = skin.receiveShadow = true;
    skin.boundingSphere = new Sphere(new Vector3(0, .93, 0), 1.55);
    skin.bind(mesh.skeleton, mesh.bindMatrix);
    r.root.add(skin);
    return skin;
  }
  function issue(kind: EnemyKind) {
    if (role !== 'foe' && role !== 'heavy') return;
    const previous = active;
    if (role === 'heavy') {
      active = kind === 'boss' ? (commander ??= fit('commander')) : mesh;
    } else {
      if (r.runningKit && kind !== 'tez') {
        r.limbs[0]!.grip.position.set(-.018, -.034, -.446);
        r.limbs[1]!.grip.position.set(0, -.073, -.218);
      }
      r.runningKit = kind === 'tez';
      if (kind === 'sniper') {
        active = scoped ??= fit('scope', { body: 0x495543, olive: 0x333d30, canvas: 0x484f3e, web: 0x615e49 });
      } else if (kind === 'tez') {
        active = runner ??= fit('runner', { body: 0x873e36, olive: 0x4b2c29, canvas: 0x77342c, web: 0x55352e });
      } else active = mesh;
    }
    if (active === previous) return;
    previous.visible = false;
    previous.name = '';
    active.visible = true;
    active.name = 'uniform';
  }
  const pose = movement(r);
  pose(0, 0, 0, false);
  return { root: r.root, pose, issue, dispose: () => mesh.skeleton.dispose() };
}

export function makeSoldier(role: Role) {
  return soldier(role);
}

export function makePlayerSoldier(look?: SoldierLook) {
  return soldier('hero',undefined,look);
}

export function makeSaathi(colour: string, look?: SoldierLook, kind?: SaathiKind) {
  return soldier('ally', Number.parseInt(colour.slice(1),16), look, kind === 'rifle' ? undefined : kind);
}

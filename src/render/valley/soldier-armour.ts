import { Bone, SkinnedMesh, Vector3, type BufferGeometry, type Group } from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import type { Player } from '../../core/types.ts';
import { tailor, type Tailor } from './soldier-mesh.ts';

function helmetCover({ tape }: Tailor, head: Bone) {
  // Pairs of retention loops running over the lower rim and under the cover.
  for (const s of [-1, 1]) {
    tape(head,0xd8c591,[[s*.064,.158,.129],[s*.068,.181,.151],[s*.067,.212,.152],
      [s*.066,.225,.132],[s*.06,.241,.119]],[-.029,0,s*.016]);
    tape(head,0xbaab7c,[[s*.121,.163,-.045],[s*.136,.183,-.055],
      [s*.135,.216,-.056],[s*.114,.231,-.051]],[.008,0,s*.026]);
  }
}

function fitHelmet(geometry: BufferGeometry, joint: number, head: Bone, count: number): void {
  const position = geometry.getAttribute('position'), color = geometry.getAttribute('color');
  const skin = geometry.getAttribute('skinIndex'), uv = geometry.getAttribute('uv');
  const { y, z } = new Vector3().setFromMatrixPosition(head.matrixWorld);
  for (let i = 0; i < count; i++) {
    if (skin.getX(i) !== joint) continue;
    const h = position.getY(i) - y, depth = position.getZ(i) - z;
    const u = uv.getX(i);
    // Leave the lenses and frames below the rim in their original fit.
    if (h < .145 || (h < .16 && !u && depth < -.06 && depth > -.14)) continue;
    // Only the crown here uses the camouflage half of the atlas. Keep the
    // woven pattern and shading under a lighter winter canvas.
    const cover = u > 0 && u < .5;
    color.setXYZ(i,color.getX(i)*(cover ? 2.48 : .34),color.getY(i)*(cover ? 2.17 : .4),
      color.getZ(i)*(cover ? 2.71 : .33));
    position.setXYZ(i,position.getX(i)*1.078,y+.145+(h-.145)*1.11,z+depth*1.06);
  }
}

/** Keep the original skin and material. Tailor an independent pattern only on unlock. */
export function soldierArmour(root: Group) {
  const mesh = root.getObjectByName('uniform');
  if (!(mesh instanceof SkinnedMesh)) throw new Error('Missing player uniform');
  const base = mesh.geometry;
  let helmetOn = false;
  return ({ helmet }: Readonly<Player['passives']>) => {
    const cover = helmet > 0;
    if (cover === helmetOn) return;
    const prior = mesh.geometry;
    if (cover) {
      // A pickup can happen mid-stride. Sew in bind space, never the live pose.
      const bones = mesh.skeleton.bones.map((joint, i) => {
        const bone = new Bone();
        bone.name = joint.name;
        bone.matrixWorld.copy(mesh.skeleton.boneInverses[i]!).invert();
        return bone;
      });
      const cut = tailor(bones,true);
      const head = bones.find(bone => bone.name === 'head')!;
      helmetCover(cut,head);
      const extra = cut.geometry();
      const next = mergeGeometries([base,extra]);
      extra.dispose();
      fitHelmet(next,bones.indexOf(head),head,base.getAttribute('position').count);
      // release(root) only visits the active pattern. Retire its source with it.
      next.addEventListener('dispose', () => { if (mesh.geometry === next) base.dispose(); });
      mesh.geometry = next;
    } else mesh.geometry = base;
    helmetOn = cover;
    if (prior !== base) prior.dispose();
  };
}

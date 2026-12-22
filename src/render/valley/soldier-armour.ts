import { Bone, SkinnedMesh, Vector3, type BufferGeometry, type Group } from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import type { Player } from '../../core/types.ts';
import { tailor, type Tailor } from './soldier-mesh.ts';

function helmetCover({ tape }: Tailor, head: Bone) {
  // Pairs of retention loops running over the lower rim and under the cover.
  for (const s of [-1, 1]) {
    tape(head,0xd8c591,[[s*.064,.158,.129],[s*.068,.181,.151],[s*.067,.212,.152],
      [s*.066,.225,.132],[s*.06,.241,.119]],[-.029,0,s*.016]);
    tape(head,0xbaab7c,[[s*.135,.175,-.053],[s*.133,.221,-.056]],[.008,0,s*.026]);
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

function shoulderPlates({ loft, tape }: Tailor, bones: Bone[]) {
  // The padded cap sits over the sleeve, tapering in toward the collar.
  for (const side of [-1, 1]) {
    const arm = bones.find(bone => bone.name === (side < 0 ? 'left.upperArm' : 'right.upperArm'))!;
    loft(arm,0x63664f,[[-.066,.052,.087,0,side*.048],[-.045,.069,.106,0,side*.045],
      [.029,.087,.108,0,side*.03],[.074,.061,.082,0,side*.017],
      [.092,0,0]],.95,false,8,true);
    tape(arm,0xb4a273,[[side*.114,-.045,.012],[side*.119,.03,.012],[side*.074,.082,.012]],
      [0,0,side*.031]);
  }
}

function fitCarrier(geometry: BufferGeometry, bones: Bone[], count: number): void {
  const position = geometry.getAttribute('position'), color = geometry.getAttribute('color');
  const skin = geometry.getAttribute('skinIndex'), uv = geometry.getAttribute('uv');
  const chest = bones.findIndex(bone => bone.name === 'chest');
  const pack = bones.findIndex(bone => bone.name === 'pack');
  const { y } = new Vector3().setFromMatrixPosition(bones[chest]!.matrixWorld);
  for (let i = 0; i < count; i++) {
    const joint = skin.getX(i), u = uv.getX(i);
    if (u < .5 || (joint !== chest && joint !== pack)) continue;
    const x = position.getX(i), h = position.getY(i) - y;
    // Side inserts fill out the carrier, with the same compression webbing
    // around the outside and the original front pouches against the chest.
    if (joint === chest) position.setX(i,x+Math.sign(x)*Math.max(0,Math.abs(x)-.11)*.24);
    // Keep the top flap and lower pouch, expose the dark load panel between.
    if (joint === pack && (h < .16 || h > .319)) continue;
    const trim = u > .875 && Math.abs(x) > .065;
    color.setXYZ(i,color.getX(i)*(trim ? 1.87 : .29),color.getY(i)*(trim ? 1.74 : .45),
      color.getZ(i)*(trim ? 1.9 : .59));
  }
}

/** Keep the original skin and material. Tailor an independent pattern only on unlock. */
export function soldierArmour(root: Group) {
  const mesh = root.getObjectByName('uniform');
  if (!(mesh instanceof SkinnedMesh)) throw new Error('Missing player uniform');
  const base = mesh.geometry;
  let helmetOn = false, jacketOn = false;
  return ({ helmet, jacket }: Readonly<Player['passives']>) => {
    const cover = helmet > 0, carrier = jacket > 0;
    if (cover === helmetOn && carrier === jacketOn) return;
    const prior = mesh.geometry;
    if (cover || carrier) {
      // A pickup can happen mid-stride. Sew in bind space, never the live pose.
      const bones = mesh.skeleton.bones.map((joint, i) => {
        const bone = new Bone();
        bone.name = joint.name;
        bone.matrixWorld.copy(mesh.skeleton.boneInverses[i]!).invert();
        return bone;
      });
      const cut = tailor(bones,true);
      const head = bones.find(bone => bone.name === 'head')!;
      if (cover) helmetCover(cut,head);
      if (carrier) shoulderPlates(cut,bones);
      const extra = cut.geometry();
      const next = mergeGeometries([base,extra]);
      extra.dispose();
      const count = base.getAttribute('position').count;
      if (cover) fitHelmet(next,bones.indexOf(head),head,count);
      if (carrier) fitCarrier(next,bones,count);
      // release(root) only visits the active pattern. Retire its source with it.
      next.addEventListener('dispose', () => { if (mesh.geometry === next) base.dispose(); });
      mesh.geometry = next;
    } else mesh.geometry = base;
    helmetOn = cover;
    jacketOn = carrier;
    if (prior !== base) prior.dispose();
  };
}

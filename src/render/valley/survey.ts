import { soaringBird } from './soaring.ts';
import { bootContact } from './boot-contact.ts';
import { briefingSnow } from './spindrift.ts';
import { coldBreath } from './breath.ts';
import { smooth } from './land-noise.ts';
import type { SoldierLook } from '../draw.ts';
import { makePlayerSoldier } from './soldier.ts';
import { atmosphere } from './atmosphere.ts';
import { missionCover } from './cover.ts';
import { missionBridge } from './bridge.ts';
import { makeLandscape } from './landscape.ts';
import { PerspectiveCamera, Raycaster, Texture, InstancedMesh, Vector3, type Group, type Scene } from 'three';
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

// Build only the static location. This view has no World, opponents, rewards,
// hidden objectives or live input. The map remains the complete route guide.
export function surveyLocation(image: HTMLImageElement, mission: MissionDef, reduced: boolean) {
  const {size,obstacles,modifiers} = mission;
  const lens = approachCamera(mission);
  const {camera} = lens;
  const sky = atmosphere(image,!modifiers.night,camera.aspect);
  const plate = sky.scene.background;
  const ground = makeLandscape(size.w/METRE,size.h/METRE,obstacles,modifiers,{reducedMotion:reduced});
  // The reduced inset has too few samples for alpha-to-coverage. Keep the
  // needle cutouts, without white sample holes along the distant treeline.
  const cedars = ground.getObjectByName('Valley pines');
  if (cedars instanceof InstancedMesh) cedars.material.alphaToCoverage = false;
  const bridge = missionBridge(mission,ground);
  const cover = missionCover(mission);
  const snow = briefingSnow(sky.scene,mission,reduced);
  const bird = soaringBird(mission);
  if (bird) sky.scene.add(bird.mesh);
  sky.scene.add(ground,cover.root);
  if (bridge) sky.scene.add(bridge);
  const sight = Math.min(modifiers.blizzard?.vision ?? Infinity,modifiers.night?.vision ?? Infinity);
  sky.light(mission.start,sight,!!modifiers.night,0,!!modifiers.blizzard);
  if (plate instanceof Texture) {
    // Preserve the pitch of the distant ridges in the wider briefing window.
    plate.repeat.set(.62,.62*1.5/camera.aspect);
    plate.offset.set(.2,1-plate.repeat.y);
  }
  function at(seconds: number) {
    const t = reduced ? approachSeconds : Math.min(approachSeconds,Math.max(0,seconds));
    lens.at(t);
    if (plate instanceof Texture) {
      // Use the sightline to pan the far skyline through the turn. Only the
      // close ridges and cover have the additional translation parallax.
      const axis = camera.matrixWorld.elements;
      plate.offset.set(.20-.74*axis[8],.172-.91*axis[9]);
    }
    cover.update(mission.start,camera.position);
    ground.breeze(t,!!modifiers.blizzard);
    ground.updateMist?.(t);
    snow?.(t);
    bird?.update(t);
    bridge?.updateWater(t*30);
    return t;
  }
  return { ...sky, camera, at, bridge, cover };
}

// The heels stay planted throughout this shot. Sample the actual face under
// the stance once and reuse the slope for both soft contact patches.
function settleBoots(scene: Scene, root: Group) {
  const surfaces = [scene.getObjectByName('Valley floor')!];
  const deck = scene.getObjectByName('Weathered timber deck');
  if (deck) surfaces.push(deck);
  for (const surface of surfaces) surface.updateWorldMatrix(true,false);
  const ray = new Raycaster(root.position.clone().setY(.6),new Vector3(0,-1,0),0,1.2);
  const hit = ray.intersectObjects(surfaces,false)[0];
  if (!hit?.face) return;
  const n = hit.face.normal.clone().transformDirection(hit.object.matrixWorld);
  if (n.y<.8) return;
  const p = hit.point;
  root.position.y = p.y-.005;
  const contact = bootContact((x,z) => p.y-((x-p.x)*n.x+(z-p.z)*n.z)/n.y);
  root.updateMatrixWorld();
  contact.place(0,root.getObjectByName('left.foot')!.matrixWorld);
  contact.place(1,root.getObjectByName('right.foot')!.matrixWorld);
  contact.finish();
  scene.add(contact.mesh);
}

export function surveyShot(image: HTMLImageElement, mission: MissionDef, reduced: boolean, look?: SoldierLook) {
  const stage = surveyLocation(image,mission,reduced);
  const figure = makePlayerSoldier(look);
  const {start} = mission;
  figure.root.position.set(start.x/METRE,0,start.y/METRE);
  figure.root.rotation.y = -1.12;
  stage.scene.add(figure.root);
  settleBoots(stage.scene,figure.root);
  const head = figure.root.getObjectByName('head')!;
  const breath = reduced || mission.modifiers.blizzard ? null : coldBreath(head);
  if (breath) stage.scene.add(breath.mesh);
  function advance(seconds: number) {
    const t = stage.at(seconds);
    figure.pose(t,0,0,false);
    // Sight the high pass, then check the path as the camera comes to rest.
    // Body motion is evaluated first so repeated frames never add angles.
    const ridge = smooth((t-.29)/.86)*smooth((2.9-t)/1.04);
    const trail = smooth((t-2.23)/.94);
    head.rotation.y += -.21 + .62*ridge - .13*trail;
    head.rotation.x += .13*ridge - .082*trail;
    head.rotation.z += .045*ridge;
    breath?.update(t);
    return t < approachSeconds;
  }
  return { scene:stage.scene, camera:stage.camera, dispose:stage.dispose, figure, advance, mission, reduced };
}

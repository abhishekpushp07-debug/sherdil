import {
  DirectionalLight, HemisphereLight, PerspectiveCamera, Scene, SRGBColorSpace, Texture,
} from 'three';
import { flagPose, soldierPoint } from '../../app/endings.ts';
import type { SoldierLook } from '../draw.ts';
import { smooth } from './land-noise.ts';
import { ceremonialArms } from './summit-arms.ts';
import { summitBoots } from './summit-boots.ts';
import { summitMast } from './summit-mast.ts';
import { makePlayerSoldier, makeSaathi } from './soldier.ts';
import { snowLine, summitLand } from './summit-land.ts';

const distance = 9;
const scale = 84;
const height = 2;
const focal = distance * scale;

// Photograph the ascent from behind the patrol. An off-axis lens keeps
// the verticals parallel, with space for the closing line below the ridge.
export function summit(image: HTMLImageElement, look?: SoldierLook) {
  const camera = new PerspectiveCamera(Math.atan(640 / focal) * 360 / Math.PI, 9 / 16, .1, 35);
  camera.position.set(0, height, distance);
  camera.setViewOffset(720, 1280, 0, 640 + height * scale - 560, 720, 1280);
  const scene = new Scene();
  const sky = new Texture(image);
  sky.colorSpace = SRGBColorSpace;
  sky.repeat.set(1, 1280 / 1080);
  sky.offset.set(0, -235 / 1080);
  sky.needsUpdate = true;
  scene.background = sky;
  const sun = new DirectionalLight(0xffc588, 4.4);
  sun.position.set(-9, 5, -8);
  sun.target.position.set(0, 0, 2);
  sun.castShadow = true;
  sun.shadow.mapSize.set(1024, 1024);
  Object.assign(sun.shadow.camera, { left: -5, right: 5, bottom: -4, top: 4, near: .4, far: 30 });
  sun.shadow.camera.updateProjectionMatrix();
  sun.shadow.normalBias = .017;
  sun.shadow.bias = -.00024;
  const fill = new DirectionalLight(0xdcebff, .63);
  fill.position.set(5, 3, 7);
  scene.add(new HemisphereLight(0xe0ebff, 0xb7c6dd, 1.55), sun, sun.target, fill, summitLand());
  const hero = makePlayerSoldier(look);
  const gaze = hero.root.getObjectByName('head')!;
  const climb = ceremonialArms(hero.root, true);
  const escort = [[-1.74, 1.69, -.62, '#8aa39c'], [1.88, 1.43, .66, '#b59a70'],
    [.98, 3.46, .36, '#778471']] as const;
  const squad = escort.map(([x, z, angle, band]) => {
    const soldier = makeSaathi(band, look);
    soldier.root.position.set(x, snowLine(z) - .026, z);
    soldier.root.rotation.y = angle;
    scene.add(soldier.root);
    return { ...soldier, plant: summitBoots(soldier.root), lower: ceremonialArms(soldier.root, false) };
  });
  const mast = summitMast(scale, distance, height);
  scene.add(hero.root, mast.root);
  function approach(t: number, walk = flagPose(t).walk): void {
    const station = soldierPoint(t);
    const depth = (station.y - 560) / scale + height;
    const z = distance * (depth - height) / (depth + distance * .235);
    const x = (station.x - 360) * (distance - z) / focal;
    const blend = smooth((1 - walk) * 8);
    hero.root.position.set(x, snowLine(z) - .016, z);
    hero.root.rotation.y = -.56 * smooth((t - 2.57) / .68);
    hero.pose(t, .43 * blend, 0, false, {
      x: 0, z: -1, phase: (4.2 - z) / 1.23, stance: .58, cycleLength: 1.23, blend,
    });
  }
  const plant = summitBoots(hero.root, approach);
  function advance(seconds: number): void {
    const t = Math.min(8, Math.max(0, seconds));
    const { walk, pole, cloth } = flagPose(t);
    approach(t, walk);
    plant(t);
    climb(t);
    mast.advance(t);
    gaze.rotation.x += .22 * smooth(pole);
    gaze.rotation.y -= .3 * smooth(cloth);
    for (let i = 0; i < squad.length; i++) {
      const ally = squad[i]!;
      ally.pose(t + .83 * i, 0, 0, true);
      ally.plant();
      ally.lower(t);
      ally.root.getObjectByName('head')!.rotation.x += .2 * smooth(pole - .06 * i);
    }
  }
  return { scene, camera, advance, dispose: () => sky.dispose() };
}

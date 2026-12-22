import { radioHand } from './radio.ts';
import { smooth } from './land-noise.ts';
import { DirectionalLight, Quaternion, Vector3 } from 'three';
import { coldBreath } from './breath.ts';
import { atmosphere } from './atmosphere.ts';
import { valleyCamera } from './camera.ts';
import { makeLandscape } from './landscape.ts';
import type { SoldierLook } from '../draw.ts';
import { makePlayerSoldier } from './soldier.ts';

// The camera looks past a foreground sentry down the valley, towards the high peaks.
export function establish(image: HTMLImageElement, look?: SoldierLook) {
  const sky = atmosphere(image, true);
  const camera = valleyCamera();
  camera.position.set(14, 1.04, 8);
  camera.rotation.x = 0.055;
  camera.fov = 52;
  camera.updateProjectionMatrix();
  const figure = makePlayerSoldier(look);
  figure.root.position.set(13.73, 0, 5.45);
  // Leave the right side of the frame open to the pass. The visor faces
  // the camera before the first call and turns across it while listening.
  figure.root.rotation.y = -2.53;
  const rim = new DirectionalLight(0xffd09b, 2.1);
  rim.position.set(-8, 2, -3);
  sky.scene.add(rim);
  const valley = makeLandscape(28, 36);
  sky.scene.add(valley, figure.root);
  sky.light({ x: 280, y: 109 }, 10000, false);
  const head = figure.root.getObjectByName('head')!;
  const radio = radioHand(figure.root);
  const rifle = figure.root.getObjectByName('rifle')!;
  const shoulders = ['left.upperArm','right.upperArm'].map(name => figure.root.getObjectByName(name)!);
  const pivot = shoulders[0]!.position.y, axis = new Vector3(1,0,0), sag = new Quaternion();
  const vapor = coldBreath(head);
  sky.scene.add(vapor.mesh);
  // Ease out from the sentry to establish the pass. The helmet stays
  // below the title and the camera parks before the menu goes idle.
  function advance(seconds: number): boolean {
    const duration = 3.25;
    const t = Math.min(duration, Math.max(0, seconds));
    const progress = t / duration;
    const remaining = 1 - progress * progress * (3 - 2 * progress);
    camera.position.set(14 - .09 * remaining, 1.04 + .18 * remaining, 8 - .48 * remaining);
    const gaze = Math.min(1, Math.max(0, (t - .42) / 1.74));
    valley.breeze(t, false);
    radio.reset();
    figure.pose(t, 0, 0, false);
    head.rotation.y -= .31 * (1 - gaze * gaze * (3 - 2 * gaze));
    head.rotation.x += .055 * Math.sin(gaze * Math.PI);
    const listen = smooth((t - .11) / .82) * smooth((2.71 - t) / .83);
    head.rotation.z -= .074 * listen;
    // Ease the weight into the support arm just before releasing the grip.
    // Rotate the whole shoulder line first so both grips stay attached.
    const load = smooth(t/.65) * smooth((3.19-t)/.72);
    if (load) {
      sag.setFromAxisAngle(axis,-.34*load);
      rifle.position.y -= pivot;
      rifle.position.applyQuaternion(sag);
      rifle.position.y += pivot;
      rifle.quaternion.premultiply(sag);
      for (const shoulder of shoulders) shoulder.quaternion.premultiply(sag);
    }
    radio.reach(listen);
    vapor.update(t);
    return t < duration;
  }
  return { ...sky, camera, figure, advance };
}

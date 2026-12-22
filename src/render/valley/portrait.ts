import { radioHand } from './radio.ts';
import { smooth } from './land-noise.ts';
import { DirectionalLight } from 'three';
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
  figure.root.rotation.y = -0.86;
  const rim = new DirectionalLight(0xffd09b, 2.1);
  rim.position.set(-8, 2, -3);
  sky.scene.add(rim);
  const valley = makeLandscape(28, 36);
  sky.scene.add(valley, figure.root);
  sky.light({ x: 280, y: 109 }, 10000, false);
  const head = figure.root.getObjectByName('head')!;
  const radio = radioHand(figure.root);
  const vapor = coldBreath(head);
  sky.scene.add(vapor.mesh);
  // A single short physical camera move. The sentry shifts his gaze toward the
  // pass as he exhales, then the whole title can return to on-demand rendering.
  function advance(seconds: number): boolean {
    const duration = 3.25;
    const t = Math.min(duration, Math.max(0, seconds));
    const progress = t / duration;
    const remaining = 1 - progress * progress * (3 - 2 * progress);
    camera.position.set(14 - .22 * remaining, 1.04 - .13 * remaining, 8 + .55 * remaining);
    const gaze = Math.min(1, Math.max(0, (t - .42) / 1.74));
    valley.breeze(t, false);
    radio.reset();
    figure.pose(t, 0, 0, false);
    head.rotation.y -= .31 * (1 - gaze * gaze * (3 - 2 * gaze));
    head.rotation.x += .055 * Math.sin(gaze * Math.PI);
    const listen = smooth((t - .11) / .82) * smooth((2.71 - t) / .83);
    head.rotation.z -= .074 * listen;
    radio.reach(listen);
    vapor.update(t);
    return t < duration;
  }
  return { ...sky, camera, figure, advance };
}

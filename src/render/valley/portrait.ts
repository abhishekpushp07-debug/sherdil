import { DirectionalLight } from 'three';
import { atmosphere } from './atmosphere.ts';
import { valleyCamera } from './camera.ts';
import { makeLandscape } from './landscape.ts';
import { makeSoldier } from './soldier.ts';

// The camera looks past a foreground sentry down the valley, towards the high peaks.
export function establish(image: HTMLImageElement) {
  const sky = atmosphere(image, true);
  const camera = valleyCamera();
  camera.position.set(14, 1.04, 8);
  camera.rotation.x = 0.055;
  camera.fov = 52;
  camera.updateProjectionMatrix();
  const figure = makeSoldier('hero');
  figure.root.position.set(13.73, 0, 5.45);
  figure.root.rotation.y = -0.86;
  const rim = new DirectionalLight(0xffd09b, 2.1);
  rim.position.set(-8, 2, -3);
  sky.scene.add(rim);
  sky.scene.add(makeLandscape(28, 36), figure.root);
  sky.light({ x: 280, y: 109 }, 10000, false);
  return { ...sky, camera, figure };
}

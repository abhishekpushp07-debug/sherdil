import { Texture } from 'three';
import type { Look } from '../look.ts';
import { chowki } from './chowki.ts';

type Focus = 'uniforms' | 'guns' | 'helmets';

// Each camera looks at the actual equipped rig. Give the forward hand and
// muzzle room on the right without cutting the helmet off in the uniform view.
const frames = {
  uniforms: { x: -.02, y: 1.34, z: -2.52, fov: 25, yaw: -.83, swing: .22 },
  guns:     { x: -.25, y: 1.22, z: -2.65, fov: 25.5, yaw: 1.07, swing: .09 },
  helmets:  { x: -.054, y: 1.575, z: -1.55, fov: 22, yaw: -.13, swing: .4 },
} as const;

export function fitting(image: HTMLImageElement, look: Look, focus: Focus) {
  const view = chowki(image,look);
  const { camera, scene } = view;
  const frame = frames[focus];
  camera.clearViewOffset();
  camera.aspect = 1;
  camera.position.set(frame.x,frame.y,frame.z);
  camera.fov = frame.fov;
  camera.updateProjectionMatrix();
  if (scene.background instanceof Texture) {
    scene.background.repeat.set(.8,.96);
    scene.background.offset.set(.1,.04);
  }
  function matches(other: Look, category: Focus): boolean {
    return focus === category && look.helmet === other.helmet && look.gun === other.gun
      && look.patch === other.patch && look.body === other.body && look.dark === other.dark;
  }
  function inspect(seconds: number) {
    const turn = frame.swing * Math.sin(seconds * .84);
    view.advance(seconds,frame.yaw - .8 + turn,false);
  }
  return { scene, camera, matches, inspect, dispose: view.dispose };
}

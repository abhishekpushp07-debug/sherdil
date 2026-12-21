import { Color, DirectionalLight, FogExp2, HemisphereLight, MirroredRepeatWrapping, Scene, SRGBColorSpace, Texture } from 'three';
import type { Vec } from '../../core/types.ts';
import { METRE } from './camera.ts';

// A fixed distant skyline. Every foreground surface is depth-tested geometry.
export function atmosphere(image: HTMLImageElement, portrait: boolean) {
  const scene = new Scene();
  const plate = new Texture(image);
  plate.colorSpace = SRGBColorSpace;
  plate.wrapT = MirroredRepeatWrapping;
  plate.needsUpdate = true;
  const span = portrait ? 840 : 510;
  const width = 720 / (span * 1.5);
  plate.repeat.set(width, 1280 / span);
  plate.offset.set(Math.min(1 - width, 0.59 - width / 2), 1 - (1280 - (portrait ? 0 : 134)) / span);
  scene.background = plate;
  const fog = new FogExp2(0xbad3df, 0.009);
  scene.fog = fog;
  const sky = new HemisphereLight(0xddecff, 0x978675, 1.65);
  const sun = new DirectionalLight(0xffe0ba, 2.65);
  const fill = new DirectionalLight(0xd1e9ff, 0.55);
  fill.position.set(5, 3, 7);
  sun.position.set(-12, 16, -10);
  sun.castShadow = true;
  sun.shadow.mapSize.set(1024, 1024);
  const extent = portrait ? 4 : 16;
  Object.assign(sun.shadow.camera, { left: -extent, right: extent, top: extent, bottom: -extent, near: 0.2, far: 60 });
  sun.shadow.camera.updateProjectionMatrix();
  sun.shadow.bias = -0.00024;
  sun.shadow.normalBias = 0.025;
  scene.add(sky, sun, sun.target, fill);
  const night = new Color(0x14243d);
  const storm = new Color(0xc5d4de);
  function light(pos: Vec, sight: number, dark: boolean): void {
    sun.target.position.set(pos.x / METRE, 0, pos.y / METRE);
    sun.position.copy(sun.target.position);
    sun.position.x -= 12;
    sun.position.y += 16;
    sun.position.z -= 10;
    const limited = sight < 9000;
    scene.background = limited ? (dark ? night : storm) : plate;
    fog.color.set(limited ? (dark ? night : storm) : 0xbad3df);
    // The camera sits behind the soldier. Keep the foreground readable even in a storm.
    fog.density = limited ? 0.83 / (14 + sight / METRE) : 0.009;
    sky.intensity = dark ? 0.52 : 1.65;
    sun.intensity = dark ? 0.28 : limited ? 1.2 : 2.65;
    sun.color.set(dark ? 0xa0caff : 0xffe0ba);
    fill.intensity = dark ? 0.24 : 0.55;
  }
  return { scene, light, dispose: () => { plate.dispose(); sun.shadow.dispose(); } };
}

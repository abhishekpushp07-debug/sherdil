import { Color, DirectionalLight, FogExp2, HemisphereLight, Scene, SRGBColorSpace, Texture } from 'three';
import type { Vec } from '../../core/types.ts';
import { moonlitPass } from './moon.ts';
import { METRE } from './camera.ts';

// Extend the daylight above the first row of painted clouds. Keep the skyline
// on the same texels below it, where foreground peaks meet the distant plate.
function daySky(image: HTMLImageElement, plate: Texture) {
  const w = image.naturalWidth, h = image.naturalHeight;
  if (!w || !h || !image.ownerDocument) return null;
  const pad = Math.ceil(h * (plate.offset.y + plate.repeat.y - 1));
  // Reclaim the off-screen left edge and forest hidden beneath the valley.
  // Keep the same texel budget and align shifts to the visible mip levels.
  const left = Math.floor(w * plate.offset.x / 16) * 16;
  const canvas = image.ownerDocument.createElement('canvas');
  canvas.width = w - left;
  canvas.height = Math.floor(w * h / canvas.width / 16) * 16;
  const ctx = canvas.getContext('2d');
  if (!ctx) return null;
  // Soft cirrus at altitude. Carry the wisps upwind into the sky below.
  ctx.drawImage(image, 0, 0, w * .31, h * .08, 0, 0, canvas.width, pad);
  ctx.save();
  ctx.transform(1, 0, -3.4, -1.95, -left, pad);
  ctx.drawImage(image, 0, 0, w, h * .052, 0, 0, w, h * .052);
  ctx.transform(-1, 0, 0, 1, 2 * w, 0);
  ctx.drawImage(image, 0, 0, w, h * .052, 0, 0, w, h * .052);
  ctx.restore();
  const sky = ctx.createLinearGradient(0, 0, 0, pad);
  sky.addColorStop(0, 'rgba(38,87,141,.60)');
  sky.addColorStop(.63, '#7394c0');
  sky.addColorStop(.76, 'rgba(115,148,192,.85)');
  sky.addColorStop(1, 'rgba(115,148,192,0)');
  ctx.fillStyle = sky;
  ctx.fillRect(0, 0, w, pad);
  ctx.drawImage(image, -left, pad);
  plate.offset.x = (plate.offset.x * w - left) / canvas.width;
  plate.offset.y = 1 - ((1 - plate.offset.y) * h + pad) / canvas.height;
  plate.repeat.x *= w / canvas.width;
  plate.repeat.y *= h / canvas.height;
  plate.image = canvas;
  plate.needsUpdate = true;
  return canvas;
}

// A fixed distant skyline. Every foreground surface is depth-tested geometry.
export function atmosphere(image: HTMLImageElement, portrait: boolean) {
  const scene = new Scene();
  const plate = new Texture(image);
  let day: HTMLCanvasElement | null | undefined;
  plate.colorSpace = SRGBColorSpace;
  plate.needsUpdate = true;
  const span = portrait ? 840 : 545;
  const width = 720 / (span * 1.5);
  plate.repeat.set(width, 1280 / span);
  plate.offset.set(Math.min(1 - width, 0.59 - width / 2), 1 - (1280 - (portrait ? 0 : 149)) / span);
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
  const moon = new Color(0x14243d);
  const night = moon.clone();
  const embers = new Color(0x625658);
  const flareLight = new Color(0xffd59c);
  const storm = new Color(0xc5d4de);
  let pass: ReturnType<typeof moonlitPass> | undefined;
  function light(pos: Vec, sight: number, afterDusk: boolean, illumination = 0, blizzard = false, nightSight = sight): void {
    sun.target.position.set(pos.x / METRE, 0, pos.y / METRE);
    sun.position.copy(sun.target.position);
    sun.position.x -= 12;
    sun.position.y += 16;
    sun.position.z -= 10;
    const limited = sight < 9000;
    const flare = afterDusk ? Math.max(0, Math.min(1, illumination)) : 0;
    night.copy(moon).lerp(embers, flare);
    if (!portrait && !afterDusk && !limited && day === undefined) day = daySky(image, plate);
    scene.background = afterDusk ? night : limited ? storm : plate;
    const clearNight = afterDusk && !blizzard && !portrait;
    if (clearNight && !pass) {
      pass = moonlitPass(plate, night);
      scene.add(pass.mesh);
    }
    if (pass) {
      pass.mesh.visible = clearNight;
      pass.flare.value = flare;
    }
    fog.color.set(afterDusk ? night : limited ? storm : 0xbad3df);
    // At 220 m the high pass still needs rock detail. Haze softens the
    // far plane at 420 m. Restricted visibility keeps its own falloff.
    const daylight = portrait ? .009 : .0041;
    const fieldFog = limited ? .83 / (14 + sight / METRE) : afterDusk ? .013 : daylight;
    const nightFog = .83 / (14 + nightSight / METRE);
    fog.density = afterDusk ? nightFog + (fieldFog - nightFog) * flare : fieldFog;
    sky.intensity = afterDusk ? .54 + .38 * flare : 1.65;
    sun.intensity = afterDusk ? .36 + 2.15 * flare : limited ? 1.2 : 2.65;
    sun.color.set(afterDusk ? 0xa0caff : 0xffe0ba).lerp(flareLight, flare);
    fill.intensity = afterDusk ? .32 + .12 * flare : .55;
  }
  function dispose() {
    plate.dispose();
    sun.shadow.dispose();
    if (day) day.width = 0;
  }
  return { scene, light, dispose };
}

import { Color, DirectionalLight, FogExp2, HemisphereLight, Scene, SRGBColorSpace, Texture, type PerspectiveCamera } from 'three';
import type { Vec } from '../../core/types.ts';
import { moonlitPass } from './moon.ts';
import { ARRIVAL_YAW, METRE } from './camera.ts';

// Extend the daylight above the first row of painted clouds. Keep the peaks
// in the same resting frame where the valley meets the distant pass.
function daySky(image: HTMLImageElement, plate: Texture, pan: boolean) {
  const w = image.naturalWidth, h = image.naturalHeight;
  if (!w || !h || !image.ownerDocument) return null;
  const extension = Math.ceil(h * (plate.offset.y + plate.repeat.y - 1));
  const rise = pan ? Math.floor(h * .096) : 0;
  const pad = extension + rise;
  // Reclaim the off-screen left edge and forest hidden beneath the valley.
  // Keep the same texel budget and align shifts to the visible mip levels.
  const left = pan ? 0 : Math.floor(w * plate.offset.x / 16) * 16;
  const canvas = image.ownerDocument.createElement('canvas');
  // The moving camera needs the left edge and extra sky. Trade horizontal
  // oversampling for headroom, keeping the same total pixel budget.
  canvas.width = pan ? Math.floor(w * h / (h + extension + 16) / 16) * 16 : w - left;
  canvas.height = Math.floor(w * h / canvas.width / 16) * 16;
  const ctx = canvas.getContext('2d');
  if (!ctx) return null;
  if (pan) ctx.scale(canvas.width / w, 1);
  const width = pan ? w : canvas.width;
  // Soft cirrus at altitude. Carry the wisps upwind into the sky below.
  ctx.drawImage(image, 0, 0, w * .31, h * .08, 0, 0, width, pad);
  ctx.save();
  ctx.transform(1, 0, -3.4, -1.95, -left, pad);
  ctx.drawImage(image, 0, 0, w, h * .052, 0, 0, w, h * .052);
  ctx.transform(-1, 0, 0, 1, 2 * w, 0);
  ctx.drawImage(image, 0, 0, w, h * .052, 0, 0, w, h * .052);
  ctx.restore();
  const sky = ctx.createLinearGradient(0, 0, 0, pad);
  sky.addColorStop(0, 'rgba(38,87,141,.60)');
  // The reflected cloud strip starts at a fixed distance from the image.
  // Keep its cut edge behind the opaque sky as the available headroom grows.
  sky.addColorStop(1 - .37 * extension / pad, '#7394c0');
  sky.addColorStop(1 - .24 * extension / pad, 'rgba(115,148,192,.85)');
  sky.addColorStop(1, 'rgba(115,148,192,0)');
  ctx.fillStyle = sky;
  ctx.fillRect(0, 0, w, pad);
  ctx.drawImage(image, -left, pad);
  plate.offset.x = (plate.offset.x * w - left) / width;
  plate.offset.y = 1 - ((1 - plate.offset.y) * h + pad) / canvas.height;
  plate.repeat.x *= w / width;
  plate.repeat.y *= h / canvas.height;
  plate.image = canvas;
  plate.needsUpdate = true;
  return { canvas, origin: plate.offset.clone(), lift: rise / canvas.height };
}

// Foreground surfaces use depth. Only the opening camera pans the distant skyline.
export function atmosphere(image: HTMLImageElement, portrait: boolean, aspect = 9/16, arrival?: PerspectiveCamera) {
  const scene = new Scene();
  const plate = new Texture(image);
  let day: ReturnType<typeof daySky> | undefined;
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
  const snowNight = new Color(0x1d3049);
  const embers = new Color(0x625658);
  const flareLight = new Color(0xffd59c);
  const limitedSky = new Color(0xc5d4de);
  const overcast = new Color(0xbdcfdf);
  const groundBounce = new Color(0x978675);
  let pass: ReturnType<typeof moonlitPass> | undefined;
  function light(pos: Vec, sight: number, afterDusk: boolean, illumination = 0, blizzard = false, nightSight = sight): void {
    sun.target.position.set(pos.x / METRE, 0, pos.y / METRE);
    sun.position.copy(sun.target.position);
    sun.position.x -= 12;
    sun.position.y += 16;
    sun.position.z -= 10;
    const limited = sight < 9000;
    const flare = afterDusk ? Math.max(0, Math.min(1, illumination)) : 0;
    night.copy(blizzard ? snowNight : moon).lerp(embers, flare);
    if (!portrait && !afterDusk && !limited && day === undefined) day = daySky(image, plate, !!arrival);
    if (day && arrival) {
      // Absolute camera yaw keeps repeated pause frames and retries identical.
      const arc = Math.min(1, Math.max(0, arrival.rotation.y / ARRIVAL_YAW));
      plate.offset.set(day.origin.x * (1 - arc), day.origin.y + day.lift * arc);
    }
    const haze = blizzard ? overcast : limitedSky;
    scene.background = afterDusk ? night : limited ? haze : plate;
    const clearNight = afterDusk && !blizzard && !portrait;
    if (clearNight && !pass) {
      pass = moonlitPass(plate, night, aspect);
      scene.add(pass.mesh);
    }
    if (pass) {
      pass.mesh.visible = clearNight;
      pass.flare.value = flare;
    }
    fog.color.set(afterDusk ? night : limited ? haze : 0xbad3df);
    // At 220 m the high pass still needs rock detail. Haze softens the
    // far plane at 420 m. Restricted visibility keeps its own falloff.
    const daylight = portrait ? .009 : .0041;
    const fieldFog = limited ? .83 / (14 + sight / METRE) : afterDusk ? .013 : daylight;
    const nightFog = .83 / (14 + nightSight / METRE);
    fog.density = afterDusk ? nightFog + (fieldFog - nightFog) * flare : fieldFog;
    // Overcast snow gets more illumination from the sky and less from the key.
    // Flare light brings back the warm ground bounce without changing sight.
    sky.color.set(blizzard ? 0xd1e6fa : 0xddecff);
    sky.groundColor.set(blizzard ? 0x788da2 : groundBounce).lerp(groundBounce, flare);
    sky.intensity = afterDusk ? .54 + .38 * flare : blizzard ? 1.82 : 1.65;
    const dayKey = blizzard ? .88 : limited ? 1.2 : 2.65;
    const dayTint = blizzard ? 0xe1eef8 : 0xffe0ba;
    sun.intensity = afterDusk ? .36 + 2.15 * flare : dayKey;
    sun.color.set(afterDusk ? 0xa0caff : dayTint).lerp(flareLight, flare);
    fill.intensity = afterDusk ? .32 + .12 * flare : blizzard ? .63 : .55;
  }
  function dispose() {
    plate.dispose();
    sun.shadow.dispose();
    if (day) day.canvas.width = 0;
  }
  return { scene, light, dispose };
}

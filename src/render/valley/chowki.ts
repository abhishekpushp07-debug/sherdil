import {
  BufferGeometry, CanvasTexture, Color, DirectionalLight, HemisphereLight, LinearFilter,
  Mesh, MeshBasicMaterial, PerspectiveCamera, PlaneGeometry, Quaternion, Scene, SkinnedMesh,
  SRGBColorSpace, Vector3,
} from 'three';
import { makeSoldier } from './soldier.ts';

type Look = { body: string; dark: string };

function cabin(image: HTMLImageElement) {
  // Keep only the last panel on the GPU, with a small inset to exclude the seams.
  const canvas = document.createElement('canvas');
  canvas.width = 558;
  canvas.height = 465;
  const ctx = canvas.getContext('2d')!;
  const w = image.naturalWidth / 3, h = image.naturalHeight / 2;
  ctx.drawImage(image, 2 * w + 5, h + 4, w - 10, h - 8, 0, 0, 558, 465);
  const fade = ctx.createLinearGradient(0, 0, 0, 465);
  fade.addColorStop(0, 'rgba(11,29,41,.46)');
  fade.addColorStop(.3, 'rgba(11,29,41,0)');
  fade.addColorStop(.86, 'rgba(11,29,41,0)');
  fade.addColorStop(1, '#0b1d29');
  ctx.fillStyle = fade;
  ctx.fillRect(0, 0, 558, 465);
  const vignette = ctx.createRadialGradient(279, 207, 55, 279, 207, 385);
  vignette.addColorStop(0, 'rgba(11,29,41,.06)');
  vignette.addColorStop(1, 'rgba(11,29,41,.46)');
  ctx.fillStyle = vignette;
  ctx.fillRect(0, 0, 558, 465);
  // Clamp the bottom edge to fill the rest of the phone without a second panel.
  ctx.fillStyle = '#0b1d29';
  ctx.fillRect(0, 464, 558, 1);
  const map = new CanvasTexture(canvas);
  map.repeat.y = 1280 / 600;
  map.offset.y = 1 - map.repeat.y;
  map.colorSpace = SRGBColorSpace;
  map.generateMipmaps = false;
  map.minFilter = LinearFilter;
  return map;
}

function contact() {
  // A single floor decal follows the fixed stance through the whole turn.
  const canvas = document.createElement('canvas');
  canvas.width = canvas.height = 128;
  const ctx = canvas.getContext('2d')!;
  ctx.setTransform(100, 0, 0, 100, 64, 64);
  function oval(x: number, z: number, yaw: number, width: number, length: number, strength: number) {
    ctx.save();
    ctx.translate(x, z);
    ctx.rotate(yaw);
    ctx.scale(width, length);
    const shade = ctx.createRadialGradient(0, 0, 0, 0, 0, 1);
    shade.addColorStop(0, 'rgba(0,0,0,' + strength + ')');
    shade.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = shade;
    ctx.fillRect(-1, -1, 2, 2);
    ctx.restore();
  }
  oval(0, 0, 0, .59, .6, .5);
  for (const side of [-1, 1]) oval(.195 * side, .159 * side - .067, side * .16, .165, .29, 1);
  const plane = new Mesh(new PlaneGeometry(1.28, 1.28), new MeshBasicMaterial({
    map: new CanvasTexture(canvas), transparent: true, depthWrite: false,
  }));
  plane.rotation.x = -Math.PI / 2;
  return plane;
}

function wardrobe(mesh: SkinnedMesh) {
  // Only the dye buffer is private. Reuse every other attribute of the shared hero.
  const base = mesh.geometry, original = base.getAttribute('color');
  const colors = original.clone(), geometry = new BufferGeometry();
  geometry.setIndex(base.index);
  for (const key in base.attributes) geometry.setAttribute(key, base.getAttribute(key));
  geometry.setAttribute('color', colors);
  mesh.geometry = geometry;
  const body = new Color(), dark = new Color();
  let lastBody = '', lastDark = '';
  return (look: Look) => {
    if (look.body === lastBody && look.dark === lastDark) return;
    lastBody = look.body;
    lastDark = look.dark;
    body.setHex(parseInt(lastBody.replace('#', ''), 16));
    dark.setHex(parseInt(lastDark.replace('#', ''), 16));
    const fabric = body.getHex() === 0x4f6b3a ? 0 : 1;
    // Keep bright gold and saffron trim muted against the underlying canvas.
    const accent = dark.getHex() === 0x34482a ? 0 : dark.r > body.r ? .42 : 1;
    for (let i = 0; i < original.count; i++) {
      const r = original.getX(i), g = original.getY(i), b = original.getZ(i);
      // The fatigues, helmet and vest have olive dyes. Leave skin, leather and metal alone.
      if (g <= r || r < b * 1.2) continue;
      const trim = g > 1.027 * r, dye = trim ? dark : body;
      const strength = trim ? accent : fabric;
      const light = r / .188;
      colors.setXYZ(i, r + strength * (dye.r * light - r),
        g + strength * (dye.g * light - g), b + strength * (dye.b * light - b));
    }
    colors.needsUpdate = true;
  };
}

// A minimum-jerk turn comes to rest without a snap at either end of the glance.
function settle(seconds: number, start: number, duration: number): number {
  const t = Math.min(1, Math.max(0, (seconds - start) / duration));
  return t * t * t * (10 + t * (6 * t - 15));
}

export function chowki(image: HTMLImageElement) {
  const scene = new Scene(), camera = new PerspectiveCamera(60, 9 / 16, .1, 12);
  camera.position.set(0, 1.5, -4.88);
  camera.rotation.y = Math.PI;
  camera.setViewOffset(720, 1280, 0, 458, 720, 1280);
  const backdrop = cabin(image);
  scene.background = backdrop;
  const key = new DirectionalLight(0xffdcc1, 4.4);
  key.position.set(-5, 4, -4);
  const rim = new DirectionalLight(0xa4d1ff, 5.75);
  rim.position.set(4, 1, 5);
  const figure = makeSoldier('hero');
  const root = figure.root;
  root.add(contact());
  scene.add(new HemisphereLight(0xbaceff, 0x99877f, 1.65), key, rim, root);
  const tint = wardrobe(root.getObjectByName('uniform') as SkinnedMesh);
  const stance = { x: 0, z: -1, phase: 0, cycleLength: 0, stance: .53, blend: 0 };
  const head = root.getObjectByName('head')!, rifle = root.getObjectByName('rifle')!;
  const chest = root.getObjectByName('chest')!;
  const left = root.getObjectByName('left.upperArm')!, right = root.getObjectByName('right.upperArm')!;
  const low = new Quaternion().setFromAxisAngle(new Vector3(1, 0, 0), -.61);
  function advance(seconds: number, angle: number, look: Look) {
    tint(look);
    root.rotation.y = .80 + angle;
    figure.pose(seconds, 0, 0, false, stance);
    chest.rotation.y += .025 * Math.sin(.79 * seconds);
    // Check the ridge, then glance down the path. The unequal holds drift
    // against the eight-second turntable, leaving the shoulders and sights alone.
    const watch = seconds % 10.7;
    const ridge = settle(watch, .18, .78) - settle(watch, 1.74, 1.13);
    const path = settle(watch, 4.86, .88) - settle(watch, 6.82, .96);
    head.rotation.y += -.32 - .40 * ridge + .35 * path;
    head.rotation.x += -.024 + .058 * ridge - .071 * path;
    head.rotation.z += .018 * ridge - .012 * path;
    // Lower the weapon and both solved arms about the shoulder line to preserve the grips.
    rifle.position.y -= left.position.y;
    rifle.position.applyQuaternion(low);
    rifle.position.y += left.position.y;
    rifle.quaternion.premultiply(low);
    left.quaternion.premultiply(low);
    right.quaternion.premultiply(low);
  }
  return { scene, camera, advance, dispose: () => backdrop.dispose() };
}

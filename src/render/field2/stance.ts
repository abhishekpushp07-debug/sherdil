import {
  DirectionalLight, HemisphereLight, type Object3D, OrthographicCamera, Quaternion, Scene, Vector3, WebGLRenderer,
} from 'three';
import { NEUTRAL } from '../../core2/bot2.ts';
import { CROUCH_TICKS2, DT2, PRONE_TICKS2 } from '../../core2/data/index.ts';
import { range } from '../../core2/scenarios/range.ts';
import { step2 } from '../../core2/step.ts';
import { createWorld2 } from '../../core2/world.ts';
import { makePlayerSoldier } from '../valley/soldier.ts';

const shoulderAxis = new Vector3(1, 0, 0);
const mount = new Quaternion();

function smooth(value: number): number {
  const t = Math.max(0, Math.min(1, value));
  return t * t * (3 - 2 * t);
}

/** Apply after figure.pose. The rig faces -Z, with its soles on Y = 0. */
export function applyStance(root: Object3D, crouch: number, prone: number): void {
  const lower = smooth(crouch + 2 * prone);
  if (lower === 0) return;
  const lay = smooth(prone);
  const joint = (name: string) => root.getObjectByName(name)!;
  const hips = joint('hips');
  const chest = joint('chest');
  const head = joint('head');
  const rifle = joint('rifle');
  const baseHeight = hips.position.y + (0.60 - hips.position.y) * lower;
  const back = 0.19 * lower;
  // Let the knees come down first, then extend both legs behind the pelvis.
  const extension = Math.max(0, 2.74 * lay - 1.28);
  hips.position.y = baseHeight - 0.45 * (1 - Math.cos(extension));
  hips.position.z += back - 0.41 * lay;

  const lean = 0.36 * lower + 1.08 * lay;
  chest.rotateX(-lean);
  head.rotateX(lean * 0.9);
  // Counter-pitch the solved arms and weapon as one unit about the shoulder line.
  mount.setFromAxisAngle(shoulderAxis, lean + 0.065 * lower + 0.068 * lay);
  const shoulderY = joint('left.upperArm').position.y;
  rifle.position.y -= shoulderY;
  rifle.position.applyQuaternion(mount);
  rifle.position.y += shoulderY;
  rifle.quaternion.premultiply(mount);

  const toe = 1.46 * lay;
  const ankle = 0.08 * Math.cos(toe) + 0.216 * Math.sin(toe);
  for (const side of [-1, 1]) {
    const prefix = side < 0 ? 'left.' : 'right.';
    joint(prefix + 'upperArm').quaternion.premultiply(mount);
    const thigh = joint(prefix + 'thigh');
    const shin = joint(prefix + 'shin');
    const foot = joint(prefix + 'foot');
    const a = -shin.position.y, b = -foot.position.y;
    const reach = back - side * 0.044;
    const h = baseHeight - 0.08;
    const d = Math.sqrt(reach * reach + h * h);
    const bend = Math.acos(Math.min(1, (d * d + a * a - b * b) / (2 * a * d)));
    const turn = (Math.atan2(reach, h) + bend) * (1 - lay) - 1.46 * lay;
    const knee = hips.position.y - a * Math.cos(turn);
    const calf = -Math.acos(Math.max(-1, Math.min(1, (knee - ankle) / b)));
    thigh.rotation.set(turn, side * (0.38 * lay - 0.16 * lower), 0, 'YXZ');
    shin.rotation.set(calf - turn, 0, 0);
    foot.rotation.set(-toe - calf, 0, 0);
  }
}

// A fixed horizon and a level ridge keep the contact line visible in profile.
function ridge(width: number, height: number, floor: number): HTMLCanvasElement {
  const canvas = document.createElement('canvas');
  canvas.width = width;
  canvas.height = height;
  const ctx = canvas.getContext('2d')!;
  const sky = ctx.createLinearGradient(0, 0, 0, floor);
  sky.addColorStop(0, '#7797ac');
  sky.addColorStop(0.55, '#f4e2c5');
  sky.addColorStop(1, '#f5d39c');
  ctx.fillStyle = sky;
  ctx.fillRect(0, 0, width, floor);

  // Successive silhouettes fade into the morning haze.
  for (const [layer, colour] of ['#d2c9b8', '#b6b9b0', '#9da9a5'].entries()) {
    ctx.fillStyle = colour;
    ctx.beginPath();
    ctx.moveTo(0, floor);
    for (let x = 0; x <= width; x++) {
      const u = x / width;
      let y = 0.5 + 0.19 * layer + (u - 0.5) * (layer % 2 ? 0.34 : -0.38);
      for (let f = 1; f <= 128; f *= 2) y += 0.04 / f * Math.sin(9 * f * u + 5 * layer + f);
      ctx.lineTo(x, y * floor);
    }
    ctx.lineTo(width, floor);
    ctx.fill();
  }
  const earth = ctx.createLinearGradient(0, floor, 0, height);
  earth.addColorStop(0, '#927d5e');
  earth.addColorStop(0.08, '#706048');
  earth.addColorStop(1, '#393832');
  ctx.fillStyle = earth;
  ctx.fillRect(0, floor, width, height - floor);
  let grain = 7;
  const sample = () => (grain = grain * 16807 % 2147483647) / 2147483647;
  for (let i = 0; i < 5600; i++) {
    const depth = sample();
    ctx.fillStyle = i % 2 ? '#171a181a' : '#ffdf9b1e';
    ctx.fillRect(sample() * width, floor + depth * depth * (height - floor), 1 + i % 6, 1 + i % 2);
  }
  ctx.fillStyle = '#3e382b';
  ctx.fillRect(0, floor, width, 2);
  return canvas;
}

export async function stanceScene(canvas: HTMLCanvasElement, seed: number) {
  const { width, height } = canvas;
  const ctx = canvas.getContext('2d')!;
  const floor = Math.round(height * 0.68);
  const scale = Math.min(width / 2.8, floor / 2);
  const backdrop = ridge(width, height, floor);
  const renderer = new WebGLRenderer({ alpha: true, antialias: true });
  const top = Math.ceil(2 * scale);
  renderer.setSize(width, top + 32, false);
  const camera = new OrthographicCamera(-width / (2 * scale), width / (2 * scale), top / scale, -32 / scale, 0.1, 12);
  camera.position.set(4, 0, -1.54);
  camera.lookAt(0, 0, -0.39);

  const scene = new Scene();
  const figure = makePlayerSoldier();
  const sun = new DirectionalLight(0xffe0b3, 2.7);
  sun.position.set(4, 5, -4);
  const rim = new DirectionalLight(0xffedce, 3);
  rim.position.set(-3, 2, 3);
  scene.add(figure.root, new HemisphereLight(0xe3f3ff, 0xb9966f, 1.8), sun, rim);

  const contacts = ['left.foot', 'right.foot', 'hips', 'right.forearm'].map(name => figure.root.getObjectByName(name)!);
  const point = new Vector3();
  function shadows() {
    for (const bone of contacts) {
      const boot = bone.name.endsWith('.foot');
      point.set(0, boot ? -0.08 : 0, boot ? -0.12 : 0).applyMatrix4(bone.matrixWorld);
      const alpha = Math.max(0, 0.48 - point.y);
      if (alpha === 0) continue;
      const x = (point.project(camera).x + 1) * width / 2;
      ctx.save();
      ctx.translate(x, floor + 2);
      ctx.scale(scale * (boot ? 0.29 : 0.66), 8);
      const shade = ctx.createRadialGradient(0, 0, 0, 0, 0, 1);
      shade.addColorStop(0, `rgba(23,18,12,${alpha})`);
      shade.addColorStop(1, 'transparent');
      ctx.fillStyle = shade;
      ctx.fillRect(-1, 0, 2, 1);
      ctx.restore();
    }
  }

  const start = () => createWorld2(range(), seed);
  let world = start();
  return (tick: number) => {
    if (tick < world.tick) world = start();
    while (world.tick < tick) {
      if (world.status !== 'playing') throw new Error('The stance range ended before the capture');
      const time = world.tick * DT2;
      const stance = time === 0.5 ? 'crouch' : time === 1.5 ? 'prone' : time === 3 ? 'stand' : null;
      step2(world, { ...NEUTRAL, stance });
    }
    const { stance, change } = world.soldier;
    const duration = stance === 'prone' || change?.to === 'prone' ? PRONE_TICKS2 : CROUCH_TICKS2;
    const t = change ? 1 - change.ticksLeft / duration : 0;
    const weight = (name: string) => stance === name ? 1 - t : change?.to === name ? t : 0;
    figure.pose(tick * DT2, 0, 0, false);
    applyStance(figure.root, weight('crouch'), weight('prone'));
    renderer.render(scene, camera);
    ctx.drawImage(backdrop, 0, 0);
    shadows();
    ctx.drawImage(renderer.domElement, 0, floor - top);
    ctx.fillStyle = '#172932';
    ctx.font = 'bold 36px sans-serif';
    ctx.fillText(stance.toUpperCase(), 36, 66);
    return { seed, tick: world.tick };
  };
}

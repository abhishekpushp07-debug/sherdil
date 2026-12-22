import { uniformLook } from '../app/home.ts';
import { botInput } from '../core/bot.ts';
import { VIEW } from '../core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../core/data/missions.ts';
import { tr } from '../core/data/strings.ts';
import { createWorld, step } from '../core/sim.ts';
import { fxNew, fxStep, fxWatch } from '../render/fx.ts';
import { stanceScene } from '../render/field2/stance.ts';
import { lowAmmoScene, sightScene } from '../render/debug2.ts';
import { prepareValley } from './valley.ts';

export type Frame = (tick: number) => { seed: number; tick: number };
type OpenScene = (canvas: HTMLCanvasElement, seed: number) => Promise<Frame>;

const card: OpenScene = async (canvas, seed) => {
  const ctx = canvas.getContext('2d')!;
  return tick => {
    ctx.fillStyle = '#142236';
    ctx.fillRect(0, 0, canvas.width, canvas.height);
    ctx.fillStyle = '#ffffff';
    ctx.font = 'bold 56px monospace';
    ctx.textAlign = 'center';
    ctx.fillText(`seed ${seed} tick ${tick}`, canvas.width / 2, 175, canvas.width - 24);
    ['#ff0000', '#00ff00', '#0000ff'].forEach((color, i) => {
      ctx.fillStyle = color;
      ctx.fillRect(150 + i * 200, 250, 100, 100);
    });
    return { seed, tick };
  };
};

const mission1: OpenScene = async (canvas, seed) => {
  const ctx = canvas.getContext('2d')!;
  const scale = Math.min(canvas.width / VIEW.w, canvas.height / VIEW.h);
  const x = (canvas.width - VIEW.w * scale) / 2, y = (canvas.height - VIEW.h * scale) / 2;
  ctx.setTransform(scale, 0, 0, scale, x, y);
  let invalidate: () => void = () => {};
  const valley = prepareValley(canvas, () => invalidate(), () => uniformLook('jungle'));
  valley.layout(x, y, VIEW.w * scale, VIEW.h * scale);
  const lang = tr(0);
  function start() {
    const world = createWorld(missionById(1), seed, expectedLoadout(1));
    const fx = fxNew(false);
    fxWatch(fx, world);
    return { world, fx };
  }
  let { world, fx } = start();
  let current = 0;
  function draw() {
    ctx.clearRect(0, 0, VIEW.w, VIEW.h);
    return valley.play(ctx, world, fx, lang, null, world.status === 'playing');
  }
  if (!draw()) {
    await new Promise<void>(resolve => { invalidate = resolve; });
    if (!draw()) throw new Error('Mission 1 needs WebGL 2 and the valley artwork');
  }
  return tick => {
    if (tick < current) {
      ({ world, fx } = start());
      current = 0;
    }
    for (; current < tick; current++) {
      const playing = world.status === 'playing';
      step(world, botInput(world));
      if (playing) {
        fxStep(fx, world.events, world.p.pos, world.blasts);
        fxWatch(fx, world);
      }
    }
    if (!draw()) throw new Error('Mission 1 lost the 3D field');
    return { seed, tick };
  };
};

export const scenes = new Map<string, OpenScene>([
  ['card', card],
  ['mission1', mission1],
  ['stance', stanceScene],
  ['sight', sightScene],
  ['lowammo', lowAmmoScene],
]);

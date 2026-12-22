import { toggle } from './settings.ts';
import type { Save } from './save.ts';
import { VIEW } from '../core/data/arsenal.ts';
import { loadoutFor, missionById } from '../core/data/missions.ts';
import { createWorld } from '../core/sim.ts';
import type { Vec, World } from '../core/types.ts';
import { drawWorld, fxNew } from '../render/draw.ts';
import { masthead } from '../render/valley/masthead.ts';
import { disc, hash, PAL, type Ctx } from '../render/primitives.ts';

export function titleWorld(): World {
  return createWorld(missionById(1), 1, loadoutFor([], 0));
}

export function driftPos(seconds: number, start: Readonly<Vec>): Vec {
  const period = 64;
  const phase = (seconds % period) * (Math.PI * 2 / period);
  return { x: start.x + 160 * Math.sin(phase), y: start.y + 58 * (1 - Math.cos(phase)) };
}

export function flakes(seconds: number): (Vec & { size: number })[] {
  const time = ((seconds % VIEW.h) + VIEW.h) % VIEW.h;
  return Array.from({ length: 120 }, (_, index) => {
    const speed = 30 + Math.floor(31 * hash(index, 1));
    return {
      x: VIEW.w * hash(index, 2),
      y: (VIEW.h * hash(index, 3) + time * speed) % VIEW.h,
      size: 1.25 + 2.25 * hash(index, 4),
    };
  });
}

export const PLAY_DESTINATION = 'home';

export function createTitleController(t: (key: string) => string) {
  let fallback: World | undefined;
  const fx = fxNew(false);

  function draw(c: Ctx, seconds: number, portrait: boolean): void {
    if (!portrait) {
      fallback ??= titleWorld();
      fallback.p.pos = driftPos(seconds, fallback.m.start);
      drawWorld(c, fallback, fx, t, null, false);
    }
    for (const { x, y, size } of flakes(seconds)) {
      disc(c, x, y, size * .72, size > 2.7 ? '#fcfdffac' : '#d6e8fb88');
    }
    const veil = c.createLinearGradient(0, 0, 0, 330);
    veil.addColorStop(0, PAL.ink);
    veil.addColorStop(.64, PAL.ink);
    veil.addColorStop(1, PAL.ink + '00');
    c.save();
    c.fillStyle = veil;
    c.globalAlpha *= .45;
    c.fillRect(0, 0, VIEW.w, 330);
    c.restore();
    masthead(c, t('app.title'), t('app.operation'));
  }
  function action(content: string, save?: Save) {
    if (content === 'settings.lang' && save) return { kind: 'language', save: toggle(save, 'lang') } as const;
    if (content === 'menu.settings') return { kind: 'push', id: 'settings' } as const;
    if (content === 'menu.play') return { kind: 'play' } as const;
    return { kind: 'stay' } as const;
  }
  return { draw, action };
}

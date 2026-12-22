import type { Controller } from './router.ts';
import { drawScreen } from './drawScreen.ts';
import { box, line, text, type Ctx } from '../render/primitives.ts';
import { GOLD, PAPER } from '../render/cover.ts';
import { chapter, drawLocation } from '../render/missions.ts';
import { ENDLESS, MISSIONS } from '../core/data/missions.ts';
import { clamp } from '../core/geom.ts';
import { unlocked } from './progress.ts';
import type { Save } from './save.ts';
import { SCREENS, type Box } from './screens.ts';

function idsFor(part: 1 | 2): readonly number[] {
  return Object.freeze(MISSIONS.filter(m => m.part === part && m.id !== ENDLESS.id).map(m => m.id));
}

const BLOCKS = Object.freeze([idsFor(1), idsFor(2)] as const);

export function missionBlocks(): readonly [readonly number[], readonly number[]] {
  return BLOCKS;
}

export function tileBox(id: number): Box {
  if (!Number.isInteger(id) || id < 1 || id > 20) throw new RangeError(`No campaign tile for mission ${id}`);
  const index = id - 1;
  const row = Math.floor((index % 10) / 2);
  return { x: 40 + (index % 2) * 330, y: (id <= 10 ? 110 : 690) + row * 102, w: 310, h: 90 };
}

export function isOpen(stars: Readonly<Record<number, number>>, id: number): boolean {
  const part2Open = (stars[10] ?? 0) > 0;
  if (!part2Open && BLOCKS[1].includes(id)) return false;
  return id !== ENDLESS.id && unlocked({ stars }, id);
}

export function starRow(n: number): string {
  const filled = Number.isNaN(n) ? 0 : clamp(Math.floor(n), 0, 3);
  return '★'.repeat(filled) + '☆'.repeat(3 - filled);
}

type TileDetails = {
  readonly id: number;
  readonly nameKey: `m${number}.name`;
  readonly box: Box;
};

export type TileView = TileDetails & (
  | { readonly kind: 'open'; readonly stars: string }
  | { readonly kind: 'locked' }
);

export function tileView(save: Pick<Save, 'stars'>, id: number): TileView {
  const tile: TileDetails = { id, nameKey: `m${id}.name`, box: tileBox(id) };
  if (!isOpen(save.stars, id)) return { ...tile, kind: 'locked' };
  return { ...tile, kind: 'open', stars: starRow(save.stars[id] ?? 0) };
}

type Translate = (key: string) => string;
export function drawTile(c: Ctx, view: TileView, t: Translate, atlas?: HTMLImageElement): void {
  const { x, y, w, h } = view.box;
  const open = view.kind === 'open';
  c.save();
  box(c, x, y, w, h, '#162e3d', undefined, 11);
  c.clip();
  if (atlas) {
    const opacity = c.globalAlpha;
    c.globalAlpha *= open ? .97 : .64;
    drawLocation(c, atlas, view.id, x + 48, y, w - 48, h);
    c.globalAlpha = opacity;
  }
  const shade = c.createLinearGradient(x, y, x + w, y);
  shade.addColorStop(0, open ? '#214456' : '#132b3b');
  shade.addColorStop(.30, '#081e2ded');
  shade.addColorStop(.75, '#0a1c2aa1');
  shade.addColorStop(1, '#0819254a');
  c.fillStyle = shade;
  c.fillRect(x, y, w, h);
  const edge = open ? GOLD : '#9eb7c7';
  text(c, String(view.id).padStart(2, '0'), x + 27, y + 45, 24, edge, 'center', true);
  line(c, x + 53, y + 23, x + 53, y + 67, open ? '#968262' : '#365264', 1.5);
  const name = t(view.nameKey);
  const family = 'system-ui, "Noto Sans Devanagari", sans-serif';
  c.shadowColor = '#06111b';
  c.shadowBlur = 5;
  c.shadowOffsetY = 1;
  c.textAlign = 'left';
  c.fillStyle = open ? PAPER : '#e1edf2';
  let px = 25;
  c.font = '700 ' + px + 'px ' + family;
  while (px > 20 && c.measureText(name).width > w - 75) c.font = '700 ' + (--px) + 'px ' + family;
  c.fillText(name, x + 65, y + 29, w - 75);
  if (view.kind === 'open') text(c, view.stars, x + 65, y + 64, 26, GOLD);
  else {
    c.strokeStyle = edge;
    c.lineWidth = 2.5;
    c.beginPath();
    c.arc(x + 74, y + 61, 5, Math.PI, Math.PI * 2);
    c.stroke();
    box(c, x + 66, y + 60, 16, 12, edge, undefined, 2);
    c.fillStyle = '#d1e0e9';
    c.font = '500 18px ' + family;
    c.fillText(t('menu.locked'), x + 90, y + 64, w - 99);
  }
  c.restore();
  box(c, x, y, w, h, 'transparent', open ? '#b3945d' : '#294454', 11);
}

const layout = SCREENS.find(screen => screen.id === 'missions')!;
const back = { ...layout, elements: layout.elements.filter(e => e.content === 'menu.back') };
const starBar = layout.elements.find(e => e.content === 'stars')!;
const headings = layout.elements.filter(e => e.kind === 'text');

export function createMissionsController(
  getSave: () => Pick<Save, 'stars'>, t: Translate, atlas?: HTMLImageElement,
  play?: (name: 'locked' | 'tap') => void, reduced = () => false,
) {
  let shake: { id: number; at: number } | null = null;
  let chosen: number | null = null;
  let views: TileView[] = [];
  let totals: number[] = [];
  let total = starTotal({});
  return {
    enter() {
      chosen = null;
      shake = null;
      const save = getSave();
      views = BLOCKS.flatMap(group => group.map(id => tileView(save, id)));
      totals = BLOCKS.map(group => chapterTotal(group, save.stars));
      total = starTotal(save.stars);
    },
    leave() { shake = null; },
    get moving() { return shake !== null; },
    get views() { return views; },
    get chosen() { return chosen; },
    action(content: string, x?: number, y?: number, now = 0) {
      if (content === 'menu.back') return { kind: 'pop' };
      const action = x === undefined || y === undefined ? null : tapAction(views, x, y);
      if (!action) return { kind: 'stay' };
      if (action.kind === 'locked') {
        shake = reduced() ? null : { id: action.id, at: now };
        play?.('locked');
        return { kind: 'stay' };
      }
      play?.('tap');
      chosen = action.id;
      return { kind: 'push', id: 'brief' };
    },
    draw(c, now) {
      if (shake && (now - shake.at >= SHAKE_MS || reduced())) shake = null;
      drawScreen(c, back, t);
      box(c, starBar.x, starBar.y, starBar.w, starBar.h, '#203c4a', undefined, 9);
      text(c, '★', starBar.x + 31, 20, 24, GOLD, 'center');
      text(c, total.earned + ' / ' + total.max, starBar.x + 107, 20, 24, PAPER, 'center', true);
      headings.forEach((heading, i) => chapter(c, t(heading.content), heading.y + heading.h / 2, totals[i] ?? 0));
      for (const view of views) {
        if (shake && view.id === shake.id) {
          c.save();
          c.translate(shakeOffset(now - shake.at), 0);
          drawTile(c, view, t, atlas);
          c.restore();
        } else drawTile(c, view, t, atlas);
      }
    },
  } satisfies Controller & { readonly views: readonly TileView[]; readonly chosen: number | null; readonly moving: boolean };
}

export function tileAt(views: readonly TileView[], x: number, y: number): TileView | null {
  return views.find(({ box: b }) => x >= b.x && x <= b.x + b.w && y >= b.y && y <= b.y + b.h) ?? null;
}

export type MissionsAction =
  | { readonly kind: 'brief'; readonly id: number }
  | { readonly kind: 'locked'; readonly id: number };

export function tapAction(views: readonly TileView[], x: number, y: number): MissionsAction | null {
  const target = tileAt(views, x, y);
  if (!target) return null;
  return { kind: target.kind === 'open' ? 'brief' : 'locked', id: target.id };
}

const SHAKE_MS = 300;
export function shakeOffset(elapsed: number): number {
  if (!(elapsed > 0 && elapsed < SHAKE_MS)) return 0;
  const progress = elapsed / SHAKE_MS;
  return 8 * (1 - progress) * Math.sin(6 * Math.PI * progress);
}

function chapterTotal(group: readonly number[], stars: Readonly<Record<number, number>>): number {
  return group.reduce((sum, id) => sum + clamp(Math.floor(stars[id] || 0), 0, 3), 0);
}

export function starTotal(stars: Readonly<Record<number, number>>) {
  const campaign = BLOCKS.flat();
  return { earned: chapterTotal(campaign, stars), max: campaign.length * 3 };
}

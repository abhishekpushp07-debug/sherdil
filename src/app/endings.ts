import { VIEW } from '../core/data/arsenal.ts';
import { clamp } from '../core/geom.ts';
import type { Rect, Vec } from '../core/types.ts';
import type { Save } from './save.ts';
import { markStory, setFor } from './story.ts';

const WALK_END = 3;
const UNFOLD_START = 4.5;
const UNFOLD_END = 6.5;
const SCENE_END = 8;
export const GROUND_Y = 560;

function progress(time: number, start: number, end: number): number {
  return clamp((time - start) / (end - start), 0, 1);
}

export function flagPose(seconds: number): { walk: number; pole: number; cloth: number; done: boolean } {
  const time = Number.isFinite(seconds) ? seconds : 0;
  return {
    walk: progress(time, 0, WALK_END),
    pole: progress(time, WALK_END, UNFOLD_START),
    cloth: progress(time, UNFOLD_START, UNFOLD_END),
    done: time >= SCENE_END,
  };
}

export function canSkip(seconds: number): boolean {
  return Number.isFinite(seconds) && seconds >= 2;
}

export function soldierPoint(seconds: number): Vec {
  return { x: 320, y: 860 - (860 - GROUND_Y) * flagPose(seconds).walk };
}

export function toneDue(previous: number, seconds: number): boolean {
  return Number.isFinite(previous) && Number.isFinite(seconds) && previous < UNFOLD_START && seconds >= UNFOLD_START;
}

export const FLAG_POLE_X = 360;
export const FLAG_TOP_Y = 238;

const FLAG_WIDTH = 234;
const FLAG_HEIGHT = 156;
const BAND_COLOURS = ['saffron', 'white', 'green'] as const;
type FlagBand = Rect & { colour: typeof BAND_COLOURS[number] };

export function flagBands(seconds: number): FlagBand[] {
  const { cloth } = flagPose(seconds);
  if (cloth === 0) return [];
  const w = FLAG_WIDTH * cloth;
  const h = (FLAG_HEIGHT / BAND_COLOURS.length) * cloth;
  return BAND_COLOURS.map((colour, index) => ({ colour, x: FLAG_POLE_X, y: FLAG_TOP_Y + index * h, w, h }));
}

export function poleTop(seconds: number): number {
  return GROUND_Y - (GROUND_Y - FLAG_TOP_Y) * flagPose(seconds).pole;
}

export type EndingKind = 'none' | 'flag' | 'homecoming';

export function endingFor(missionId: number, won: boolean): { kind: EndingKind } {
  if (!won) return { kind: 'none' };
  if (missionId === 10) return { kind: 'flag' };
  if (missionId === 20) return { kind: 'homecoming' };
  return { kind: 'none' };
}

export function afterWin(missionId: number, won: boolean, save: Save): { show: 'none' | 'flag' | 'end20'; save: Save } {
  const { kind } = endingFor(missionId, won);
  if (kind === 'flag') return { show: 'flag', save: markStory(save, 'end10') };
  if (kind === 'homecoming') return { show: 'end20', save: markStory(save, 'end20') };
  return { show: 'none', save };
}

export function part2Due(save: Save): boolean {
  return setFor({ kind: 'play', mission: 11 }, save) === 'part2';
}

export function markPart2(save: Save): Save {
  return markStory(save, 'part2');
}

export function creditsRoll(seconds: number, contentHeight: number): { y: number; done: boolean } {
  const elapsed = Number.isFinite(seconds) ? Math.max(0, seconds) : 0;
  const height = Number.isFinite(contentHeight) ? Math.max(0, contentHeight) : 0;
  const y = Math.max(-height, VIEW.h - 60 * elapsed);
  return { y, done: y + height <= 0 };
}

export function endingNext(step: 'homecoming' | 'credits'): 'credits' | 'result' {
  return step === 'homecoming' ? 'credits' : 'result';
}

type ReplayPlan =
  | { show: 'flag'; returnTo: 'credits' }
  | { show: 'story'; set: 'end20'; returnTo: 'credits' };

export function replayPlan(button: 'flag' | 'homecoming'): ReplayPlan {
  return button === 'flag' ? { show: 'flag', returnTo: 'credits' } : { show: 'story', set: 'end20', returnTo: 'credits' };
}

import { clamp } from '../core/geom.ts';
import type { Vec } from '../core/types.ts';

const WALK_END = 3;
const UNFOLD_START = 4.5;
const UNFOLD_END = 6.5;
const SCENE_END = 8;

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
  return { x: 320, y: 860 - 300 * flagPose(seconds).walk };
}

import type { MissionDef, Rect, Vec } from '../core/types.ts';

type MapFit = { bounds: Rect; project(point: Vec): Vec };

export function fitMap(size: MissionDef['size'], rect: Rect): MapFit | null {
  const dimensions = [size.w, size.h, rect.w, rect.h];
  if (!dimensions.every((value) => Number.isFinite(value) && value > 0)) return null;
  if (!Number.isFinite(rect.x) || !Number.isFinite(rect.y)) return null;

  const scale = Math.min(rect.w / size.w, rect.h / size.h);
  if (!Number.isFinite(scale) || scale <= 0) return null;
  const w = size.w * scale;
  const h = size.h * scale;
  const x = rect.x + (rect.w - w) / 2;
  const y = rect.y + (rect.h - h) / 2;
  return {
    bounds: { x, y, w, h },
    project: (point) => ({ x: x + point.x * scale, y: y + point.y * scale }),
  };
}

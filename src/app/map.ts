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

export type MapMarker =
  | { kind: 'delivery'; pos: Vec; order: number }
  | { kind: 'start' | 'rescue' | 'base' | 'hold' | 'summit' | 'boss' | 'target'; pos: Vec };

export function mapMarkers({ start, size, objective, placed }: MissionDef): MapMarker[] {
  const origin: MapMarker = { kind: 'start', pos: start };
  switch (objective.kind) {
    case 'survive':
      return [origin];
    case 'deliver':
      return [origin, ...objective.stops.map((pos, index): MapMarker => ({ kind: 'delivery', pos, order: index + 1 }))];
    case 'rescue':
      return [origin, ...objective.casualties.map((pos): MapMarker => ({ kind: 'rescue', pos })), { kind: 'base', pos: objective.base }];
    case 'hold': {
      const { x, y, w, h } = objective.zone;
      return [origin, { kind: 'hold', pos: { x: x + w / 2, y: y + h / 2 } }];
    }
    case 'climb':
      return [origin, { kind: 'summit', pos: { x: size.w / 2, y: objective.summitY } }];
    case 'destroy':
    case 'boss': {
      const targets = placed.filter(({ target }) => target).map(({ kind, pos }): MapMarker => ({
        kind: objective.kind === 'boss' && kind === 'boss' ? 'boss' : 'target',
        pos,
      }));
      return [origin, ...targets];
    }
  }
}

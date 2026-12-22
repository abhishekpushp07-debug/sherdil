import type { MissionDef } from '../core/types.ts';

export function boardFor({ objective }: Pick<MissionDef, 'objective'>): 'kills' | 'time' {
  return objective.kind === 'survive' || objective.kind === 'hold' ? 'kills' : 'time';
}

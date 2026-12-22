import type { Blast, World } from '../core/types.ts';

export type WeatherCue = 'flare' | 'warn' | 'boulder' | 'wind';
export type WeatherCueState = { readonly tick: number; readonly heard: readonly Blast[] };

const empty: readonly Blast[] = [];
export function windDue(tick: number): boolean {
  return tick > 0 && tick % 60 === 0;
}

export function weatherCues(w: World, previous?: WeatherCueState): { cues: WeatherCue[]; state: WeatherCueState } {
  const cues: WeatherCue[] = [];
  if (previous?.tick === w.tick) return { cues, state: previous };
  if (w.events.some(({ type }) => type === 'flare')) cues.push('flare');

  const heard = w.blasts.length > 0 ? w.blasts.filter(({ side }) => side === 'them') : empty;
  for (const blast of heard) if (!previous?.heard.includes(blast)) cues.push('warn');
  for (const shot of w.shots) if (shot.side === 'rock' && shot.life === 9) cues.push('boulder');
  if (w.m.modifiers.blizzard && windDue(w.tick)) cues.push('wind');
  return { cues, state: { tick: w.tick, heard } };
}

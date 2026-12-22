import { bossShielded } from '../core/foes.ts';
import type { TrackName } from '../audio/music.ts';
import type { MissionDef, World } from '../core/types.ts';

export type ScreenTrack = TrackName | 'mission' | 'silence';

const screenTracks: Readonly<Record<string, ScreenTrack>> = {
  tribute: 'silence', title: 'chowki', story: 'chowki', home: 'chowki', missions: 'chowki', brief: 'chowki',
  hud: 'mission', cards: 'mission', pause: 'mission', revive: 'chowki', win: 'jeet', lose: 'silence',
  unlock: 'chowki', shop: 'chowki', medals: 'chowki', records: 'chowki', daily: 'chowki', settings: 'chowki',
  comfort: 'chowki', consent: 'chowki', endless: 'chowki', flag: 'jeet', credits: 'chowki',
};

export function trackForScreen(screenId: string): ScreenTrack {
  return Object.hasOwn(screenTracks, screenId) ? screenTracks[screenId]! : 'silence';
}

export function trackForMission(mission: Pick<MissionDef, 'modifiers' | 'part'>): TrackName {
  if (mission.modifiers.night || mission.modifiers.blizzard) return 'raat';
  return mission.part === 2 ? 'sarhad' : 'ladai';
}

export function fastForWorld(world: Pick<World, 'enemies'>, name: TrackName): boolean {
  return name === 'commander'
    && world.enemies.some(enemy => enemy.kind === 'boss' && enemy.hp > 0 && enemy.hp < enemy.maxHp / 3);
}

export function trackForWorld(world: World): TrackName {
  if (world.m.objective.kind === 'boss' && !bossShielded(world)
    && world.enemies.some(enemy => enemy.kind === 'boss' && enemy.hp > 0)) return 'commander';
  return trackForMission(world.m);
}

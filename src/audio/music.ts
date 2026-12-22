import recipes from '../../design/music.json' with { type: 'json' };
import { rndInt, rngNew, type Rng } from '../core/rng.ts';

type Track = Readonly<Omit<typeof recipes[number], 'notes'> & { notes: readonly number[] }>;

function recipe(name: string): Track {
  const row = recipes.find(track => track.name === name);
  if (!row) throw new Error(`Missing music recipe for ${name}`);
  return row;
}

export const TRACKS = {
  chowki: recipe('chowki'), ladai: recipe('ladai'), raat: recipe('raat'),
  sarhad: recipe('sarhad'), commander: recipe('commander'), jeet: recipe('jeet'),
} as const;

export type TrackName = keyof typeof TRACKS;

type Beat = { readonly beat: number; readonly length: number; readonly strength: number };
type PitchedKind = 'hold' | 'flute' | 'bass' | 'pluck' | 'high';
type NoiseKind = 'drum' | 'tick';
export type NoteEvent = Beat & (
  | { [Kind in PitchedKind]: { readonly kind: Kind; readonly hz: number } }[PitchedKind]
  | { [Kind in NoiseKind]: { readonly kind: Kind } }[NoiseKind]
);

export type MusicLoop = Readonly<{ name: TrackName; beats: number; once: boolean; events: readonly NoteEvent[] }>;

const LOOP_BEATS = 64;

function chowki(notes: readonly number[], rng: Rng): NoteEvent[] {
  const events: NoteEvent[] = [{ kind: 'hold', beat: 0, length: LOOP_BEATS, hz: notes[2]! / 2, strength: 0.72 }];
  for (let phrase = 0; phrase < LOOP_BEATS; phrase += 16) {
    const leadIn = rndInt(rng, 3);
    const count = 6 + rndInt(rng, 4);
    let degree = 1 + rndInt(rng, notes.length - 2);
    for (let i = 0; i < count; i++) {
      if (i === count - 1) degree = 2;
      events.push({
        kind: 'flute', beat: phrase + leadIn + i, length: i === count - 1 ? 1.15 : 0.78,
        hz: notes[degree]!, strength: i % 3 === 0 ? 0.94 : 0.71,
      });
      const step = rndInt(rng, 3) - 1;
      degree = Math.max(0, Math.min(notes.length - 1, degree + step));
    }
  }
  return events;
}

export function makeLoop(name: 'chowki', seed: number): MusicLoop {
  return { name, beats: LOOP_BEATS, once: false, events: chowki(TRACKS[name].notes, rngNew(seed)) };
}

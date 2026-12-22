import recipes from '../../design/music.json' with { type: 'json' };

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

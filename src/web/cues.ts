import { makeLoop, notesDue, playNote, TRACKS, type TrackName } from '../audio/music.ts';
import { playRecipe, RECIPES, SFX_NAMES } from '../audio/sfx.ts';

type Cue = { seconds: number; play(context: BaseAudioContext): void };
export const sampleRate = 48_000;
export const cues = new Map<string, Cue>();

for (const name of SFX_NAMES) {
  const recipe = RECIPES[name];
  cues.set(`sfx:${name}`, { seconds: recipe.secs, play: context => playRecipe(context, recipe) });
}

const seconds = 8;
for (const track of Object.keys(TRACKS) as TrackName[]) {
  cues.set(`music:${track}`, {
    seconds,
    play(context) {
      const secondsPerBeat = 60 / TRACKS[track].bpm;
      const endBeat = seconds / secondsPerBeat;
      for (const { note, beat } of notesDue(makeLoop(track, 1999), 0, endBeat)) {
        // Release sustained notes within the preview to avoid cutting a wave mid-cycle.
        const length = Math.min(note.length, endBeat - beat);
        playNote(context, context.destination, { ...note, length }, beat * secondsPerBeat, secondsPerBeat);
      }
    },
  });
}

import { installCapture } from '../platform/capture.ts';
import { cues, sampleRate } from './cues.ts';
import { scenes, type Frame } from './scenes.ts';

installCapture(canvas => {
  let draw: Frame | undefined;
  return {
    async hear(name: string) {
      const cue = cues.get(name);
      if (!cue) throw new Error(`Unknown cue "${name}"`);
      const context = new OfflineAudioContext(1, Math.ceil(cue.seconds * sampleRate), sampleRate);
      cue.play(context);
      const buffer = await context.startRendering();
      return Array.from(buffer.getChannelData(0), x => Math.round(32767 * Math.max(-1, Math.min(1, x))));
    },
    async open(name: string, seed: number) {
      const openScene = scenes.get(name);
      if (!openScene) throw new Error(`Unknown scene "${name}". Available: ${[...scenes.keys()].join(', ')}`);
      draw = await openScene(canvas, seed);
    },
    frame(tick: number) {
      if (!draw) throw new Error('Open a scene before drawing a frame');
      return draw(tick);
    },
  };
});

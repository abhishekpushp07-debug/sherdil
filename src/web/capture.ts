import { installCapture } from '../platform/capture.ts';
import { scenes, type Frame } from './scenes.ts';

installCapture(canvas => {
  let draw: Frame | undefined;
  return {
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

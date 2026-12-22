import type { Ctx } from './primitives.ts';
import { drawStill, STILL_KEYS, type StillKey } from './stills.ts';

export type StoryArt = { intro: HTMLImageElement; campaign: HTMLImageElement };

// Both atlases are three by two. Inset each cell so bilinear filtering near
// the edge of a picture cannot reveal part of the adjacent scene.
export function drawStoryPicture(c: Ctx, key: StillKey, art?: StoryArt): void {
  const index = STILL_KEYS.indexOf(key);
  const image = index < 6 ? art?.intro : art?.campaign;
  if (!image || (image.complete && !image.naturalWidth)) {
    drawStill(c, key);
    return;
  }
  if (!image.naturalWidth) return;
  const tile = index % 6;
  const w = image.naturalWidth / 3;
  const h = image.naturalHeight / 2;
  c.imageSmoothingQuality = 'high';
  c.drawImage(image, tile % 3 * w + 3, Math.floor(tile / 3) * h + 3, w - 6, h - 6, 0, 0, 640, 520);
}

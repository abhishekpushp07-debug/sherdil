import { VIEW } from '../core/data/arsenal.ts';

/** Scale and top-left position of the fitted game, in CSS pixels. */
export type View = { scale: number; x: number; y: number };

export function fit(width: number, height: number): View {
  if (!Number.isFinite(width) || !Number.isFinite(height) || width <= 0 || height <= 0) {
    return { scale: 0, x: 0, y: 0 };
  }
  const scale = Math.min(width / VIEW.w, height / VIEW.h);
  return { scale, x: (width - VIEW.w * scale) / 2, y: (height - VIEW.h * scale) / 2 };
}

export function ratio(devicePixelRatio?: number): number {
  if (devicePixelRatio === undefined || !Number.isFinite(devicePixelRatio) || devicePixelRatio <= 0) return 1;
  return Math.min(devicePixelRatio, 2);
}

function pixels(length: number, density: number): number {
  const count = Math.round(length * density);
  return Number.isSafeInteger(count) && count > 0 ? count : 0;
}

export function backing(width: number, height: number, devicePixelRatio?: number): View & { width: number; height: number } {
  const density = ratio(devicePixelRatio);
  const pixelWidth = pixels(width, density), pixelHeight = pixels(height, density);
  return { width: pixelWidth, height: pixelHeight, ...fit(pixelWidth, pixelHeight) };
}

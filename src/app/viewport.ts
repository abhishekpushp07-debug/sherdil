import { VIEW } from '../core/data/arsenal.ts';

/** Scale and top-left position of the fitted game, in CSS pixels. */
export type View = { scale: number; x: number; y: number };

export type Insets = { top: number; right: number; bottom: number; left: number };

function safeInset(value = 0): number {
  return Number.isFinite(value) ? Math.max(0, value) : 0;
}

export function fit(width: number, height: number, insets: Partial<Insets> = {}): View {
  const left = safeInset(insets.left), top = safeInset(insets.top);
  const safeWidth = width - left - safeInset(insets.right);
  const safeHeight = height - top - safeInset(insets.bottom);
  if (!Number.isFinite(safeWidth) || !Number.isFinite(safeHeight) || safeWidth <= 0 || safeHeight <= 0) {
    return { scale: 0, x: 0, y: 0 };
  }
  const scale = Math.min(safeWidth / VIEW.w, safeHeight / VIEW.h);
  return { scale, x: left + (safeWidth - VIEW.w * scale) / 2, y: top + (safeHeight - VIEW.h * scale) / 2 };
}

export function ratio(devicePixelRatio?: number): number {
  if (devicePixelRatio === undefined || !Number.isFinite(devicePixelRatio) || devicePixelRatio <= 0) return 1;
  return Math.min(devicePixelRatio, 2);
}

function pixels(length: number, density: number): number {
  const count = Math.round(length * density);
  return Number.isSafeInteger(count) && count > 0 ? count : 0;
}

export function backing(
  width: number, height: number, devicePixelRatio?: number, insets?: Partial<Insets>,
): View & { width: number; height: number } {
  const density = ratio(devicePixelRatio);
  const pixelWidth = pixels(width, density), pixelHeight = pixels(height, density);
  const pixelInsets = insets && {
    top: safeInset(insets.top) * density,
    right: safeInset(insets.right) * density,
    bottom: safeInset(insets.bottom) * density,
    left: safeInset(insets.left) * density,
  };
  return { width: pixelWidth, height: pixelHeight, ...fit(pixelWidth, pixelHeight, pixelInsets) };
}

/** Map a CSS pointer position. Captured drags may extend outside the picture. */
export function toLogical(view: View, x: number, y: number): { x: number; y: number } | null {
  if (!Number.isFinite(view.scale) || view.scale <= 0) return null;
  const logicalX = (x - view.x) / view.scale;
  const logicalY = (y - view.y) / view.scale;
  return Number.isFinite(logicalX) && Number.isFinite(logicalY) ? { x: logicalX, y: logicalY } : null;
}

export function isLandscape(width: number, height: number, touch: boolean): boolean {
  return touch && Number.isFinite(width) && Number.isFinite(height) && height > 0 && width > height;
}

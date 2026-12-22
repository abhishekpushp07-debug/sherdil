import { fitText } from '../src/app/fitText.ts';

export function overflows(
  measure: Parameters<typeof fitText>[0], text: string, { w, h }: { readonly w: number; readonly h: number }, size: number,
): boolean {
  if (!text) return false;
  if (!Number.isFinite(w) || !Number.isFinite(h) || !Number.isFinite(size) || w <= 0 || h <= 0 || size <= 0) return true;
  const lineHeight = 1.3;
  const fitted = fitText(measure, text, w, Math.min(size, h / lineHeight));
  return fitted.lines.length * fitted.size * lineHeight > h + 1e-8
    || fitted.lines.some(line => !(measure(line, fitted.size) <= w));
}

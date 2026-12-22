import type { Input } from './types.ts';

/** Preserve the stick's direction while snapping to sixteenths for replay. */
export function stick(mx: number, my: number): Pick<Input, 'mx' | 'my'> {
  if (!Number.isFinite(mx) || !Number.isFinite(my)) return { mx: 0, my: 0 };
  let length = Math.hypot(mx, my);
  if (length === Infinity) {
    const largest = Math.max(Math.abs(mx), Math.abs(my));
    mx /= largest;
    my /= largest;
    length = Math.hypot(mx, my);
  }
  const scale = Math.max(1, length);
  return {
    mx: Math.round((mx / scale) * 16) / 16 || 0,
    my: Math.round((my / scale) * 16) / 16 || 0,
  };
}

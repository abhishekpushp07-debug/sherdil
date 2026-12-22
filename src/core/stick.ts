import type { Input } from './types.ts';

/** Preserve the stick's direction while snapping to sixteenths for replay. */
export function stick(mx: number, my: number): Pick<Input, 'mx' | 'my'> {
  if (!Number.isFinite(mx) || !Number.isFinite(my)) return { mx: 0, my: 0 };
  let length = Math.sqrt(mx * mx + my * my);
  if (length === Infinity) {
    const largest = Math.max(Math.abs(mx), Math.abs(my));
    mx /= largest;
    my /= largest;
    length = Math.sqrt(mx * mx + my * my);
  }
  const scale = Math.max(1, length);
  let x = Math.round((mx / scale) * 16);
  let y = Math.round((my / scale) * 16);
  // Sixteen rim pairs would change if a replay sent them back through this filter.
  // Settle those pairs once here, so the recorder and player agree on the tick.
  if (x * x + y * y > 256) {
    const edge = Math.sqrt(x * x + y * y);
    x = Math.round((x / edge) * 16);
    y = Math.round((y / edge) * 16);
  }
  return { mx: x / 16 || 0, my: y / 16 || 0 };
}

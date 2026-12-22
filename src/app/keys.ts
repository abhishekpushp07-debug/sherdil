export function keyVector(held: ReadonlySet<string>): { x: number; y: number } {
  let left = false, right = false, up = false, down = false;
  for (const key of held) {
    switch (key.toLowerCase()) {
      case 'arrowleft': case 'a': left = true; break;
      case 'arrowright': case 'd': right = true; break;
      case 'arrowup': case 'w': up = true; break;
      case 'arrowdown': case 's': down = true; break;
    }
  }
  const x = Number(right) - Number(left);
  const y = Number(down) - Number(up);
  const scale = x !== 0 && y !== 0 ? Math.SQRT1_2 : 1;
  return { x: x * scale, y: y * scale };
}

export function clearKeys(): Set<string> {
  return new Set();
}

export function padVector(axes: readonly number[]): { x: number; y: number } {
  const horizontal = axes[0] ?? 0, vertical = axes[1] ?? 0;
  if (!Number.isFinite(horizontal) || !Number.isFinite(vertical)) return { x: 0, y: 0 };

  // Rescale unusual inputs proportionally before measuring the magnitude.
  const peak = Math.max(1, Math.abs(horizontal), Math.abs(vertical));
  const x = horizontal / peak, y = vertical / peak;
  const magnitude = Math.hypot(x, y);
  if (magnitude <= 0.2) return { x: 0, y: 0 };
  const divisor = Math.max(1, magnitude);
  return { x: x / divisor || 0, y: y / divisor || 0 };
}

type MoveVector = { x: number; y: number };

export function moveFrom(touch: MoveVector | null, keys: MoveVector, pad: MoveVector): MoveVector {
  if (touch !== null) return touch;
  if (keys.x !== 0 || keys.y !== 0) return keys;
  return pad;
}

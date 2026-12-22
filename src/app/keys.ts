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

// Integer hashing keeps the landscape independent of both the gameplay RNG and the camera.
export function hash(x: number, z: number): number {
  let n = Math.imul(x, 374761393) + Math.imul(z, 668265263);
  n = Math.imul(n ^ (n >>> 13), 1274126177);
  return ((n ^ (n >>> 16)) >>> 0) / 4294967296;
}

export function smooth(x: number): number {
  const a = Math.max(0, Math.min(x, 1));
  return a * a * (3 - 2 * a);
}

export function noise(x: number, z: number, mask = -1): number {
  const i = Math.floor(x), j = Math.floor(z);
  const a = smooth(x - i), b = smooth(z - j);
  const x0 = i & mask, x1 = (i + 1) & mask;
  const z0 = j & mask, z1 = (j + 1) & mask;
  return (hash(x0, z0) * (1 - a) + hash(x1, z0) * a) * (1 - b)
    + (hash(x0, z1) * (1 - a) + hash(x1, z1) * a) * b;
}

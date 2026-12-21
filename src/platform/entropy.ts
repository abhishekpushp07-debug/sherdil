type Fill = (words: Uint32Array<ArrayBuffer>) => void;

export function installSalt(fill: Fill = (words) => globalThis.crypto.getRandomValues(words)): number {
  const words = new Uint32Array(1);
  fill(words);
  return words[0]!;
}

export function seedFor(mission: number, attempt: number, salt: number): number {
  // One byte for the mission ID leaves 24 bits for the attempt number.
  let mixed = (Math.imul(attempt, 256) + mission) ^ salt;
  mixed = Math.imul(mixed ^ (mixed >>> 16), 0x85ebca6b);
  mixed = Math.imul(mixed ^ (mixed >>> 13), 0xc2b2ae35);
  return (mixed ^ (mixed >>> 16)) >>> 0;
}

const IST_OFFSET_MS = (5 * 60 + 30) * 60_000;

export function todayIst(ms: number): string {
  const shifted = new Date(ms + IST_OFFSET_MS);
  const year = String(shifted.getUTCFullYear()).padStart(4, '0');
  const month = String(shifted.getUTCMonth() + 1).padStart(2, '0');
  const day = String(shifted.getUTCDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

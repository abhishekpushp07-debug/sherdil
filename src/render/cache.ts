const GROUND_CELL = 256;

export function groundKey(camX: number, camY: number, scale: number, missionId: number): string {
  return `${missionId}:${scale}:${Math.floor(camX / GROUND_CELL)}:${Math.floor(camY / GROUND_CELL)}`;
}

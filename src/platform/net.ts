import type { Save } from '../app/save.ts';

export type NetResult<T> =
  | { kind: 'ok'; data: T }
  | { kind: 'offline' }
  | { kind: 'refused'; reason: string };

export type Board = 'time' | 'kills' | 'endless' | 'endless_week' | 'stars';
export type ScoreRow = { place: number; name: string; value: number };
export type CloudSave = { version: number; data: Save };

export type Net = {
  /** A stale save returns ok with the negative server version and leaves the save unchanged. */
  savePut(version: number, data: Save): Promise<NetResult<number>>;
  loadSave(): Promise<NetResult<CloudSave | null>>;
  submitScore(board: Board, mission: number, value: number): Promise<NetResult<boolean>>;
  topScores(board: Board, mission: number, week?: string, limit?: number): Promise<NetResult<ScoreRow[]>>;
  claimDaily(): Promise<NetResult<number>>;
};

const offlineAnswer = async (): Promise<NetResult<never>> => ({ kind: 'offline' });

export const offlineNet: Net = {
  savePut: offlineAnswer,
  loadSave: offlineAnswer,
  submitScore: offlineAnswer,
  topScores: offlineAnswer,
  claimDaily: offlineAnswer,
};

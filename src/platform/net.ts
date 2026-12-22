import type { Save } from '../app/save.ts';

export type NetResult<T> =
  | { kind: 'ok'; data: T }
  | { kind: 'offline' }
  | { kind: 'refused'; reason: string };

export type Board = 'time' | 'kills' | 'endless' | 'endless_week' | 'stars';
export type ScoreRow = { place: number; name: string; value: number };
export type CloudSave = { version: number; data: Save };

export type DailyNetResult = { kind: 'paid'; coins: number } | { kind: 'already' } | { kind: 'offline' };

export type Net = {
  /** A stale save returns ok with the negative server version and leaves the save unchanged. */
  savePut(version: number, data: Save): Promise<NetResult<number>>;
  loadSave(): Promise<NetResult<CloudSave | null>>;
  submitScore(board: Board, mission: number, value: number): Promise<NetResult<boolean>>;
  topScores(board: Board, mission: number, week?: string, limit?: number): Promise<NetResult<ScoreRow[]>>;
  claimDaily(): Promise<DailyNetResult>;
};

const offlineAnswer = async (): Promise<{ kind: 'offline' }> => ({ kind: 'offline' });

export const offlineNet: Net = {
  savePut: offlineAnswer,
  loadSave: offlineAnswer,
  submitScore: offlineAnswer,
  topScores: offlineAnswer,
  claimDaily: offlineAnswer,
};

type ScriptedAnswers = { readonly [Name in keyof Net]?: Awaited<ReturnType<Net[Name]>> };
type NetCall = {
  [Name in keyof Net]: { name: Name; args: Parameters<Net[Name]> };
}[keyof Net];

export function scriptedNet(answers: ScriptedAnswers = {}): Net & { readonly calls: readonly NetCall[] } {
  const calls: NetCall[] = [];

  async function record<T>(call: NetCall, reply?: T): Promise<T | { kind: 'offline' }> {
    calls.push(call);
    return reply ?? offlineAnswer();
  }

  return {
    calls,
    savePut: (...args) => record({ name: 'savePut', args }, answers.savePut),
    loadSave: (...args) => record({ name: 'loadSave', args }, answers.loadSave),
    submitScore: (...args) => record({ name: 'submitScore', args }, answers.submitScore),
    topScores: (...args) => record({ name: 'topScores', args }, answers.topScores),
    claimDaily: (...args) => record({ name: 'claimDaily', args }, answers.claimDaily),
  };
}

import { clockText, numberText } from './format.ts';
import type { Save } from './save.ts';

export function lobbyView(save: Pick<Save, 'endlessBest'>, rank: number | null) {
  return {
    bestTime: Number.isFinite(save.endlessBest) && save.endlessBest > 0 ? clockText(save.endlessBest) : '–',
    rank: rank !== null && Number.isSafeInteger(rank) && rank > 0 ? numberText(rank) : '–',
  };
}

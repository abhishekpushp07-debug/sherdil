import { loadoutFor } from '../core/data/missions.ts';
import type { Loadout } from '../core/types.ts';
import { totalStars, wonIds } from './progress.ts';
import type { Save } from './save.ts';

type Progress = Pick<Save, 'stars'>;

export function equipmentFor(save: Progress): Loadout {
  return loadoutFor(wonIds(save), totalStars(save));
}

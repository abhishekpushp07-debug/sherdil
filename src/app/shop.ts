import type { SoldierLook } from '../render/draw.ts';
import { uniformLook } from './home.ts';
import type { Save } from './save.ts';

// Resolve a worn uniform, sharing the home portrait's fallback.
export function uniformColors(save: Pick<Save, 'wearing'>): SoldierLook {
  return uniformLook(save.wearing.uniform);
}

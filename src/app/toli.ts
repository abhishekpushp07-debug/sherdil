import { MAX_SAATHI_LEVEL, SAATHI_ORDER } from '../core/data/arsenal.ts';
import type { MissionDef, Saathi, Status } from '../core/types.ts';

type Members = readonly Pick<Saathi, 'kind'>[];
type ToliMedal = 'poori_toli' | 'toli_5';

export function toliNow(world: { readonly saathi: Members; readonly saathiLevel: number }): ToliMedal[] {
  const earned: ToliMedal[] = [];
  if (SAATHI_ORDER.every((kind) => world.saathi.some((member) => member.kind === kind))) earned.push('poori_toli');
  if (world.saathi.length > 0 && world.saathiLevel === MAX_SAATHI_LEVEL) earned.push('toli_5');
  return earned;
}

export function toliOnWin(world: {
  readonly m: Pick<MissionDef, 'id'>;
  readonly status: Status;
  readonly saathi: Members;
}): 'akela'[] {
  const { m: { id }, status, saathi } = world;
  return status === 'won' && Number.isInteger(id) && id >= 5 && id <= 20 && saathi.length === 0 ? ['akela'] : [];
}

import { COVER_KINDS, type CoverKind } from './data/index.ts';
import type { Cover, Shape } from './types.ts';

export function makeCover(kind: CoverKind, shape: Shape, id: number): Cover {
  if (!Object.hasOwn(COVER_KINDS, kind)) throw new Error(`Unknown cover kind ${kind}`);
  return { id, kind, ...COVER_KINDS[kind], shape: { ...shape } };
}

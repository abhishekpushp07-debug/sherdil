import { COVER_KINDS, MATERIAL_CLASS, MAX_PEN_CLASS, type CoverKind, type CoverMaterial } from './data/index.ts';
import type { Cover, Shape } from './types.ts';

export function makeCover(kind: CoverKind, shape: Shape, id: number): Cover {
  if (!Object.hasOwn(COVER_KINDS, kind)) throw new Error(`Unknown cover kind ${kind}`);
  return { id, kind, ...COVER_KINDS[kind], shape: { ...shape } };
}

export function penetrates(material: CoverMaterial, pen: number): boolean {
  return Number.isInteger(pen) && pen <= MAX_PEN_CLASS && pen >= MATERIAL_CLASS[material];
}

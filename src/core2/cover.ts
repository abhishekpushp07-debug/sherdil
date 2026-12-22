import { COVER_KINDS, MATERIAL_CLASS, MAX_PEN_CLASS, type CoverKind, type CoverMaterial } from './data/index.ts';
import type { Cover, Shape, World2 } from './types.ts';

export function makeCover(kind: CoverKind, shape: Shape, id: number): Cover {
  if (!Object.hasOwn(COVER_KINDS, kind)) throw new Error(`Unknown cover kind ${kind}`);
  return { id, kind, ...COVER_KINDS[kind], shape: { ...shape } };
}

export function penetrates(material: CoverMaterial, pen: number): boolean {
  return Number.isInteger(pen) && pen <= MAX_PEN_CLASS && pen >= MATERIAL_CLASS[material];
}

export function damageCover({ cover, events }: World2, id: Cover['id'], amount: number): void {
  if (!Number.isFinite(amount) || amount <= 0) return;
  const index = cover.findIndex((piece) => piece.id === id);
  const piece = cover[index];
  if (!piece || COVER_KINDS[piece.kind].hp === 0) return;

  piece.hp = Math.max(0, piece.hp - amount);
  if (piece.hp === 0) {
    cover.splice(index, 1);
    events.push({ type: 'cover_broken', id });
  }
}

import { COVER_CELL_SIZE, COVER_KINDS, MATERIAL_CLASS, MAX_PEN_CLASS, type CoverKind, type CoverMaterial } from './data/index.ts';
import type { Cover, Shape, Vec2, World2 } from './types.ts';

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
    grids.delete(cover);
    events.push({ type: 'cover_broken', id });
  }
}

type Entry = { piece: Cover; seen: number };
const cell = (metres: number) => Math.floor(metres / COVER_CELL_SIZE);
const grids = new WeakMap<Cover[], ReturnType<typeof buildGrid>>();

// Shapes are static. Replace the cover array when moving or swapping pieces.
function buildGrid(cover: Cover[]) {
  const columns = new Map<number, Map<number, Entry[]>>();
  for (const piece of cover) {
    const entry = { piece, seen: 0 };
    const { shape } = piece;
    const r = shape.kind === 'circle' ? shape.r : 0;
    const right = cell(shape.x + (shape.kind === 'box' ? shape.w : r));
    const bottom = cell(shape.y + (shape.kind === 'box' ? shape.h : r));
    for (let x = cell(shape.x - r); x <= right; x++) {
      let column = columns.get(x);
      if (!column) {
        column = new Map<number, Entry[]>();
        columns.set(x, column);
      }
      for (let y = cell(shape.y - r); y <= bottom; y++) {
        const bucket = column.get(y);
        if (bucket) bucket.push(entry);
        else column.set(y, [entry]);
      }
    }
  }
  const matches: Cover[] = [];
  return { columns, count: cover.length, matches, query: 0 };
}

/** Scratch candidates for one ray, consumed before the next query on this array. */
export function coverAlong(cover: Cover[], from: Vec2, to: Vec2): readonly Cover[] {
  if (!cover.length) {
    grids.delete(cover);
    return cover;
  }
  let grid = grids.get(cover);
  if (!grid || grid.count !== cover.length) {
    grid = buildGrid(cover);
    grids.set(cover, grid);
  }
  const query = ++grid.query;
  const { columns, matches } = grid;
  matches.length = 0;
  const a = from.x <= to.x ? from : to;
  const b = a === from ? to : from;
  const last = cell(b.x);
  let row = cell(a.y);
  for (let x = cell(a.x); x <= last; x++) {
    // Both columns include the shared endpoint, even at an exact corner.
    const end = x === last ? cell(b.y)
      : cell(a.y + ((x + 1) * COVER_CELL_SIZE - a.x) * (b.y - a.y) / (b.x - a.x));
    const column = columns.get(x);
    if (column) {
      for (let y = Math.min(row, end); y <= Math.max(row, end); y++) {
        const bucket = column.get(y);
        if (!bucket) continue;
        for (const entry of bucket) {
          if (entry.seen === query) continue;
          entry.seen = query;
          matches.push(entry.piece);
        }
      }
    }
    row = end;
  }
  return matches;
}

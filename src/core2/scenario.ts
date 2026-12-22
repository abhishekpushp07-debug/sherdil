import type { Cover, Foe, Item, Shape, Vec2, World2 } from './types.ts';

type Routine = { k: 'stand' } | { k: 'patrol'; points: Vec2[] };
type ScenarioFoe = Pick<Foe, 'id' | 'kind' | 'pos'> & { routine: Routine };

export type Scenario2 = {
  id: string;
  size: World2['size'];
  soldier: Vec2;
  cover: Cover[];
  items: Item[];
  foes: ScenarioFoe[];
  objectives: { k: 'reach'; pos: Vec2; r: number }[];
};

function onMap({ x, y }: Vec2, { w, h }: Scenario2['size']): boolean {
  return x >= 0 && y >= 0 && x <= w && y <= h;
}

function positiveFinite(value: number): boolean {
  return Number.isFinite(value) && value > 0;
}

// x and y locate the top-left corner of a box or the centre of a circle.
function coverProblem({ id, shape }: Cover, size: Scenario2['size']): string | undefined {
  const { x, y } = shape;
  const dimensions = shape.kind === 'circle' ? [shape.r] : [shape.w, shape.h];
  if (!dimensions.every(positiveFinite)) {
    return `Cover ${id} has invalid dimensions`;
  }
  const first = shape.kind === 'circle' ? { x: x - shape.r, y: y - shape.r } : { x, y };
  const last = shape.kind === 'circle' ? { x: x + shape.r, y: y + shape.r } : { x: x + shape.w, y: y + shape.h };
  if (!onMap(first, size) || !onMap(last, size)) return `Cover ${id} is outside the map`;
  return undefined;
}

export function shapeContains(shape: Shape, point: Vec2): boolean {
  const dx = point.x - shape.x;
  const dy = point.y - shape.y;
  if (shape.kind === 'circle') return dx * dx + dy * dy <= shape.r * shape.r;
  return dx >= 0 && dy >= 0 && dx <= shape.w && dy <= shape.h;
}

export function checkScenario(s: Scenario2): string[] {
  if (!positiveFinite(s.size.w) || !positiveFinite(s.size.h)) return ['Map has invalid dimensions'];

  const problems: string[] = [];
  const ids = new Set<number>();
  for (const { id } of [...s.cover, ...s.items, ...s.foes]) {
    if (ids.has(id)) problems.push(`Duplicate id ${id}`);
    ids.add(id);
  }

  const soldierOnMap = onMap(s.soldier, s.size);
  if (!soldierOnMap) problems.push('Soldier starts outside the map');
  let startCover: Cover | undefined;
  for (const cover of s.cover) {
    const problem = coverProblem(cover, s.size);
    if (problem) problems.push(problem);
    else if (soldierOnMap && !startCover && shapeContains(cover.shape, s.soldier)) startCover = cover;
  }
  for (const item of s.items) {
    if (!onMap(item.pos, s.size)) problems.push(`Item ${item.id} is outside the map`);
  }
  for (const foe of s.foes) {
    if (!onMap(foe.pos, s.size)) problems.push(`Foe ${foe.id} is outside the map`);
  }
  if (startCover) problems.push(`Soldier starts inside cover ${startCover.id}`);

  return problems;
}

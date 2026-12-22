import screenData from '../../design/screens.json' with { type: 'json' };
import { VIEW } from '../core/data/arsenal.ts';

export type Box = {
  readonly x: number;
  readonly y: number;
  readonly w: number;
  readonly h: number;
};

export type Element = Box & { readonly content: string } & (
  | { readonly kind: 'panel' }
  | { readonly kind: 'button' }
  | { readonly kind: 'text' }
  | { readonly kind: 'bar' }
  | { readonly kind: 'icon' }
  | { readonly kind: 'list' }
);

export type ScreenDef = {
  readonly id: string;
  readonly title: string;
  readonly how: string;
  readonly elements: readonly Element[];
};

type ScreenLoad =
  | { kind: 'ok'; screens: readonly ScreenDef[] }
  | { kind: 'error'; message: string };

function object(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function elementKind(kind: unknown): kind is Element['kind'] {
  return kind === 'panel' || kind === 'button' || kind === 'text' || kind === 'bar' || kind === 'icon' || kind === 'list';
}

function finite(value: unknown): value is number {
  return typeof value === 'number' && Number.isFinite(value);
}

function invalid(message: string): ScreenLoad {
  return { kind: 'error', message };
}

export function loadScreens(data: unknown): ScreenLoad {
  if (!Array.isArray(data)) return invalid('screens must be an array');
  const definitions: readonly unknown[] = data;
  const screens: ScreenDef[] = [];
  const ids = new Set<string>();
  for (const [index, value] of definitions.entries()) {
    const entry = `screen[${index}]`;
    if (!object(value)) return invalid(`${entry}: expected a screen definition`);
    const { id, title, how } = value;
    if (typeof id !== 'string' || id.trim() === '') return invalid(`${entry}: id must be non-empty text`);
    const name = `${entry} "${id}"`;
    if (ids.has(id)) return invalid(`${name}: duplicate id`);
    if (typeof title !== 'string') return invalid(`${name}: title must be text`);
    if (typeof how !== 'string') return invalid(`${name}: how must be text`);
    if (!Array.isArray(value.elements)) return invalid(`${name}: elements must be an array`);

    const rawElements: readonly unknown[] = value.elements;
    const elements: Element[] = [];
    for (const [item, element] of rawElements.entries()) {
      const where = `${name} element[${item}]`;
      if (!object(element)) return invalid(`${where}: expected an element definition`);
      const { kind, content, x, y, w, h } = element;
      if (!elementKind(kind)) return invalid(`${where}: unknown kind${typeof kind === 'string' ? ` "${kind}"` : ''}`);
      if (typeof content !== 'string') return invalid(`${where}: content must be text`);
      if (!finite(x) || !finite(y) || !finite(w) || !finite(h)) return invalid(`${where}: x, y, w and h must be finite numbers`);
      if (x < 0 || y < 0 || w <= 0 || h <= 0 || x + w > VIEW.w || y + h > VIEW.h) {
        return invalid(`${where}: the box must have positive size and fit inside ${VIEW.w} by ${VIEW.h}`);
      }
      elements.push({ kind, content, x, y, w, h });
    }
    ids.add(id);
    screens.push({ id, title, how, elements });
  }
  return { kind: 'ok', screens };
}

const shipped = loadScreens(screenData);
if (shipped.kind === 'error') throw new Error(`design/screens.json: ${shipped.message}`);
export const SCREENS = shipped.screens;

function touchable(element: Element): boolean {
  return element.kind === 'button' || element.kind === 'list';
}

export function hitTest(screen: ScreenDef, x: number, y: number): string | null {
  for (let i = screen.elements.length - 1; i >= 0; i--) {
    const element = screen.elements[i];
    if (!element || !touchable(element)) continue;
    if (x >= element.x && x <= element.x + element.w && y >= element.y && y <= element.y + element.h) return element.content;
  }
  return null;
}

export function pressScale(elapsedMs: number): number {
  const duration = 80;
  const dip = 20;
  if (!Number.isFinite(elapsedMs) || elapsedMs <= 0 || elapsedMs >= duration) return 1;
  const depth = elapsedMs <= dip ? elapsedMs / dip : (duration - elapsedMs) / (duration - dip);
  return 1 - 0.04 * Math.sin(depth * Math.PI / 2) ** 2;
}

export function focusOrder(screen: ScreenDef): string[] {
  return screen.elements.filter(touchable).sort((a, b) => a.y - b.y || a.x - b.x).map(element => element.content);
}

export function backTarget(screen: ScreenDef): 'menu.back' | null {
  return screen.elements.some(element => element.kind === 'button' && element.content === 'menu.back') ? 'menu.back' : null;
}

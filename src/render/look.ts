import shop from '../../design/shop.json' with { type: 'json' };

const helmets = ['standard', 'net', 'snowcover', 'goggles', 'stripe', 'gold'] as const;
export type HelmetId = typeof helmets[number];

export type Look = Readonly<{
  body: string;
  dark: string;
  gun: string;
  helmet: HelmetId;
  patch: boolean;
}>;

export const DEFAULT_LOOK: Look = Object.freeze({
  body: '#4F6B3A',
  dark: '#34482A',
  gun: '#22262B',
  helmet: helmets[0],
  patch: false,
});

export function uniformColours(id: string): Pick<Look, 'body' | 'dark' | 'patch'> {
  const row = shop.uniforms.find(uniform => uniform.id === id);
  return row ? { body: `#${row.body}`, dark: `#${row.dark}`, patch: row.id === 'patch' }
    : { body: DEFAULT_LOOK.body, dark: DEFAULT_LOOK.dark, patch: false };
}

export function gunColour(id: string): string {
  const row = shop.guns.find(gun => gun.id === id);
  return row ? `#${row.colour}` : DEFAULT_LOOK.gun;
}

export function lookFor(wearing: Readonly<{ uniform: string; gun: string; helmet: string }>): Look {
  return {
    ...uniformColours(wearing.uniform),
    gun: gunColour(wearing.gun),
    helmet: helmets.find(id => id === wearing.helmet) ?? DEFAULT_LOOK.helmet,
  };
}

export function patchRect(x: number, y: number, face: number): { x: number; y: number; w: number; h: number } {
  const cos = Math.cos(face), sin = Math.sin(face);
  const cx = x + 3 * cos + 9 * sin;
  const cy = y + 3 * sin - 9 * cos;
  return { x: cx - 3.5, y: cy - 2.5, w: 7, h: 5 };
}

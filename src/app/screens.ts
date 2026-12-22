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

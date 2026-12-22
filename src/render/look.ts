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

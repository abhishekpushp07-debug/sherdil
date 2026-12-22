export const DT2 = 1 / 30;
export const SOLDIER_RADIUS = 0.35;

export const PLAYER2 = {
  hp: 100,
  walk: 2.2,
  run: 4.2,
  sprint: 6.0,
  crouch: 1.3,
  prone: 0.6,
  stamina: 100,
  sprint_cost: 12,
  roll_cost: 35,
  refill: 14,
  roll: [3.5, 0.5, 0.7],
  swap: [0.4, 0.9],
} as const;

export const FOE_HP = {
  pehredar: 80,
  bandookchi: 100,
  dhaava: 90,
  golabaaz: 100,
  machinegun: 130,
  nishanchi: 80,
  dhaalwala: 120,
  radiowala: 90,
  topwala: 90,
  dronewala: 80,
  sardar: 110,
  bhaari: 420,
} as const;

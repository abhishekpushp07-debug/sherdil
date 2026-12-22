import type { Rng } from '../core/rng.ts';
import type { Cal, CoverHeight, CoverKind, CoverMaterial } from './data/index.ts';
import type { FireMode2, WeaponId2 } from './data/weapons.ts';
import type { ReloadStage } from './reload.ts';

/** Metres on the map, with x east and y south. Facing is in radians from east. */
export type Vec2 = { x: number; y: number };
export type Shape =
  | { kind: 'circle'; x: number; y: number; r: number }
  | { kind: 'box'; x: number; y: number; w: number; h: number };

export type Stance = 'stand' | 'crouch' | 'prone';
type Actor = {
  id: number;
  pos: Vec2;
  facing: number;
  stance: Stance;
  hp: number;
  /** Movement in metres per second, when supplied by the actor's movement system. */
  vel?: Vec2;
};
export type Gun2 = {
  id: WeaponId2;
  mode: FireMode2;
  bloom: number;
  cooldown: number;
  mag?: number;
  bloomIdleTicks?: number;
  burstShots?: number;
  shotsFired?: number;
};

export type Slot2 = 'long0' | 'long1' | 'side' | 'khukri';
export type Stowed2 = Record<Exclude<Slot2, 'khukri'>, Gun2 | null> & { khukri: null };

export type Soldier = Actor & {
  gait?: 'still' | 'walk' | 'run' | 'sprint';
  stamina?: number;
  tiredPending?: boolean;
  lockTicks?: number;
  action?: 'none' | 'roll' | 'climb'
    | { k: 'swap'; to: Slot2; ticksLeft: number }
    | { k: 'reload'; stage: ReloadStage; ticksLeft: number };
  load?: number;
  heavy?: boolean;
  lastFullTick?: number | null;
  tapArmed?: boolean;
  change?: { to: Stance; ticksLeft: number } | null;
  stepDistance?: number;
  coverBumped?: boolean;
  tapped?: { id: Foe['id']; hiddenTicks: number } | null;
  lastAimTap?: Input2['tap'];
  dropHeld?: true;
  lastTake?: Item['id'];
  ammo?: Record<Cal, number>;
  gun?: Gun2 | null;
  hand?: Slot2;
  stowed?: Stowed2;
  aim?: {
    target: Foe['id'] | null;
    settle: number;
    settleTarget?: Foe['id'];
    settleWeapon?: WeaponId2;
    settleTick?: number;
  };
};
export type Foe = Actor & {
  kind: string;
  posture: 'open' | 'peek' | 'shield';
  aiming: boolean;
  surrendered: boolean;
  routine?: { k: 'stand' } | { k: 'patrol'; points: Vec2[] };
};
export type Civilian = { id: number; pos: Vec2 };
export type Item = { id: number; itemId: string; pos: Vec2; count: number; gun?: Gun2 };

export type Cover = {
  id: number;
  kind: CoverKind;
  height: CoverHeight;
  material: CoverMaterial;
  hp: number;
  shape: Shape;
};
export type Zone = { shape: Shape; surface: 'ground' | 'snow' | 'wood' | 'grass'; ground: number };
export type Weather2 = 'clear' | 'dusk' | 'night' | 'fog' | 'blizzard' | 'storm';
export type Light2 = { pos: Vec2 };

export type Input2 = {
  mx: number; my: number;
  sprint: boolean;
  stance: Stance | null;
  holdFire: boolean;
  tap: Foe['id'] | null;
  mode?: FireMode2 | null;
  swap?: Slot2 | null;
  reload?: boolean;
  drop?: boolean;
  take?: Item['id'] | null;
};
export type Event2 =
  | { type: 'stance'; from: Stance; to: Stance }
  | { type: 'shot'; weapon: WeaponId2; from: Vec2; to: Vec2; target: Foe['id'] }
  | { type: 'dry'; weapon: WeaponId2 }
  | { type: 'low_mag'; weapon: WeaponId2; left: number }
  | { type: 'reload_start'; weapon: WeaponId2 }
  | { type: 'reload_mid'; weapon: WeaponId2 }
  | { type: 'reload_done'; weapon: WeaponId2 }
  | { type: 'reload_cancel'; weapon: WeaponId2 }
  | { type: 'noise'; pos: Vec2; radius: number }
  | { type: 'impact'; pos: Vec2; material: CoverMaterial | 'ground' }
  | { type: 'hit'; weapon: WeaponId2; target: Foe['id']; at: Vec2; damage: number }
  | { type: 'miss'; weapon: WeaponId2; target: Foe['id']; at: Vec2 }
  | { type: 'kill'; weapon: WeaponId2; target: Foe['id']; at: Vec2 }
  | { type: 'tired' }
  | { type: 'step'; pos: Vec2; surface: Zone['surface']; radius: number }
  | { type: 'cover_broken'; id: Cover['id'] }
  | { type: 'end'; won: boolean }
  | { type: 'lost' };

export type Difficulty2 = 'rangroot' | 'jawan' | 'commando' | 'sherdil';

export type World2 = {
  tick: number;
  seed: number;
  rng: Rng;
  difficulty: Difficulty2;
  settings: { autoReload: boolean; autoSidearm: boolean };
  nextId: number;
  scenarioId?: string;
  size: { w: number; h: number };
  soldier: Soldier;
  foes: Foe[];
  visible: number[];
  civilians: Civilian[];
  items: Item[];
  cover: Cover[];
  zones: Zone[];
  weather: Weather2;
  lights: Light2[];
  objectives?: { k: 'reach'; pos: Vec2; r: number }[];
  events: Event2[];
  status: 'playing' | 'won' | 'lost';
};

// Every shape the game uses. No classes, no enums: plain data and unions.
import type { Rng } from './rng.ts';

/** A two-dimensional point or vector in screen or world pixel space, where y grows downward. */
export type Vec = { x: number; y: number };
/** An axis-aligned rectangle measured in pixels from its top-left corner. */
export type Rect = { x: number; y: number; w: number; h: number };

/** A key for a weapon definition or an equipped weapon's level. */
export type WeaponId = 'insas' | 'lmg' | 'sniper' | 'grenade' | 'mortar' | 'bofors' | 'bayonet';
/** A key for a passive upgrade definition or its current level. */
export type PassiveId = 'jacket' | 'helmet' | 'dawai';
/** The role of a Saathi companion. */
export type SaathiKind = 'rifle' | 'marksman' | 'gunner' | 'medic';
/** The enemy kind used to look up its definition. */
export type EnemyKind = 'sipahi' | 'tez' | 'bhaari' | 'bunker' | 'sniper' | 'top' | 'drone' | 'boss';
/** The terrain obstacle kind used by collision, movement, and drawing. */
export type ObstacleKind = 'rock' | 'sandbag' | 'post' | 'truck' | 'wire' | 'ice';
/** The kind of Josh, supply, or power pickup. */
export type PickupKind = 'josh' | 'dawai' | 'goli' | 'hawai' | 'roshni' | 'gussa' | 'tiranga';
/** The firing behavior selected by a weapon definition. */
export type Pattern = 'aimed' | 'radial' | 'rail' | 'lob' | 'sky' | 'barrage' | 'orbit';
/** The map edge or surrounding ring used to place a spawn. */
export type SpawnSide = 'ring' | 'north' | 'south' | 'east' | 'west';
/** The source of a blast recorded by the simulation. */
export type BlastTag = 'grenade' | 'mortar' | 'bofors' | 'shell' | 'hawai' | 'drone';

// ---- static data ----
/** Number of shots or orbiting blades at one weapon level. */
export type Count = 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 | 11 | 12 | 13 | 14;
/** Piercing allowance for a projectile. The rail weapon uses 99. */
export type Pierce = 0 | 1 | 2 | 3 | 99;
/** Weapon stats at one level, with cooldown in seconds and area in pixels. */
export type WeaponLevel = {
  readonly damage: number; readonly cooldown: number; readonly count: Count;
  readonly area: number; readonly pierce: Pierce;
};
/** A weapon's behavior and levels, with fuse in seconds and speed in pixels per second or radians per second for orbit. */
export type WeaponDef = {
  readonly id: WeaponId; readonly name: string; readonly pattern: Pattern;
  readonly range: number; readonly speed: number; readonly fuse: number;
  readonly levels: readonly WeaponLevel[];
};
/** A passive upgrade's effect per level and its level cap. */
export type PassiveDef = {
  readonly id: PassiveId; readonly name: string; readonly perLevel: number; readonly maxLevel: number;
};
/** A Saathi's combat or healing stats, with cooldown in seconds and range in pixels. */
export type SaathiDef = {
  readonly kind: SaathiKind; readonly name: string; readonly damage: number; readonly cooldown: number;
  readonly range: number; readonly shots: number; readonly heal: number;
};

/** Enemy attack behavior, with distances in pixels, arcs in radians, and cooldowns, fuses, and aim times in seconds. */
export type Attack =
  | { readonly kind: 'contact' }
  | {
    readonly kind: 'mg'; readonly range: number; readonly arc: number;
    readonly burst: number; readonly damage: number; readonly cooldown: number;
    readonly frontArmor: number;
  }
  | {
    readonly kind: 'snipe'; readonly range: number; readonly keep: number;
    readonly aim: number; readonly damage: number; readonly cooldown: number;
  }
  | {
    readonly kind: 'shell'; readonly range: number; readonly keep: number;
    readonly fuse: number; readonly radius: number; readonly damage: number;
    readonly cooldown: number;
  }
  | {
    readonly kind: 'dive'; readonly trigger: number; readonly fuse: number;
    readonly radius: number; readonly damage: number;
  }
  | {
    readonly kind: 'boss'; readonly burst: number; readonly burstDamage: number;
    readonly burstCooldown: number; readonly summonEvery: number; readonly summonCount: number;
    readonly shellEvery: number; readonly shellDamage: number;
  };
/** An enemy's base stats and attack, with radius in pixels and movement speed in pixels per second. */
export type EnemyDef = {
  readonly kind: EnemyKind; readonly name: string; readonly hp: number; readonly speed: number;
  readonly radius: number; readonly touch: number; readonly xp: number; readonly attack: Attack;
};

/** The mission's win conditions and goal settings, with positions in pixels and durations in seconds. */
export type Objective =
  | { readonly kind: 'survive'; readonly seconds: number }
  | { readonly kind: 'deliver'; readonly stops: readonly Readonly<Vec>[]; readonly holdSeconds: number }
  | { readonly kind: 'destroy' }
  | {
    readonly kind: 'rescue'; readonly casualties: readonly Readonly<Vec>[];
    readonly base: Readonly<Vec>; readonly liftSeconds: number;
  }
  | {
    readonly kind: 'hold'; readonly zone: Readonly<Rect>; readonly seconds: number;
    readonly maxLeaks: number; readonly graceSeconds: number;
  }
  | { readonly kind: 'climb'; readonly summitY: number; readonly speed: number }
  | { readonly kind: 'boss' };

/** Optional visibility, weather, and hazard rules, with distances in pixels and durations in seconds. */
export type Modifiers = {
  readonly night: null | { readonly vision: number; readonly flareEvery: number; readonly flareFor: number };
  readonly shelling: null | {
    readonly every: number; readonly count: number; readonly radius: number;
    readonly damage: number; readonly fuse: number;
  };
  readonly blizzard: null | { readonly playerSpeed: number; readonly enemySpeed: number; readonly vision: number };
  readonly rockfall: null | { readonly every: number; readonly damage: number; readonly speed: number };
  readonly march: boolean;
};

/** An enemy spawn schedule with start and end in seconds since mission start and batch intervals in seconds. */
export type Wave = {
  readonly from: number; readonly to: number; readonly kind: EnemyKind;
  readonly every: number; readonly batch: number; readonly where: SpawnSide;
};
/** An enemy placed at mission start, with position in pixels, facing in radians, and an objective-target flag. */
export type Placed = {
  readonly kind: EnemyKind; readonly pos: Readonly<Vec>; readonly facing: number; readonly target: boolean;
};
/** A terrain obstacle's kind, center position, and radius in pixels. */
export type Obstacle = { readonly kind: ObstacleKind; readonly pos: Readonly<Vec>; readonly r: number };
/** A medical or ammo box placed at a world position in pixels. */
export type Box = { readonly kind: 'dawai' | 'goli'; readonly pos: Readonly<Vec> };
/** A power pickup scheduled at a time in seconds since mission start. */
export type Drop = { readonly t: number; readonly kind: 'hawai' | 'roshni' | 'gussa' | 'tiranga' };
/** A localized radio line scheduled at a time in seconds since mission start. */
export type Radio = { readonly t: number; readonly key: string };

/** The unlock or coins granted for a mission victory. */
export type Reward =
  | { readonly kind: 'weapon'; readonly id: WeaponId }
  | { readonly kind: 'passive'; readonly id: PassiveId }
  | { readonly kind: 'saathi'; readonly kinds: readonly SaathiKind[] }
  | { readonly kind: 'mode'; readonly id: 'endless' }
  | { readonly kind: 'coins'; readonly amount: number };

/** The mission layout in pixels, scenario rules and rewards, and par targets for bonus stars. */
export type MissionDef = {
  readonly id: number; readonly key: string; readonly name: string; readonly part: 1 | 2;
  readonly size: { readonly w: number; readonly h: number }; readonly start: Readonly<Vec>;
  readonly objective: Objective; readonly modifiers: Modifiers;
  readonly waves: readonly Wave[]; readonly placed: readonly Placed[];
  readonly obstacles: readonly Obstacle[]; readonly boxes: readonly Box[];
  readonly drops: readonly Drop[]; readonly radio: readonly Radio[];
  readonly scale: { readonly hp: number; readonly dmg: number; readonly growth: number };
  readonly maxAlive: number;
  readonly par: { readonly seconds: number; readonly kills: number; readonly hpLoss: number };
  readonly reward: Reward; readonly coins: number;
};

/** The weapons, passive upgrades, and Saathi available at mission start. */
export type Loadout = {
  readonly weapons: readonly WeaponId[];
  readonly passives: readonly PassiveId[];
  readonly saathi: readonly SaathiKind[];
};

// ---- live state ----
/** Live player state, with cd, gussa, goli, reveal, and tiranga counting down in seconds. */
export type Player = {
  pos: Vec; hp: number; maxHp: number; level: number; xp: number;
  weapons: Record<WeaponId, number>; passives: Record<PassiveId, number>;
  cd: Record<WeaponId, number>; orbit: number; face: number; carrying: number;
  gussa: number; goli: number; reveal: number; tiranga: number;
};
/** Live enemy state, with cd, aimT, touchCd, slow, summonCd, and shellCd counting down in seconds. */
export type Enemy = {
  id: number; kind: EnemyKind; pos: Vec; hp: number; maxHp: number; face: number;
  cd: number; aimT: number; aimAt: Vec | null; touchCd: number; slow: number;
  target: boolean; fixed: boolean; summonCd: number; shellCd: number;
};
/** A moving shot or rock with position and radius in pixels, velocity in pixels per second, and life counting down in seconds. */
export type Shot = { side: 'us' | 'them' | 'rock'; src?: WeaponId; pos: Vec; vel: Vec; damage: number; pierce: number; life: number; r: number; hit: number[] };
/** A pending blast with radius in pixels, fuse counting down in seconds, and total holding the original fuse duration. */
export type Blast = { side: 'us' | 'them'; pos: Vec; r: number; damage: number; fuse: number; total: number; tag: BlastTag };
/** A live Saathi with position in pixels and a shot cooldown that counts down in seconds. */
export type Saathi = { kind: SaathiKind; pos: Vec; cd: number };
/** A collectible with position in pixels and a value used for the amount of Josh. */
export type Pickup = { kind: PickupKind; pos: Vec; value: number };

/** An upgrade or heal offered on a level-up card. */
export type Choice =
  | { kind: 'weapon'; id: WeaponId; toLevel: number }
  | { kind: 'passive'; id: PassiveId; toLevel: number }
  | { kind: 'saathi'; add: SaathiKind | null; toLevel: number }
  | { kind: 'heal' };

/** An event from the simulation, whose event list is emptied at the start of each playing tick. */
export type GameEvent =
  | { type: 'saathi'; kind: SaathiKind }
  | { type: 'fire'; weapon: WeaponId }
  | { type: 'rail'; a: Vec; b: Vec; side: 'us' | 'them' }
  | { type: 'boom'; pos: Vec; r: number; tag: BlastTag }
  | { type: 'kill'; kind: EnemyKind; pos: Vec }
  | { type: 'hurt'; amount: number }
  | { type: 'pickup'; kind: PickupKind }
  | { type: 'levelup'; level: number }
  | { type: 'radio'; key: string }
  | { type: 'flare' }
  | { type: 'goal'; step: number }
  | { type: 'end'; won: boolean };

/** Whether the mission is running, waiting for a card choice, won, or lost. */
export type Status = 'playing' | 'choosing' | 'won' | 'lost';
/** Objective progress with step and leak counts, plus hold, outside, and remaining flare time in seconds. */
export type Goal = { step: number; hold: number; outside: number; leaks: number; flare: number };
/** The source of damage taken by the player. */
export type HurtBy = 'touch' | 'bullet' | 'sniper' | 'shell' | 'rock';
/** Mission totals for kills, damage in HP, and Josh collected. */
export type Stats = {
  hurtBy: Record<HurtBy, number>; kills: number; byKind: Record<EnemyKind, number>;
  damageTaken: number; damageDealt: number; joshCollected: number;
  /** Damage credited to player weapons for the result screen only. */
  byWeapon: Record<WeaponId, number>;
};
/** Script state with elapsed seconds for shells, flares, and rocks, plus indices for the next drop and radio line. */
export type Timers = { shell: number; flare: number; rock: number; drop: number; radio: number };

/** The full mutable simulation state for one run, including its random state and tick counter. */
export type World = {
  revived: boolean; safe: number; // seconds of protection after revival
  tick: number; rng: Rng; m: MissionDef; loadout: Loadout;
  p: Player; enemies: Enemy[]; shots: Shot[]; blasts: Blast[];
  saathi: Saathi[]; saathiLevel: number; pickups: Pickup[];
  goal: Goal; status: Status; choices: Choice[]; events: GameEvent[];
  nextId: number; stats: Stats; acc: number[]; timers: Timers;
};

/** Movement direction components and a zero-based card index, with pick equal to -1 when no card was selected. */
export type Input = { mx: number; my: number; pick: number };
/** The mission and seed, run outcome, elapsed seconds, and final performance totals. */
export type RunResult = {
  mission: number; seed: number; won: boolean; seconds: number; kills: number;
  damageTaken: number; hpLeft: number; level: number; leaks: number; stars: number;
};

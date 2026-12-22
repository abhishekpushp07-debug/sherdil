# Save format (version 1)

```ts
type Save = {
  v: 1;
  playerId: string | null;          // server id once signed in
  lang: 0 | 1 | 2;                  // Hinglish, Hindi, English
  blood: boolean; sound: boolean; music: boolean; vibrate: boolean; shake: boolean;
  birthYear: number | null; adsPersonal: boolean;
  stars: Record<number, number>;    // mission id -> best 0..3
  marks: Record<number, { quick: boolean; healthy: boolean }>;
  best: Record<number, { seconds: number; kills: number }>;
  endlessBest: number;              // seconds
  coins: number;
  totals: { runs: number; wins: number; kills: number; seconds: number; byKind: Record<EnemyKind, number> };
  owned: { uniforms: string[]; guns: string[]; helmets: string[] };
  wearing: { uniform: string; gun: string; helmet: string };
  medals: Record<string, string>;   // medal id -> ISO date earned
  daily: { lastDay: string | null; streakDay: number; claims: number };
  seen: string[];                   // tutorial lines and enemy introductions already shown
  cloudVersion: number;             // last version the server confirmed
  updatedAt: string;                // ISO time of the last write
};
```

## Rules
- Key: `sher-choti-save-v1`. Browser: `localStorage`. Android: Capacitor Preferences, which survives clearing the web view.
- Written at the end of a mission, after a purchase, a claim or a settings change. Never during play.
- Before each write the old value is copied to `sher-choti-save-v1-bak`.
- Loading: parse the main key; if that fails parse the backup; if that fails start a new save and say so once.
- A save with a higher `v` than the app knows is left untouched and the app asks for an update.
- A lower `v` is passed through `migrate()`, one step per version, each step a pure function with its own test.
- `shake` controls screen shake. New profiles and older version 1 saves with a missing or invalid value default to on. An explicit `false` keeps the camera still during hits and blasts.
- `marks` keeps bonus goals earned across won runs for each mission. Missing or damaged entries default to no marks. Older version 1 saves keep their star counts without guessing which goals they met.
- Stars never go down. Coins never go below zero. A medal date is never overwritten.

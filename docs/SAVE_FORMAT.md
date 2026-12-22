# Save format (version 2)

```ts
type Save = {
  v: 2;
  comfort: {
    lessShake: boolean; bigText: boolean; leftPause: boolean;
    holdSkip: 'short' | 'normal' | 'long'; numbers: 'latin' | 'hindi';
  };
  playerId: string | null;          // server id once signed in
  name: string;                     // board display name, defaults to Fauji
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
  daily: { lastDay: string | null; streakDay: number; claims: number; unsentDay: string | null };
  seen: string[];                   // tutorial lines and enemy introductions already shown
  cloudVersion: number;             // last version the server confirmed
  updatedAt: string;                // ISO time of the last write
};
```

`daily.unsentDay` records the IST date of a locally paid reward awaiting sync. Older saves default it to `null`.

## Compatibility

Version 2 keeps both existing storage keys. Version 1 gains a private copy of the comfort defaults. All three switches start off, skip duration starts at normal and digits start at latin. Prototype saves pass through version 1 first. Migration in memory leaves the original text intact until the next normal write. A version above 2 in either slot blocks writes.

## Rules
- Key: `sher-choti-save-v1`. Browser: `localStorage`. Android: Capacitor Preferences, which survives clearing the web view.
- Written at the end of a mission, after a purchase, a claim or a settings change. Never during play.
- Before each write the old value is copied to `sher-choti-save-v1-bak`.
- Loading: parse the main key; if that fails parse the backup; if that fails start a new save and say so once.
- A save with a higher `v` than the app knows is left untouched and the app asks for an update.
- A lower `v` is passed through `migrate()`, one step per version, each step a pure function with its own test.
- `name` stores a display name of 3 to 16 Unicode code points after trimming and collapsing spaces. Missing or refused names default to `Fauji` without changing progress.
- `shake` controls screen shake. New profiles and older version 1 saves with a missing or invalid value default to on. An explicit `false` keeps the camera still during hits and blasts.
- `marks` keeps bonus goals earned across won runs for each mission. Missing or damaged entries default to no marks. Older version 1 saves keep their star counts without guessing which goals they met.
- Stars never go down. Coins never go below zero. A medal date is never overwritten.

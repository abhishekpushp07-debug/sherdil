import table from '../../design/medals.json' with { type: 'json' };

export const MEDAL_IDS = [
  'pehli_jeet', 'sher_choti', 'tilak', 'taare_15', 'taare_30', 'taare_45', 'taare_60',
  'dher_100', 'dher_1000', 'dher_5000', 'dher_20000', 'dher_run_500', 'dher_run_1000',
  'bunker_20', 'sniper_50', 'top_30', 'drone_100', 'bhaari_100', 'tez_300', 'boss_5',
  'bina_kharonch', 'ek_saans', 'sehatmand_10', 'tezi_10', 'teen_taare_10',
  'insas_8', 'teen_ustaad', 'sirf_insas', 'poori_toli', 'toli_5', 'akela',
  'kandha', 'do_kandhe', 'pul_band', 'patthar_se_bache', 'andhere_ka_raja', 'ghere_se_bahar',
  'endless_5', 'endless_10', 'endless_20', 'roz_7', 'roz_30', 'azaadi', 'gantantra',
  'vijay_diwas', 'shraddhanjali',
] as const;

export type MedalId = typeof MEDAL_IDS[number];
export type Medal = Readonly<{ id: MedalId; name: string; how: string; coins: number }>;
export const MEDALS: readonly Medal[] = table as Medal[];

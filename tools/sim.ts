// npm run sim -- [missionId|all] [seeds]   -> one line per mission with bot results
import { MISSIONS } from '../src/core/data/missions.ts';
import { runMission } from '../src/core/run.ts';

const which = process.argv[2] ?? 'all';
const seeds = Number(process.argv[3] ?? 5);
const ids = which === 'all' ? MISSIONS.map((m) => m.id) : [Number(which)];
const med = (xs: number[]): number => [...xs].sort((a, b) => a - b)[Math.floor(xs.length / 2)] ?? 0;

console.log('id name                wins  sec   kills  dmg  hpLeft lvl leaks stars  ms');
for (const id of ids) {
  const t0 = performance.now();
  const runs = Array.from({ length: seeds }, (_, i) => runMission(id, 1999 + i));
  const rs = runs.map((r) => r.result);
  const hb = runs.map((r) => Object.entries(r.world.stats.hurtBy).filter(([, v]) => v > 1).map(([k, v]) => `${k}:${Math.round(v)}`).join(' '))[0];
  const name = MISSIONS.find((m) => m.id === id)?.name ?? '';
  console.log(
    String(id).padStart(2), name.padEnd(18), `${rs.filter((r) => r.won).length}/${seeds}`.padStart(5),
    String(med(rs.map((r) => r.seconds))).padStart(6), String(med(rs.map((r) => r.kills))).padStart(6),
    String(med(rs.map((r) => r.damageTaken))).padStart(5), String(med(rs.map((r) => r.hpLeft))).padStart(6),
    String(med(rs.map((r) => r.level))).padStart(4), String(med(rs.map((r) => r.leaks))).padStart(4),
    String(med(rs.map((r) => r.stars))).padStart(5), String(Math.round((performance.now() - t0) / seeds)).padStart(6), ' ', hb,
  );
}

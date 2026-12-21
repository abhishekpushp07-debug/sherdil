import { runMission } from '../src/core/run.ts';
import { botInput } from '../src/core/bot.ts';
const id = Number(process.argv[2]); const seed = Number(process.argv[3] ?? 1999);
let last = -1;
const r = runMission(id, seed, 0, (w) => {
  const t = Math.floor(w.tick / 30);
  if (t % 20 === 0 && t !== last && w.status === 'playing') { last = t;
    const b = w.enemies.filter((e) => e.kind === 'bunker').length; const boss = w.enemies.find((e) => e.kind === 'boss');
    const wp = Object.entries(w.p.weapons).filter(([, v]) => v > 0).map(([k, v]) => k + v).join(',');
    console.log(`t=${t} hp=${Math.round(w.p.hp)}/${w.p.maxHp} lvl=${w.p.level} pos=${Math.round(w.p.pos.x)},${Math.round(w.p.pos.y)} alive=${w.enemies.length} bunkers=${b} boss=${boss ? Math.round(boss.hp) : '-'} step=${w.goal.step} leaks=${w.goal.leaks} saathi=${w.saathi.length} ${wp} hurt=${JSON.stringify(w.stats.hurtBy)}`);
  }
  return botInput(w);
});
console.log(JSON.stringify(r.result), JSON.stringify(r.world.stats.hurtBy), "pos", Math.round(r.world.p.pos.x), Math.round(r.world.p.pos.y), "near", r.world.enemies.filter((e) => Math.hypot(e.pos.x - r.world.p.pos.x, e.pos.y - r.world.p.pos.y) < 120).map((e) => e.kind).join(","));

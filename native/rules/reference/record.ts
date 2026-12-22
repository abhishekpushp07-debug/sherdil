// Records CPU reference runs from the archived browser rules at fb23b099.
// Run from the repository root: node native/rules/reference/record.ts > native/rules/reference/runs.txt
import { rngNew, rnd } from '../../../src/core/rng.ts';
import { SCENARIOS } from '../../../src/core2/scenarios/index.ts';
import { step2 } from '../../../src/core2/step.ts';
import type { Input2 } from '../../../src/core2/types.ts';
import { createWorld2 } from '../../../src/core2/world.ts';

const TICKS = 1200, HOLD = 20, EVERY = 5;
const stances = ['-', 'stand', 'crouch', 'prone'], modes = ['-', 'single', 'burst', 'auto'], slots = ['-', 'long0', 'long1', 'side', 'khukri'];
const out: string[] = [];
for (const name of ['range', 'sight'] as const) for (const seed of [1, 2, 3, 4]) {
  const world = createWorld2(SCENARIOS[name](), seed, { settings: { autoSidearm: seed % 2 === 0 } });
  const rng = rngNew(seed * 1000);
  const draw = (n: number) => Math.floor(rnd(rng) * n);
  let input: Input2 = { mx: 0, my: 0, sprint: false, stance: null, holdFire: false, tap: null };
  out.push(`run ${name} ${seed} ${world.settings.autoSidearm}`);
  for (let tick = 0; tick < TICKS; tick++) {
    if (tick % HOLD === 0) {
      const push = [0, 0, 0.4, 0.8, 1][draw(5)]!, side = [[1, 0], [0, 1], [-1, 0], [0, -1], [0.6, 0.8], [-0.8, 0.6]][draw(6)]!;
      const stance = stances[draw(4)]!, tap = draw(3) === 0 ? 4 + draw(4) : null, mode = modes[draw(4)]!, swap = draw(4) === 0 ? slots[draw(5)]! : '-';
      input = {
        mx: push * side[0]!, my: push * side[1]!, sprint: draw(3) === 0, stance: stance === '-' ? null : stance as Input2['stance'],
        holdFire: draw(5) === 0, tap, mode: mode === '-' ? null : mode as Input2['mode'], swap: swap === '-' ? null : swap as Input2['swap'], reload: draw(5) === 0,
      };
      out.push(`in ${input.mx} ${input.my} ${input.sprint} ${stance} ${input.holdFire} ${tap ?? '-'} ${mode} ${swap} ${input.reload}`);
    }
    step2(world, input);
    if (tick % EVERY) continue;
    const { soldier: s, foes } = world, a = s.action;
    out.push(['at', world.tick, s.pos.x, s.pos.y, s.stamina, s.gait, s.stance, s.gun ? s.gun.mag : -1, s.gun ? s.gun.bloom : 0,
      s.ammo!['5.56'], s.ammo!['9mm'], foes.map((f) => f.hp).join(','), world.visible.join(',') || '-', s.aim!.target ?? '-',
      typeof a === 'object' ? a.ticksLeft : 0, world.rng.s].join(' '));
  }
}
console.log(out.join('\n'));

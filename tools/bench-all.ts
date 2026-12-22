// Serial by design. A second benchmark competing for the CPU distorts p99.
import { benchRun, parseArgs, percentile, verdict } from './bench.ts';

const cases = [
  ['1', '180'],
  ['8', '300'],
  ['18', '300', '--alive'],
  ['20', '420', '--alive'],
  ['21', '600', '--alive'],
  ['21', '60', '--stress'],
];

if (import.meta.main) {
  for (const argv of cases) {
    const args = parseArgs(argv);
    const { times, peakEnemies, peakShots } = benchRun(args);
    const p99 = percentile(times, 99);
    const label = args.stress ? 'stress' : args.mission === 21 ? 'Endless' : `mission ${args.mission}`;
    console.log(`${label}, ${args.seconds} s, p99 ${p99.toFixed(3)} ms, peak enemies ${peakEnemies}, peak shots ${peakShots} ${verdict(p99)}`);
  }
}

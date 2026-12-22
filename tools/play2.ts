// Bound both the result allocation and the number of runs requested at once.
const MAX_SEEDS = 10_000;

export function parseSeeds(text: string): number[] | null {
  const match = /^([0-9]+)(?:-([0-9]+))?$/.exec(text);
  if (match?.[0] !== text) return null;

  const start = Number(match[1]);
  const end = match[2] === undefined ? start : Number(match[2]);
  if (!Number.isSafeInteger(start) || !Number.isSafeInteger(end) || end < start || end - start >= MAX_SEEDS) {
    return null;
  }
  return Array.from({ length: end - start + 1 }, (_, offset) => start + offset);
}
import { pathToFileURL } from 'node:url';
import { parseArgs } from 'node:util';
import { botByName } from '../src/core2/bot2.ts';
import { runScenario } from '../src/core2/run.ts';
import { SCENARIOS } from '../src/core2/scenarios/index.ts';


function main(args: string[]): number {
  const names = Object.keys(SCENARIOS) as (keyof typeof SCENARIOS)[];
  try {
    const { values, positionals } = parseArgs({
      args,
      allowPositionals: true,
      options: { ticks: { type: 'string' }, bot: { type: 'string' } },
    });
    const [scenarioName, seedText] = positionals;
    if (positionals.length !== 2 || !scenarioName || !seedText) {
      throw new Error('Usage: play2 <scenario> <seed or range> [--ticks <count>] [--bot <name>]');
    }

    const scenario = names.find((name) => name === scenarioName);
    if (!scenario) throw new Error(`Unknown scenario ${scenarioName}`);
    const botName = values.bot ?? 'main';
    const bot = botByName(botName);
    if (!bot) throw new Error(`Unknown bot ${botName}`);
    const seeds = parseSeeds(seedText);
    if (!seeds) throw new Error(`Invalid seed or range ${seedText}`);
    const tickText = values.ticks ?? '36000';
    const maxTicks = Number(tickText);
    if (!/^[0-9]+$/.test(tickText) || !Number.isSafeInteger(maxTicks)) {
      throw new Error(`Invalid tick limit ${tickText}`);
    }

    let wins = 0;
    for (const seed of seeds) {
      const { ticks, status, fingerprint } = runScenario(SCENARIOS[scenario](), seed, bot, maxTicks);
      if (status === 'won') wins += 1;
      console.log(`${scenario} seed ${seed} ticks ${ticks} status ${status} fp ${fingerprint}`);
    }
    if (seedText.includes('-')) console.log(`wins ${wins}/${seeds.length}`);
    return 0;
  } catch (error) {
    console.error(error instanceof Error ? error.message : String(error));
    console.error(`Scenarios: ${names.join(', ')}`);
    console.error('Bots: idle, main');
    return 1;
  }
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  process.exitCode = main(process.argv.slice(2));
}

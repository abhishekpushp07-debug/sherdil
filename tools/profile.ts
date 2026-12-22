// With no arguments, capture the benchmark. Pass a saved .cpuprofile to list its five hot spots.
import { execFileSync } from 'node:child_process';
import { mkdirSync, readFileSync, statSync } from 'node:fs';
import type { Profiler } from 'node:inspector';
import { join, relative } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = fileURLToPath(new URL('../', import.meta.url));

function capture(): void {
  const dir = 'out/prof';
  const name = `endless-${Date.now()}-${process.pid}.cpuprofile`;
  mkdirSync(join(root, dir), { recursive: true });
  execFileSync(process.execPath, [
    '--cpu-prof', `--cpu-prof-dir=${dir}`, `--cpu-prof-name=${name}`,
    'tools/bench.ts', '21', '600', '--alive',
  ], { cwd: root });

  const profile = join(dir, name);
  const saved = statSync(join(root, profile));
  if (!saved.isFile() || saved.size === 0) throw new Error(`No CPU profile saved at ${profile}`);
  console.log(profile);
}

function hotSpots({ nodes, samples, timeDeltas }: Profiler.Profile): void {
  if (!samples?.length || timeDeltas?.length !== samples.length) throw new Error('Missing sample timings');
  // Each interval belongs to the sampled leaf. Do not credit its callers a second time.
  const self = new Map<number, number>();
  let total = 0;
  for (const [i, id] of samples.entries()) {
    const elapsed = timeDeltas[i]!;
    self.set(id, (self.get(id) ?? 0) + elapsed);
    total += elapsed;
  }
  if (total <= 0) throw new Error('No elapsed sample time');

  const totals = new Map<string, number>();
  for (const { id, callFrame: { functionName, url } } of nodes) {
    const elapsed = self.get(id);
    if (!elapsed || (!url && /^\(.*\)$/.test(functionName))) continue;
    const file = url.startsWith('file:') ? relative(root, fileURLToPath(url)) : url || 'native';
    const label = `\`${functionName || '(anonymous)'}\` in \`${file}\``;
    totals.set(label, (totals.get(label) ?? 0) + elapsed);
  }
  const hottest = [...totals].sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0])).slice(0, 5);
  for (const [label, elapsed] of hottest) console.log(`- ${label} — ${(100 * elapsed / total).toFixed(2)}%`);
}

const file = process.argv[2];
if (file) hotSpots(JSON.parse(readFileSync(file, 'utf8')) as Profiler.Profile);
else capture();

// Capture one ten-minute Endless run without reading the generated profile into memory.
import { execFileSync } from 'node:child_process';
import { mkdirSync, statSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = fileURLToPath(new URL('../', import.meta.url));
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

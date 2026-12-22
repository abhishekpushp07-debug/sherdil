import { buildSync } from 'esbuild';
import { mkdirSync, renameSync, writeFileSync } from 'node:fs';
import { pathToFileURL } from 'node:url';
import { parseArgs } from 'node:util';
import { withChrome, type Size } from './chrome.ts';

type SceneOptions = { seed: number; size: Size };

export function parseSize(value: string): Size {
  const match = /^([1-9]\d*)x([1-9]\d*)$/.exec(value);
  if (!match) throw new Error('Expected --size WxH, e.g. 1280x720');
  return { width: Number(match[1]), height: Number(match[2]) };
}

export function integer(value: string, label: string): number {
  const n = Number(value);
  if (!value || !Number.isSafeInteger(n) || n < 0) throw new Error(`Invalid ${label}: ${value}`);
  return n;
}

export function bundleCapture(): string {
  const js = buildSync({
    entryPoints: ['src/web/capture.ts'], bundle: true, loader: { '.webp': 'dataurl' },
    minify: true, format: 'iife', target: 'es2020', write: false,
  }).outputFiles[0]!.text;
  mkdirSync('out', { recursive: true });
  const file = 'out/capture.html';
  const temp = `out/capture-${process.pid}.html`;
  writeFileSync(temp, `<!doctype html><meta charset="utf-8"><body><script>${js}</script>`);
  renameSync(temp, file);
  return file;
}

// Keep a single tab and its loaded art alive for all frames in a sequence.
export async function withScene<T>(name: string, { seed, size }: SceneOptions,
  run: (frame: (tick: number) => Promise<Buffer>) => Promise<T>): Promise<T> {
  return withChrome(bundleCapture(), size, async page => {
    await page.evaluate(`capture.open(${JSON.stringify(name)}, ${seed})`);
    return run(async tick => {
      await page.evaluate(`capture.frame(${tick})`);
      return page.screenshot();
    });
  });
}

export function capture(name: string, { seed, tick, size }: SceneOptions & { tick: number }): Promise<Buffer> {
  return withScene(name, { seed, size }, frame => frame(tick));
}

async function main() {
  const { positionals, values } = parseArgs({
    allowPositionals: true,
    options: {
      seed: { type: 'string', default: '1999' },
      tick: { type: 'string', default: '90' },
      size: { type: 'string', default: '1280x720' },
    },
  });
  const [name] = positionals;
  if (!name || positionals.length !== 1) throw new Error('Usage: npm run see -- <scene> [--seed N --tick N --size WxH]');
  const seed = integer(values.seed, 'seed');
  const tick = integer(values.tick, 'tick');
  const size = parseSize(values.size);
  const png = await capture(name, { seed, tick, size });
  mkdirSync('out/see', { recursive: true });
  const path = `out/see/${name}.png`;
  writeFileSync(path, png);
  console.log(path);
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  main().catch(error => {
    console.error(error.message);
    process.exitCode = 1;
  });
}

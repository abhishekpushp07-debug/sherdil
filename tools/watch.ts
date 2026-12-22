import { createCanvas, loadImage } from '@napi-rs/canvas';
import { spawn } from 'node:child_process';
import { once } from 'node:events';
import { mkdirSync, renameSync, rmSync, writeFileSync } from 'node:fs';
import { pipeline } from 'node:stream/promises';
import { parseArgs } from 'node:util';
import type { Size } from './chrome.ts';
import { integer, parseSize, withScene } from './see.ts';

const fps = 30;
const sheetColumns = 4;
const sheetRows = 3;
const sheetFrames = sheetColumns * sheetRows;

async function encode(frames: AsyncIterable<Buffer>, path: string) {
  const ffmpeg = spawn('ffmpeg', [
    '-loglevel', 'error', '-y', '-f', 'image2pipe', '-framerate', String(fps), '-c:v', 'png',
    '-threads', '1', '-i', 'pipe:0', '-filter_threads', '1', '-c:v', 'libx264', '-preset', 'veryfast',
    '-threads', '2', '-pix_fmt', 'yuv420p', '-movflags', '+faststart', path,
  ], { stdio: ['pipe', 'ignore', 'pipe'] });
  let message = '';
  ffmpeg.stderr.on('data', data => { message += data; });
  const [exit, input] = await Promise.allSettled([
    once(ffmpeg, 'close'), pipeline(frames, ffmpeg.stdin),
  ]);
  if (exit.status === 'rejected') throw exit.reason;
  if (exit.value[0] !== 0) throw new Error(message.trim() || 'ffmpeg failed to encode the clip');
  if (input.status === 'rejected') throw input.reason;
}

async function drawSheet(ticks: number[], samples: Map<number, Buffer>, size: Size) {
  const scale = Math.min(1, 480 / size.width, 640 / size.height);
  const width = Math.max(1, Math.round(size.width * scale));
  const height = Math.max(1, Math.round(size.height * scale));
  const cellWidth = Math.max(width, 96);
  const labelHeight = 28;
  const gap = 8;
  const canvas = createCanvas(
    sheetColumns * (cellWidth + gap) + gap,
    sheetRows * (height + labelHeight + gap) + gap,
  );
  const ctx = canvas.getContext('2d');
  ctx.fillStyle = '#18212b';
  ctx.fillRect(0, 0, canvas.width, canvas.height);
  ctx.fillStyle = '#fff';
  ctx.font = '16px sans-serif';
  ctx.textAlign = 'center';
  ctx.textBaseline = 'middle';
  for (const [index, tick] of ticks.entries()) {
    const x = gap + index % sheetColumns * (cellWidth + gap);
    const y = gap + Math.floor(index / sheetColumns) * (height + labelHeight + gap);
    const png = samples.get(tick);
    if (!png) throw new Error(`Missing contact sheet frame at tick ${tick}`);
    const center = x + cellWidth / 2;
    ctx.drawImage(await loadImage(png), center - width / 2, y, width, height);
    ctx.fillText(`${(tick / fps).toFixed(1)} s`, center, y + height + labelHeight / 2);
  }
  return canvas.toBuffer('image/png');
}

async function main() {
  const { positionals, values } = parseArgs({
    allowPositionals: true,
    options: { seed: { type: 'string', default: '1999' }, size: { type: 'string', default: '720x1280' } },
  });
  const [name, seconds] = positionals;
  if (!name || !seconds || positionals.length !== 2) throw new Error('Usage: npm run watch -- <scene> <seconds> [--seed N --size WxH]');
  const count = Number(seconds) * fps;
  if (!Number.isSafeInteger(count) || count < 1) throw new Error('Duration must be a positive whole number of frames at 30 fps');
  const seed = integer(values.seed, 'seed');
  const size = parseSize(values.size);
  const ticks = Array.from({ length: sheetFrames }, (_, index) =>
    Math.round((count - 1) * (index / (sheetFrames - 1))),
  );
  const selected = new Set(ticks);
  const samples = new Map<number, Buffer>();
  await withScene(name, { seed, size }, async frame => {
    async function* frames() {
      for (let tick = 0; tick < count; tick++) {
        const png = await frame(tick);
        if (selected.has(tick)) samples.set(tick, png);
        yield png;
      }
    }
    mkdirSync('out/watch', { recursive: true });
    const path = `out/watch/${name}.mp4`;
    const temp = `out/watch/${name}-${process.pid}.mp4`;
    const sheet = `out/watch/${name}-sheet.png`;
    const sheetTemp = `out/watch/${name}-sheet-${process.pid}.png`;
    try {
      await encode(frames(), temp);
      writeFileSync(sheetTemp, await drawSheet(ticks, samples, size));
      renameSync(temp, path);
      renameSync(sheetTemp, sheet);
    } finally {
      rmSync(temp, { force: true });
      rmSync(sheetTemp, { force: true });
    }
    console.log(path, 'Frames:', count);
    console.log(sheet);
  });
}

main().catch(error => {
  console.error(error.message);
  process.exitCode = 1;
});

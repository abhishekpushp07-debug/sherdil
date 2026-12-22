import { spawn } from 'node:child_process';
import { once } from 'node:events';
import { mkdirSync, renameSync, rmSync } from 'node:fs';
import { pipeline } from 'node:stream/promises';
import { parseArgs } from 'node:util';
import { integer, parseSize, withScene } from './see.ts';

const fps = 30;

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
  await withScene(name, { seed, size }, async frame => {
    async function* frames() {
      for (let tick = 0; tick < count; tick++) yield await frame(tick);
    }
    mkdirSync('out/watch', { recursive: true });
    const path = `out/watch/${name}.mp4`;
    const temp = `out/watch/${name}-${process.pid}.mp4`;
    try {
      await encode(frames(), temp);
      renameSync(temp, path);
    } finally {
      rmSync(temp, { force: true });
    }
    console.log(path, 'Frames:', count);
  });
}

main().catch(error => {
  console.error(error.message);
  process.exitCode = 1;
});

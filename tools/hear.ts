import { mkdirSync, writeFileSync } from 'node:fs';
import { cues, sampleRate } from '../src/web/cues.ts';
import { withChrome } from './chrome.ts';
import { bundleCapture } from './see.ts';

export async function render(cue: string) {
  if (!cues.has(cue)) throw new Error(`Unknown cue "${cue}". Available: ${[...cues.keys()].join(', ')}`);
  const samples = await withChrome(bundleCapture(), { width: 320, height: 180 }, page =>
    page.evaluate<number[]>(`capture.hear(${JSON.stringify(cue)})`));

  const wav = Buffer.alloc(44 + samples.length * 2);
  wav.write('RIFF', 0);
  wav.writeUInt32LE(wav.length - 8, 4);
  wav.write('WAVEfmt ', 8);
  wav.writeUInt32LE(16, 16);
  wav.writeUInt16LE(1, 20); // PCM
  wav.writeUInt16LE(1, 22); // mono
  wav.writeUInt32LE(sampleRate, 24);
  wav.writeUInt32LE(sampleRate * 2, 28);
  wav.writeUInt16LE(2, 32);
  wav.writeUInt16LE(16, 34);
  wav.write('data', 36);
  wav.writeUInt32LE(wav.length - 44, 40);
  let peak = 0;
  for (let i = 0; i < samples.length; i++) {
    wav.writeInt16LE(samples[i]!, 44 + i * 2);
    peak = Math.max(peak, Math.abs(samples[i]!));
  }

  mkdirSync('out/hear', { recursive: true });
  const path = `out/hear/${cue.replaceAll(':', '-')}.wav`;
  writeFileSync(path, wav);
  return { path, seconds: samples.length / sampleRate, peak };
}

if (import.meta.main) {
  try {
    const [cue, ...extra] = process.argv.slice(2);
    if (!cue || extra.length) throw new Error('Usage: npm run hear -- <cue>');
    const { path, seconds, peak } = await render(cue);
    console.log(`${path}   Seconds: ${seconds}   Peak: ${peak} / 32767`);
  } catch (error) {
    console.error(error instanceof Error ? error.message : String(error));
    process.exitCode = 1;
  }
}

import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { RECIPES, SFX_NAMES } from '../../src/audio/sfx.ts';

test('hear: a cue renders non-silent audio', async () => {
  const { render } = await import('../../tools/hear.ts');
  const first = SFX_NAMES[0]!;
  for (const [cue, seconds] of [[`sfx:${first}`, RECIPES[first].secs], ['music:chowki', 8]] as const) {
    const result = await render(cue);
    assert.equal(result.path, `out/hear/${cue.replace(':', '-')}.wav`);
    const wav = readFileSync(result.path);
    assert.equal(wav.toString('ascii', 0, 4), 'RIFF');
    assert.equal(wav.readUInt32LE(4), wav.length - 8);
    assert.equal(wav.toString('ascii', 8, 16), 'WAVEfmt ');
    assert.equal(wav.readUInt16LE(20), 1);
    assert.equal(wav.readUInt16LE(22), 1);
    assert.equal(wav.readUInt32LE(24), 48_000);
    assert.equal(wav.readUInt16LE(34), 16);
    assert.equal(wav.toString('ascii', 36, 40), 'data');
    assert.equal(wav.readUInt32LE(40), wav.length - 44);
    assert.equal(wav.length, 44 + 2 * Math.ceil(seconds * 48_000));
    assert.equal(result.seconds, (wav.length - 44) / 96_000);
    let peak = 0;
    for (let i = 44; i < wav.length; i += 2) peak = Math.max(peak, Math.abs(wav.readInt16LE(i)));
    assert.ok(peak > 500, `${cue} peak: ${peak}`);
    assert.equal(result.peak, peak);
    if (cue === 'music:chowki') assert.equal(wav.readInt16LE(wav.length - 2), 0);
  }
  await assert.rejects(render('music:unknown'), /music:chowki/);
});

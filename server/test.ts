// npm run test:server : runs the real schema in an in-process Postgres (PGlite) and checks the rules that matter.
import { PGlite } from '@electric-sql/pglite';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { MISSIONS } from '../src/core/data/missions.ts';

const A = '00000000-0000-0000-0000-00000000000a', B = '00000000-0000-0000-0000-00000000000b';
const db = new PGlite();
await db.exec(readFileSync(new URL('./local-stub.sql', import.meta.url), 'utf8'));
await db.exec(readFileSync(new URL('./schema.sql', import.meta.url), 'utf8'));
// Bounds come straight from the game data: the shortest possible time and the most kills the waves can spawn.
for (const m of MISSIONS) {
  const fixed = m.objective.kind === 'survive' || m.objective.kind === 'hold';
  const secs = fixed ? (m.objective as { seconds: number }).seconds : 30;
  const maxKills = Math.ceil(m.waves.reduce((n, w) => n + (Math.max(0, Math.min(w.to, 1200) - w.from) / w.every) * w.batch, 0)) + 200;
  await db.query('insert into public.mission_bounds values ($1, $2, $3, $4)', [m.id, secs, maxKills, fixed]);
}
await db.query("insert into public.mission_bounds values (21, 0, 100000, true)");
const as = async <T>(who: string | null, sql: string, params: unknown[] = []): Promise<T[]> => {
  await db.exec(`reset role; select set_config('request.jwt.claim.sub', '${who ?? ''}', false); set role ${who ? 'authenticated' : 'anon'};`);
  try { return (await db.query<T>(sql, params)).rows; } finally { await db.exec('reset role'); }
};

test('a player can create and read only his own row', async () => {
  await as(A, 'insert into public.players (id) values ($1)', [A]);
  await as(B, 'insert into public.players (id, name) values ($1, $2)', [B, 'Fauji 0002']);
  assert.equal((await as(A, 'select id from public.players')).length, 1);
  await assert.rejects(as(A, 'insert into public.players (id) values ($1)', ['00000000-0000-0000-0000-00000000000c']));
});
test('cloud save: first write is version 1, a stale version is refused, nobody else can read it', async () => {
  assert.equal((await as<{ v: number }>(A, "select public.save_put(1, '{\"stars\":{\"1\":3}}') as v"))[0]?.v, 1);
  assert.equal((await as<{ v: number }>(A, "select public.save_put(1, '{\"stars\":{\"1\":3,\"2\":2}}') as v"))[0]?.v, 2);
  assert.equal((await as<{ v: number }>(A, "select public.save_put(1, '{}') as v"))[0]?.v, -2);
  assert.equal((await as(B, 'select * from public.saves')).length, 0);
  await assert.rejects(as(A, "insert into public.saves (player_id, data) values ($1, '{}')", [A]));
});
test('scores: impossible values are refused, only the best is kept, boards are public', async () => {
  const s = async (who: string, board: string, mission: number, value: number) => (await as<{ ok: boolean }>(who, 'select public.submit_score($1, $2::smallint, $3) as ok', [board, mission, value]))[0]?.ok;
  assert.equal(await s(A, 'time', 3, 5), false);      // faster than any run can be
  assert.equal(await s(A, 'time', 1, 100), false);    // mission 1 has a fixed clock: no time board
  assert.equal(await s(A, 'kills', 1, 99999), false); // more than the waves can spawn
  assert.equal((await as<{ ok: boolean }>(A, "select public.submit_score('time', 3::smallint, 'NaN'::numeric) as ok"))[0]?.ok, false); // not a number
  assert.equal(await s(A, 'time', 3, 160), true);
  assert.equal(await s(A, 'time', 3, 190), true);     // accepted but not better
  assert.equal(await s(B, 'time', 3, 150), true);
  const top = await as<{ place: string; name: string; value: string }>(null, "select * from public.board('time', 3::smallint)");
  assert.deepEqual(top.map((r) => [Number(r.place), r.name, Number(r.value)]), [[1, 'Fauji 0002', 150], [2, 'Fauji', 160]]);
  await assert.rejects(as(A, "insert into public.scores (player_id, board, mission, value) values ($1, 'time', 3, 1)", [A]));
});
test('daily reward: 100 coins on day one, nothing on a second claim the same day', async () => {
  assert.equal((await as<{ c: number }>(A, 'select public.claim_daily() as c'))[0]?.c, 100);
  assert.equal((await as<{ c: number }>(A, 'select public.claim_daily() as c'))[0]?.c, 0);
  assert.equal((await as(B, 'select * from public.daily_claims')).length, 0);
});
test('a visitor who is not signed in can read boards and config but write nothing', async () => {
  assert.ok((await as(null, 'select * from public.scores')).length >= 2);
  await assert.rejects(as(null, 'select public.claim_daily()'));
  await assert.rejects(as(null, "insert into public.events (player_id, name) values ($1, 'x')", [A]));
});

import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { test } from "node:test";
import { scoreOf } from "../../tools/score.ts";

test("score: counts met criteria per group", () => {
  const card: Parameters<typeof scoreOf>[0] = JSON.parse(readFileSync("design2/scorecard.json", "utf8"));
  const rows = "# Score\r\n\r\n- A1.1 | test: pickup\r\n- B2.1 | out/health.png";
  const score = scoreOf(card, rows);
  assert.equal(score.total, 360);
  assert.equal(score.met, 2);
  assert.equal(score.groups.A, 1);
  assert.equal(score.groups.B, 1);
  assert.equal(score.groups.I, 0);
  assert.deepEqual(score.problems, []);

  const invalid = scoreOf(card, [
    rows, "- Z9.9 | test", "- A1.0 | test", "- A1.5 | test", "- A1.01 | test",
    "- A1.2 |  ", "- A1.1 | other", "- B2.3 missing separator"
  ].join("\n"));
  assert.equal(invalid.met, 2);
  assert.equal(invalid.problems.length, 7);
  for (const id of ["Z9.9", "A1.0", "A1.5", "A1.01", "A1.2", "A1.1", "B2.3"]) {
    assert.ok(invalid.problems.some(problem => problem.includes(id)), id);
  }

  const baseline = "baseline (inferred, 22 Dec 2026)";
  const claims = rows + "\n- F10.3 | " + baseline;
  const unverified = scoreOf(card, claims);
  assert.equal(unverified.met, 3);
  assert.equal(unverified.inferred, 1);
  assert.equal(unverified.verified, 0);
  const checked = new Map([["A1.1", "test: pickup"], ["B2.1", "out/old.png"], ["F10.3", baseline]]);
  assert.equal(scoreOf(card, claims, checked).verified, 1);
  assert.equal(scoreOf(card, "- A1.1 | " + baseline).problems.length, 1);
  assert.equal(scoreOf(card, "- F10.3 | baseline").problems.length, 1);
});

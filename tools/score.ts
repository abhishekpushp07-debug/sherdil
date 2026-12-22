import { readFileSync } from "node:fs";

type Scorecard = {
  factors: readonly { id: string; crit: readonly string[]; base: readonly number[] }[];
};

const baseline = "baseline (inferred, 22 Dec 2026)";

// The guide counts recorded rows. Only evidence independently checked for the
// current build can contribute to verified coverage.
export function scoreOf(card: Scorecard, text: string, checked?: ReadonlyMap<string, string>) {
  const criteria = new Map<string, boolean>();
  const groups: Record<string, number> = {};
  for (const { id, crit, base } of card.factors) {
    groups[id.charAt(0)] = 0;
    for (let i = 1; i <= crit.length; i++) criteria.set(`${id}.${i}`, base.includes(i));
  }

  const counted = new Set<string>();
  const problems: string[] = [];
  let inferred = 0;
  let verified = 0;
  for (const raw of text.split("\n")) {
    const line = raw.trim();
    if (!line || line.startsWith("#")) continue;
    const match = /^-\s+([^\s|]+)\s*\|(.*)$/.exec(line);
    if (!match) {
      problems.push(`Malformed score entry: ${line}`);
      continue;
    }
    const id = match[1]!;
    const evidence = match[2]!.trim();
    if (!criteria.has(id)) problems.push(`Unknown criterion: ${id}`);
    else if (counted.has(id)) problems.push(`Duplicate criterion: ${id}`);
    else if (!evidence) problems.push(`Missing evidence: ${id}`);
    else if (/^baseline\b/i.test(evidence) && (evidence !== baseline || !criteria.get(id))) {
      problems.push(`Invalid baseline: ${id}`);
    } else {
      counted.add(id);
      const group = id.charAt(0);
      groups[group] = groups[group]! + 1;
      if (evidence === baseline) inferred++;
      else if (checked?.get(id) === evidence) verified++;
    }
  }
  return { met: counted.size, total: criteria.size, groups, problems, inferred, verified };
}

if (import.meta.main) {
  const card: Scorecard = JSON.parse(readFileSync("design2/scorecard.json", "utf8"));
  const score = scoreOf(card, readFileSync("docs/v2/SCORE.md", "utf8"));
  if (score.problems.length) {
    for (const problem of score.problems) console.error(problem);
    process.exitCode = 1;
  } else {
    console.log(`met ${score.met} / ${score.total} (guide count, includes inferred entries)`);
    console.log(`inferred ${score.inferred} / ${score.total}`);
    console.log(`verified ${score.verified} / ${score.total}`);
    for (const [group, count] of Object.entries(score.groups)) console.log(`${group}: ${count}`);
  }
}

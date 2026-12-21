export type Problem = { table: string; id: string | number; message: string };

export function formatProblem(problem: Problem): string {
  return `${problem.table}[${problem.id}]: ${problem.message}`.replace(/[\r\n]+/g, ' ');
}

export function validateAll(): Problem[] {
  return [];
}

function main(): void {
  const problems = validateAll();
  for (const problem of problems) console.log(formatProblem(problem));
  if (problems.length) process.exitCode = 1;
}

if (import.meta.main) main();

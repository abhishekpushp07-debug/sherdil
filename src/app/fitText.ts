type Measure = (text: string, size: number) => number;

export function fitText(measure: Measure, text: string, width: number, size: number): { size: number; lines: string[] } {
  const minimum = size * 0.8;
  let fitted = size;
  while (fitted > minimum && measure(text, fitted) > width) fitted = Math.max(minimum, fitted - 1);
  return { size: fitted, lines: [text] };
}

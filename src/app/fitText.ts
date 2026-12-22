type Measure = (text: string, size: number) => number;

let segmenter: Intl.Segmenter | undefined;

function graphemes(word: string): string[] {
  if (typeof Intl.Segmenter === 'function') {
    segmenter ??= new Intl.Segmenter(undefined, { granularity: 'grapheme' });
    return Array.from(segmenter.segment(word), ({ segment }) => segment);
  }
  return word.match(/\P{Mark}\p{Mark}*|\p{Mark}+/gu) ?? [];
}

export function fitText(measure: Measure, text: string, width: number, size: number): { size: number; lines: string[] } {
  const minimum = size * 0.8;
  let fitted = size;
  let measured = measure(text, fitted);
  while (fitted > minimum && measured > width) {
    const smaller = Math.max(minimum, fitted - 1);
    if (smaller === fitted) break;
    fitted = smaller;
    measured = measure(text, fitted);
  }
  if (measured <= width) return { size: fitted, lines: [text] };

  const fits = (value: string) => measure(value, fitted) <= width;
  const lines: string[] = [];
  let line = '';
  for (const word of text.trim().split(/\s+/)) {
    if (line) {
      const joined = `${line} ${word}`;
      if (fits(joined)) {
        line = joined;
        continue;
      }
      lines.push(line);
      line = '';
    }
    if (fits(word)) {
      line = word;
      continue;
    }
    for (const grapheme of graphemes(word)) {
      if (line && !fits(line + grapheme)) {
        lines.push(line);
        line = '';
      }
      line += grapheme;
    }
  }
  if (line || !lines.length) lines.push(line);
  return { size: fitted, lines };
}

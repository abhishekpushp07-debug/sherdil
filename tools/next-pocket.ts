export function nextPocket(text: string): string | undefined {
  const id = /^- \[ \] (P\d{3}\.\d{2})(?=\s|$)/m.exec(text)?.[1];
  if (!id) return undefined;

  const headings = [...text.matchAll(/^#{1,6}[ \t]+.*$/gm)];
  const block = headings.findIndex(([heading]) => /^###[ \t]+(P\d{3}\.\d{2})(?=\s|$)/.exec(heading)?.[1] === id);
  if (block < 0) return undefined;
  return text.slice(headings[block]!.index, headings[block + 1]?.index).trimEnd();
}

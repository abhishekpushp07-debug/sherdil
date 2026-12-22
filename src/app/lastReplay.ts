// Only the latest completed run lives here. Reloading the page clears it.
let latest: string | undefined;

export function keepLastReplay(text: string): void {
  latest = text;
}

export function lastReplay(): { kind: 'none' } | { kind: 'some'; text: string } {
  return latest === undefined ? { kind: 'none' } : { kind: 'some', text: latest };
}

/** Fixed-step timing state, with a bank in seconds and a frame timestamp in milliseconds. */
export type Loop = {
  readonly bank: number;
  readonly last: number | null;
  readonly paused: boolean;
  readonly speed: number;
};

export function loopNew(): Loop {
  return { bank: 0, last: null, paused: false, speed: 1 };
}

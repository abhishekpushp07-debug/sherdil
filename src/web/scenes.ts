export type Frame = (tick: number) => { seed: number; tick: number };
type OpenScene = (canvas: HTMLCanvasElement, seed: number) => Promise<Frame>;

const card: OpenScene = async (canvas, seed) => {
  const ctx = canvas.getContext('2d')!;
  return tick => {
    ctx.fillStyle = '#142236';
    ctx.fillRect(0, 0, canvas.width, canvas.height);
    ctx.fillStyle = '#ffffff';
    ctx.font = 'bold 56px monospace';
    ctx.textAlign = 'center';
    ctx.fillText(`seed ${seed} tick ${tick}`, canvas.width / 2, 175, canvas.width - 24);
    ['#ff0000', '#00ff00', '#0000ff'].forEach((color, i) => {
      ctx.fillStyle = color;
      ctx.fillRect(150 + i * 200, 250, 100, 100);
    });
    return { seed, tick };
  };
};

export const scenes = new Map<string, OpenScene>([['card', card]]);

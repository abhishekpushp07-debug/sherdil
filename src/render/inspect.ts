import { disc, line, type Ctx } from './primitives.ts';

// These symbols work in all three scripts. The active touch area is the
// whole picture. Keep its controls away from the face, rifle and wallet.
export function inspectionMark(c: Ctx, close: boolean, zoom: number) {
  const ink = '#ffda92', glass = '#0b1d29e6';
  c.save();
  if (zoom>0) {
    // Blend the cropped shoulders into the navy menu below the live panel.
    const edge = c.createLinearGradient(0,494,0,600);
    edge.addColorStop(0,'#0b1d2900');
    edge.addColorStop(.46,'#0b1d2954');
    edge.addColorStop(1,'#0b1d29');
    c.save();
    c.globalAlpha *= zoom;
    c.fillStyle = edge;
    c.fillRect(0,494,720,106);
    c.restore();
  }
  c.lineCap = 'round';
  disc(c,651,522,41,glass,'#c9b58c',2);
  disc(c,646,517,16,'transparent',ink,4);
  line(c,658,529,671,542,ink,6);
  line(c,638,517,654,517,ink,3);
  if (!close) line(c,646,509,646,525,ink,3);
  if (close) {
    for (const sign of [-1,1]) {
      const x = 360+sign*306;
      disc(c,x,328,29,glass);
      for (const dy of [-13,13]) line(c,x+sign*6,328,x-sign*6,328+dy,ink,4);
    }
  }
  c.restore();
}

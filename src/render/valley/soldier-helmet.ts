import type { Bone } from 'three';
import type { HelmetId } from '../look.ts';
import type { Point, Tailor } from './soldier-mesh.ts';

// Two families of parallel cuts through an ellipsoid. Each cord follows the
// crown right down to its retaining band, with alternate strands raised.
function net({ tape, detail }: Tailor, head: Bone) {
  const strands = detail ? 6 : 4, steps = detail ? 10 : 5;
  const width = detail ? .043 : .055;
  for (const side of [-1,1]) {
    for (let i = 0; i < strands; i++) {
      const offset = (2*i+1)/strands-1, r = Math.sqrt(1-offset*offset);
      const line: Point[] = [];
      for (let k = 0; k <= steps; k++) {
        const a = (k/steps-.5)*Math.PI, t = r*Math.sin(a);
        const lift = (detail ? 1.027 : 1.056) + side*.006*Math.cos(i*Math.PI + t*strands*Math.PI/2);
        // Bury the loose ends beneath the eight-sided squad band.
        const end = !detail && (k === 0 || k === steps);
        const s = (end ? .88 : lift)*Math.SQRT1_2;
        line.push([.121*s*(t + side*offset), .192+.107*lift*r*Math.cos(a), .147*s*(side*t-offset)]);
      }
      tape(head,side < 0 ? 0x5a5338 : 0x776b46,line,[side*.085*width,0,-.104*width],true);
    }
  }
}

// Stow the glacier goggles on their own dark elastic above the ballistic
// glasses. The stepped rims sit proud of the glass to keep snow off it.
function goggles({ detail, lathe, loft, tube }: Tailor, head: Bone) {
  const rubber = 0x252722, rim = 0x666659, glass = 0x253f47;
  if (detail) {
    loft(head,0x3c3e36,[[.201,.12,.147],[.207,.129,.159],
      [.231,.124,.152],[.235,.112,.137]],1,false,20,'band');
    tube(head,rubber,[-.016,.226,-.155],[.016,.226,-.155],.008);
    for (const x of [.022, .033]) tube(head,rim,[x,.208,.157],[x,.232,.149],.0027,4);
  } else {
    loft(head,rubber,[[.218,.132,.161],[.235,.124,.149]],1,false,8);
  }
  for (const side of [-1,1]) {
    const x = side*.045;
    lathe(head,.224,detail ? [
      [.082,.031,rubber],[.135,.039,rubber],[.15,.039,0x424539],[.158,.036,rim],
      [.159,.031,0x171914],[.154,.028,0x304d53],[.157,0,glass],
    ] : [[.086,.034,rubber],[.158,.039,rubber],[.156,.031,0x59787d],[.155,0,glass]],x);
    if (detail) {
      tube(head,0xadc6c6,[x-.018,.235,-.156],[x-.006,.243,-.156],.0017,4);
      tube(head,rim,[side*.078,.224,-.125],[side*.091,.222,-.112],.007);
    }
  }
}

function stripe({ detail, tape }: Tailor, head: Bone) {
  const steps = detail ? 16 : 10, line: Point[] = [];
  for (let k = 0; k <= steps; k++) {
    const a = (k/steps-.5)*Math.PI;
    line.push([0,.192+.109*Math.cos(a),-.151*Math.sin(a)]);
  }
  tape(head,0xe3b954,line,[-.046,0,0]);
}

// Trade covered sections of the dome for the visible attachments. In the
// squad silhouette the identification band already hides the lower third.
export function crown(cut: Tailor, head: Bone, tint: number, style: HelmetId = 'standard') {
  const { detail, loft } = cut;
  const snow = style === 'snowcover', gold = style === 'gold';
  const fitted = style !== 'standard', camouflage = !snow && !gold;
  const colour = snow ? 0xf5f8f8 : gold ? 0xd9b765 : tint;
  const surface = gold ? 'brushed' : snow;
  if (detail) {
    const steps = fitted ? 7 : 9;
    const dome: Point[] = [[.146,.109,.131],[.161,.121,.15],[.192,.121,.147]];
    for (let k = 1; k <= steps; k++) {
      const a = k*Math.PI/(2*steps);
      dome.push([.192+.107*Math.sin(a),.121*Math.cos(a),.147*Math.cos(a)]);
    }
    loft(head,colour,dome,1,camouflage ? 'cover' : false,fitted ? 24 : 32,surface);
  } else if (fitted) {
    loft(head,colour,[[.164,.103,.127],[.219,.115,.142],[.26,.096,.118],
      [.288,.057,.069],[.299,0,0]],.93,camouflage,10,surface);
  } else {
    loft(head,tint,[[.147,.109,.131,.008],[.164,.119,.15,-.004],[.203,.12,.146],
      [.235,.111,.136],[.26,.095,.118],[.281,.071,.087],[.296,.037,.045],[.299,0,0]],.93,true,12);
  }
  switch (style) {
    case 'standard': return;
    case 'net': return net(cut,head);
    case 'stripe': return stripe(cut,head);
    case 'goggles': return goggles(cut,head);
    case 'snowcover':
    case 'gold': {
      // Above the elastic, fold the canvas hem or roll a narrow brass lip.
      // Undyed canvas uses the pack atlas, independent of camouflage.
      const y = detail ? .211 : .226;
      loft(head,snow ? 0xc4cbd0 : 0xc3a866,[[y-.008,.119,.146],[y,.125,.154],
        [y+(snow ? .005 : .002),.124,.152],[y+.009,.111,.137]],1,false,detail ? 24 : 10,snow);
      if (gold && detail) {
        for (const x of [-.017,.017]) {
          cut.tube(head,0xe9ce8b,[x,.194,-.157],[x,.194,-.162],.004);
        }
      }
    }
  }
}

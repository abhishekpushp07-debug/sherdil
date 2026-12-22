import { Color } from 'three';
import type { SoldierLook } from '../draw.ts';
import type { HelmetId } from '../look.ts';
import { crown } from './soldier-helmet.ts';
import type { Point, Tailor } from './soldier-mesh.ts';
import type { Rig, Role } from './soldier.ts';

export { fabric, snowFabric } from './soldier-fabric.ts';

const edge = 0xafa079, seam = 0x3e3c30, dark = 0x282923, rubber = 0x272622;
const weathered = { olive: 0x797b59, canvas: 0x97875e, web: 0x9d9068 };
const plain = { olive: 0x545840, canvas: 0x68674e, web: 0x726b4f };

export type Cloth = { olive: number; canvas: number; web: number; body?: number; snow?: boolean; helmet?: HelmetId; finish?: number; patch?: boolean };

// Dye the individual fabrics before sewing. Skin, leather, buckles and
// the saathi identification bands keep their original colours.
export function fieldCloth(look: SoldierLook | undefined, detail: boolean): Cloth | undefined {
  if (!look) return;
  const body = new Color(look.body), trim = new Color(look.dark);
  const cloth = detail ? weathered : plain, helmet = look.helmet ?? 'standard';
  const gun = look.gun ? new Color(look.gun).getHex() : 0x22262b;
  const kit = { helmet, patch: !!look.patch, ...(gun === 0x22262b ? {} : { finish: gun }) };
  if (body.getHex() === 0x4f6b3a && trim.getHex() === 0x34482a) {
    return helmet === 'standard' && !kit.patch && kit.finish === undefined ? undefined : { ...cloth, ...kit };
  }
  // The two parade trims are brighter than the fabric. Use them on webbing only.
  if (trim.r > body.r) {
    return { ...cloth, ...kit, web: trim.lerp(new Color(cloth.web),.42).getHex() };
  }
  const snow = Math.min(body.r,body.g,body.b) > .6;
  const canvas = body.clone().lerp(trim,.37);
  return { body: body.getHex(), olive: trim.getHex(), canvas: canvas.getHex(), web: canvas.lerp(trim,.54).getHex(), snow, ...kit };
}

// A continuous polycarbonate visor. The low reflected ridge breaks against
// a thin band of dawn sky. Darken the wrap under the helmet and at the ears.
function visor({ panel }: Tailor, head: Rig['head']) {
  const ridge = [.08,.03,.05,-.015,.035,-.02,.07,-.03,.09,.015,-.105,-.02,.025,.12,-.015,.02,-.055,.015,.04,-.01,.07];
  const bands = [
    [0,.023,0x141716],[.01,.004,0x2b2d28],[.065,.001,0x515049],[.103,.002,0x0f1414],
    [.125,.003,0x142126],[.24,.001,0x32414a],[.32,.001,0x101e28],
    [.408,.0004,0x243747],[.434,.0004,0x101921],[.46,.0004,0x728998],
    [.705,.001,0x405f73],[.88,.002,0x192b39],[.906,.001,0x151714],
    [.96,.001,0x656455],[1,.019,0x171815],
  ] as const;
  panel(head,20,bands.length-1,(i,j) => {
    const t = i/10-1, x = .097*Math.sin(t*1.2)/Math.sin(1.2);
    const [level, inset, tint] = bands[j]!;
    const peak = ridge[i]!;
    const h = level + (j === 6 ? peak*.3 : j >= 7 && j <= 9 ? peak : 0);
    const bottom = .102 + .023*Math.exp(-x*x*3100) + .01*t**4;
    const y = bottom + (.158 - .005*t*t - bottom)*h;
    const z = -.137 + .064*t*t + inset + .003*(2*h-1)**2;
    const snow = j === 7 && peak > .03;
    const dawn = j === 9 && t > .15 && t < .6;
    return [x,y,z,snow ? 0x57717c : dawn ? 0xb09476 : tint,1.1 - .72*t*t];
  });
}

function helmet(cut: Tailor, { head }: Rig, role: Role, cloth: Cloth, band?: number, commander = false) {
  const { loft, pad, tube, tape, lens, detail } = cut;
  const { olive, canvas, web } = cloth;
  // High collar, wrapped lower face and anti-glare goggles.
  loft(head, seam, [[-0.06,0.114,0.102],[-0.01,0.098,0.108],[0.048,0.1,0.111],[0.056,0,0]],0.93,true);
  loft(head, canvas, [[0.014,0.09,0.094,-0.019],[0.046,0.089,0.12,-0.019],
    [0.066,0.085,0.115,-0.016],[0.08,0.088,0.12,-0.013],[0.104,0.083,0.113,-0.011],
    [0.115,0.067,0.113,-0.009],[0.127,0.036,0.112,-0.007],[0.13,0,0]],0.86,true);
  if (detail) {
    // Turned gaiter folds sit under the ear cups, tucking the ends of the chin straps.
    loft(head,olive,[[.002,.098,.113,-.005],[.011,.105,.121,-.009],[.027,.101,.112,-.012],
      [.034,.105,.119,-.015],[.049,.098,.119,-.013],[.057,.102,.12,-.012],
      [.076,.097,.115,-.007],[.11,.095,.107],[.147,.089,.099]],.94,true,24);
    loft(head,seam,[[.114,.097,.111],[.123,.1,.113],[.143,.101,.113],[.16,.097,.111]],1,false,24,true);
    visor(cut,head);
  } else loft(head,dark,[[.117,.093,.107],[.148,.093,.107]]);
  for (const side of [-1,1]) {
    if (!detail) pad(head, rubber,[side*0.041,0.137,-0.093],[0.093,0.063,0.051],true);
    if (detail) {
      // Tuck the goggle elastic under the ear cups. Each end of the lens
      // seats in a rubber clip around a small metal pivot.
      tape(head,0x55564c,[[side*.099,.13,-.071],
        [side*.105,.131,-.047],[side*.105,.131,-.024]],[0,-side*.026,0]);
      pad(head,rubber,[side*.098,.131,-.071],[.012,.041,.014],false,6);
      tube(head,0x82806a,[side*.102,.131,-.071],[side*.106,.131,-.071],.0038,5);
      pad(head,dark,[side*0.095,0.114,0.008],[0.04,0.089,0.078],true,8);
      pad(head,olive,[side*0.104,0.114,0.008],[0.041,0.076,0.065],true);
      tape(head,seam,[[side*.069,.025,-.098],[side*.084,.054,-.082],
        [side*.098,.087,-.042],[side*.1,.123,-.025]],[0,0,side*.019]);
    } else if (role === 'foe' || role === 'heavy') {
      lens(head, side);
      tube(head, dark, [side*.009,.159,-.12], [side*.072,.159,-.113], .003);
      pad(head, rubber, [side*.094,.123,.005], [.029,.072,.068], true);
    } else pad(head,0x303e3e,[side*.041,.138,-.1],[.082,.046,.048],true);
  }
  if (commander) {
    // Plain russet service cap. The crown flares over the band, with a low
    // curved leather peak that stays clear of the goggles as the head turns.
    loft(head,0x703a2b,[[.15,.103,.122],[.16,.112,.132],[.19,.112,.131],
      [.207,.108,.125]],.95,false,14,'band');
    loft(head,0xb45136,[[.19,.107,.126],[.202,.119,.139,-.004],[.244,.131,.157,-.017],
      [.254,.13,.156,-.018],[.262,.122,.144,-.018]],.96,false,14,true);
    loft(head,0xa34f37,[[.262,.122,.144,-.018],[.266,.114,.14,-.018],[.274,0,0,-.011]],.96,false,14);
    loft(head,0x432c26,[[.146,0,0,-.181],[.151,.072,.032,-.18],[.173,.098,.072,-.125],
      [.18,.091,.044,-.114],[.183,0,0,-.105]],.78,false,12);
    return;
  }
  if (role === 'foe') {
    loft(head,0x4e3930,[[0.144,0.103,0.126],[0.183,0.107,0.129],[0.239,0.09,0.11],
      [0.278,0.049,0.065],[0.291,0,0]]);
    loft(head,0x573f32,[[.157,.106,.132],[.165,.111,.136],[.196,.11,.133]],1,false,12,'band');
    loft(head,0x392e26,[[.167,.093,.068,-.106],[.175,.083,.071,-.106],[.178,0,0,-.106]],.76,false,12);
    loft(head,cloth.olive,[[.013,.106,.115,-.005],[.03,.111,.13,-.007],[.042,.106,.12,-.013],
      [.058,.105,.128,-.007],[.092,.094,.122,-.006],[.116,.093,.111]],.88,true,12);
    return;
  }
  const tint = role === 'heavy' ? 0x464953 : cloth.body ?? (detail ? 0x929368 : 0x77785a);
  crown(cut,head,tint,cloth.helmet);
  loft(head,dark,[[0.149,0.119,0.145,-0.002],[0.157,0.124,0.151,-0.004],[0.166,0.121,0.152,-0.004]],1,false,detail ? 32 : 8);
  if (band !== undefined) {
    // The helmet wrap stays visible from behind the rolled bedding.
    loft(head,band,[[.163,.122,.153],[.172,.132,.162],[.219,.131,.16],
      [.226,.116,.148]],1,false,8,'band');
  } else loft(head,role === 'ally' ? 0xbcad7d : web,[[0.18,0.129,0.158],[0.207,0.128,0.156]],1,false,detail ? 32 : 8,detail ? 'band' : false);
  if (!detail) return;
  if (cloth.helmet !== 'goggles') pad(head,seam,[0,0.195,-0.15],[0.054,0.049,0.019]);
  pad(head,dark,[0,0.192,0.148],[0.092,0.039,0.034]);
  pad(head,olive,[0,0.192,0.16],[0.071,0.031,0.02]);
  for (const s of [-1,1]) {
    pad(head,seam,[s*0.121,0.184,0],[0.017,0.032,0.115]);
    for (const z of [-0.035,0.035]) tube(head,edge,[s*0.126,0.184,z],[s*0.132,0.184,z],0.006);
    if (cloth.helmet !== 'net' && cloth.helmet !== 'goggles') {
      const binding: Point[] = [];
      for (let k = 0; k <= 12; k++) {
        const a = (k/12-.5)*Math.PI;
        binding.push([s*.057,.192+.094*Math.cos(a),-.13*Math.sin(a)]);
      }
      tape(head,cloth.helmet === 'snowcover' ? 0xe4e6e0 : web,binding,[-.009,0,0]);
    }
    tape(head,canvas,[[s*.079,.078,.048],[s*.088,.111,.041],[s*.096,.152,.046],[s*.108,.206,.066]],[0,0,s*.025]);
    tape(head,dark,[[s*.11,.159,.067],[s*.124,.155,.028],[s*.126,.155,-.022],[s*.116,.158,-.059]],[0,s*.012,0]);
    pad(head,dark,[s*.125,.117,.01],[.009,.051,.05],true,8);
    tube(head,olive,[s*.129,.115,.013],[s*.134,.115,.013],.016,10);
    tube(head,seam,[s*.132,.115,.013],[s*.136,.115,.013],.009,8);
    for (const z of [-.019,.003,.024]) pad(head,dark,[s*.13,.184,z],[.005,.016,.011],false,4);
    if (s > 0) {
      tube(head,seam,[.107,.082,-.015],[.109,.082,-.081],.0035);
      tube(head,seam,[.109,.082,-.081],[.073,.064,-.114],.0035);
      tube(head,rubber,[.073,.064,-.114],[.049,.061,-.122],.008);
    }
  }
}

function fieldPack({ loft, tube, tape, pad }: Tailor, chest: Rig['chest'], cloth: Cloth) {
  const bag = cloth.body === undefined ? 0x86815d : cloth.canvas;
  const binding = cloth.body === undefined ? 0xb3a477 : cloth.web;
  const roll = cloth.body ?? 0xb6a47b;
  // Gather the bottom hem under the load. The flap flares out below the bedroll.
  loft(chest,bag,[[.001,0,0,.21],[.016,.134,.078,.216],[.052,.158,.097,.218],
    [.106,.163,.096,.219],[.142,.159,.092,.216],[.246,.157,.091,.217],
    [.275,.161,.096,.219],[.29,.167,.1,.221],[.327,.159,.088,.215],
    [.347,0,0,.208]],.59,false,12,true);
  loft(chest,cloth.body ?? 0x777655,[[.02,0,0,.292],[.032,.124,.045,.298],
    [.058,.142,.057,.303],[.118,.139,.053,.301],[.134,.122,.044,.299],
    [.149,0,0,.293]],.5,false,8,true);
  tape(chest,seam,[[-.131,.111,.322],[-.103,.111,.344],[0,.107,.357],
    [.103,.111,.344],[.131,.111,.322]],[0,.012,0]);
  tape(chest,seam,[[-.149,.282,.27],[-.112,.279,.307],[-.047,.276,.317],
    [.047,.276,.317],[.112,.279,.307],[.149,.282,.27]],[0,.013,0]);
  tube(chest,roll,[-.19,.372,.235],[.19,.372,.235],.074,10,true);
  for (const s of [-1,1]) {
    const x = s*.089;
    tube(chest,bag,[s*.188,.372,.235],[s*.194,.372,.235],.05,8,true);
    tape(chest,binding,[[x,.019,.311],[x,.047,.352],[x,.12,.351],[x,.151,.308],
      [x,.233,.307],[x,.286,.32],[x,.334,.302],[x,.372,.314],
      [x,.421,.298],[x,.447,.263],[x,.447,.207],[x,.419,.17],[x,.367,.155],
      [x,.316,.177]],[-.039,0,0]);
    pad(chest,dark,[x,.218,.308],[.054,.044,.018]);
    tube(chest,edge,[x-.021,.228,.321],[x+.021,.228,.321],.004,3);
    tape(chest,cloth.web,[[s*.102,.204,.29],[s*.15,.203,.257],[s*.164,.202,.217],
      [s*.15,.201,.165],[s*.12,.2,.139]],[0,s*.025,0]);
  }
}

function pack(cut: Tailor, { chest, hips, load }: Rig, role: Role, cloth: Cloth) {
  const { loft, pad, tube, tape, detail } = cut;
  const { olive, canvas, web } = cloth;
  // Carrier, belt and paired shoulder straps.
  loft(chest, role === 'foe' ? 0x5f4031 : role === 'heavy' ? 0x36383c : olive, [[0.021,0.18,0.138],[0.085,0.182,0.144],[0.26,0.206,0.15],
    [0.367,0.197,0.141],[0.409,0.143,0.114],[0.42,0,0]],0.69,false,detail ? 20 : 8,detail || role === 'ally');
  loft(hips, seam, [[0.042,0.195,0.142],[0.104,0.193,0.142]],0.8,false,detail ? 20 : 8,detail);
  if (!detail || !load) {
    if (role === 'ally') {
      fieldPack(cut,chest,cloth);
    } else if (role === 'heavy') {
      pad(chest,0x37393a,[0,0.212,0.198],[0.392,0.442,0.161]);
      pad(chest,0x56534d,[0,0.227,-0.138],[0.324,0.333,0.084]);
    }
    for (const s of [-1,1]) {
      if (role === 'foe' || role === 'heavy') {
        const z = role === 'heavy' ? -.188 : -.191;
        tape(chest, role === 'heavy' ? 0x575949 : 0x765643,
          [[s*.123,.408,.073],[s*.125,.457,.003],[s*.122,.444,-.071],
           [s*.117,.354,-.138],[s*.11,.253,z],[s*.11,.153,z],[s*.109,.092,z+.003]],[s*.035,0,0]);
        pad(chest, dark, [s*.116,.333,-.153], [.049,.052,.017]);
        tube(chest, 0x8c8669, [s*.094,.326,-.164], [s*.136,.326,-.164], .006,4);
        tape(chest, seam, [[s*.019,.221,z],[s*.051,.224,z-.004],[s*.119,.224,z-.005],[s*.142,.22,z]],[0,-s*.025,0]);
      }
      pad(chest,role === 'foe' ? 0x734433 : web,[s*0.08,0.167,-0.153],[0.132,0.167,0.061]);
      tube(chest,web,[s*0.124,0.39,0.09],[s*0.126,0.417,-0.072],0.036);
    }
    return;
  }
  pad(hips,dark,[0,0.072,-0.144],[0.087,0.054,0.022]);
  for (const s of [-1,1]) {
    const over: Point[] = [[s*.138,.344,.145],[s*.14,.416,.104],[s*.141,.448,.043],
      [s*.138,.452,-.01],[s*.135,.44,-.072],[s*.128,.402,-.115],[s*.123,.329,-.151],[s*.123,.292,-.16]];
    tape(chest,web,over,[-.068,0,0]);
    for (const y of [.122,.176,.23,.284]) {
      const w = .188 + (y-.122)*.126;
      tape(chest,olive,[[s*(w-.041),y,.134],[s*(w-.006),y,.091],[s*(w+.005),y,.046],
        [s*(w+.008),y,-.003],[s*(w+.004),y,-.058],[s*(w-.006),y,-.094],[s*(w-.041),y,-.135]],[0,s*.035,0]);
    }
    pad(chest,web,[s*0.123,0.241,-0.144],[0.067,0.167,0.032],true);
    pad(chest,seam,[s*0.123,0.302,-0.158],[0.065,0.043,0.021]);
    const pouch = s < 0 ? load.left : load.right;
    pad(pouch,olive,[s*0.194,0.048,0.042],[0.075,0.145,0.119],true);
    pad(pouch,web,[s*0.221,0.068,0.042],[0.031,0.058,0.122],true);
    tape(pouch,canvas,[[s*.227,.002,.044],[s*.237,.057,.044],[s*.236,.088,.044],[s*.219,.109,.044]],[0,0,s*.027]);
    tube(pouch,dark,[s*.233,.045,.043],[s*.242,.045,.043],.007);
  }
  for (const x of [-0.092,0,0.092]) {
    pad(chest,seam,[x,0.163,-0.166],[0.079,0.185,0.05]);
    pad(chest,canvas,[x,0.136,-0.176],[0.084,0.146,0.065],true);
    pad(chest,web,[x,0.192,-0.198],[0.083,0.052,0.03],true);
  }
  const bag = load.pack, strap = cloth.body !== undefined ? web : 0x8e855b;
  pad(bag,olive,[0,0.207,0.199],[0.345,0.474,0.189],true);
  // Taper the loaded face under the lid and turn the top hem out over it.
  loft(bag,cloth.body !== undefined ? olive : 0x67644a,[[.038,.135,.043,.273],[.137,.145,.051,.278],
    [.159,.146,.048,.279],[.194,.156,.055,.284],[.247,.157,.058,.284],
    [.312,.152,.052,.282],[.339,.137,.045,.274],[.393,.123,.038,.273]],.57,false,16,true);
  loft(bag,cloth.body ?? 0x93835c,[[.316,.138,.072,.259],[.323,.163,.092,.255],
    [.335,.17,.098,.255],[.347,.168,.095,.252],[.359,.17,.097,.251],
    [.388,.168,.095,.251,-.002],[.402,.16,.088,.253,-.005],
    [.426,.161,.082,.249,-.004],[.447,.137,.065,.245],[.455,.092,.043,.24],
    [.456,0,0,.238]],.61,false,16,true);
  // A partly full lower pocket gathers beneath the zipper and bulges at the base.
  loft(bag,olive,[[.004,0,0,.313],[.011,.123,.048,.321],[.031,.147,.063,.328],
    [.053,.152,.067,.328],[.067,.147,.065,.326],[.079,.15,.064,.326,.004],
    [.088,.148,.061,.326,-.003],[.097,.15,.067,.327,-.004],
    [.116,.143,.062,.329,-.002],[.125,.137,.057,.328],[.142,.15,.064,.327],
    [.157,.142,.05,.322],[.164,.115,.039,.308]],.57,false,16,true);
  for (const s of [-1,1]) {
    pad(bag,web,[s*0.164,0.155,0.219],[0.097,0.239,0.148],true);
    pad(bag,olive,[s*0.17,0.237,0.218],[0.094,0.075,0.15],true);
    tape(bag,strap,[[s*.091,.144,.343],[s*.091,.177,.348],[s*.089,.25,.35],
      [s*.089,.296,.349],[s*.089,.341,.354],[s*.089,.389,.346],[s*.089,.425,.332],
      [s*.082,.449,.297],[s*.08,.456,.254]],[-.04,0,0]);
    tape(bag,seam,[[s*.2,.232,.16],[s*.209,.23,.192],[s*.216,.231,.252],[s*.195,.232,.288]],[0,-s*.009,0]);
    for (const z of [.18,.26]) tube(bag,dark,[s*.217,.225,z],[s*.224,.225,z],.005);
    tape(bag,canvas,[[s*.14,.145,.311],[s*.202,.15,.281],[s*.216,.155,.255],
      [s*.222,.161,.214],[s*.212,.166,.166],[s*.167,.174,.129]],[0,s*.027,0]);
    tape(bag,seam,[[s*.109,.345,.321],[s*.157,.345,.3],[s*.168,.344,.245],
      [s*.167,.343,.208],[s*.16,.341,.168]],[0,s*.012,0]);
  }
  // Raised attachment loops between narrow bar tacks. Only their outward faces show.
  for (const y of [.187,.228,.269,.31]) {
    const z = .34 + .005 * Math.sin((y-.19)*26);
    tape(bag,cloth.body !== undefined ? canvas : 0x928860,[[-.134,y,z-.029],[-.09,y,z-.003],[-.051,y,z],
      [-.025,y-.002,z+.009],[0,y,z],[.027,y-.002,z+.009],[.051,y,z],
      [.09,y,z-.003],[.134,y,z-.029]],[0,.024,0]);
    for (const x of [-.051,0,.051]) {
      tape(bag,seam,[[x,y-.013,z+.002],[x,y+.013,z+.002]],[-.005,0,0]);
    }
  }
  for (const s of [-1,1]) {
    const x = s*0.089;
    // The return ends turn through the sliders, one adjusted a little longer.
    for (const y of [.292,.329]) pad(bag,dark,[x,y,.355],[.046,.014,.015]);
    pad(bag,seam,[x,.311,.354],[.042,.034,.017]);
    tape(bag,web,[[x+s*.008,.24+s*.015,.356],[x,.283,.368],
      [x,.301,.366],[x,.319,.364]],[-.027,0,0]);
    tube(bag,edge,[x-.017,.322,.364],[x+.017,.322,.364],.002);
    tape(bag,strap,[[x,.016,.364],[x,.039,.39],[x,.08,.39],[x,.117,.392],
      [x,.142,.394],[x,.158,.37],[x,.167,.351],[x,.179,.347]],[-.039,0,0]);
    pad(bag,dark,[x,.062,.398],[.047,.03,.014]);
    tape(bag,web,[[x,.033,.393],[x,.051,.409],[x,.068,.406]],[-.031,0,0]);
    tube(bag,edge,[x-.018,.07,.407],[x+.018,.07,.407],.002);
    for (const y of [0.09,0.2]) pad(bag,seam,[s*0.212,y,0.221],[0.013,0.025,0.13]);
    for (const z of [0.18,0.26]) tube(bag,web,[s*0.213,0.064,z],[s*0.213,0.22,z],0.008);
    tube(bag,seam,[s*0.115,0.406,0.337],[s*0.115,0.39,0.342],0.009);
    tube(bag,web,[s*0.056,0.432,0.23],[s*0.046,0.476,0.25],0.011);
    tube(bag,edge,[s*.105,.169,.348],[s*.104,.276,.35],.0015);
    tube(bag,seam,[s*.111,.235,.34],[s*.118,.326,.338],.002);
    tube(bag,dark,[s*.104,.33,.342],[s*.115,.372,.35],.0028);
  }
  tube(bag,web,[-0.046,0.476,0.25],[0.046,0.476,0.25],0.011);
  for (const x of [-0.102,0.102]) {
    tube(bag,dark,[x,0.429,0.313],[x,0.422,0.34],0.006);
    tube(bag,web,[x,0.422,0.34],[x,0.392,0.354],0.004);
    tube(bag,seam,[x,0.048,0.394],[x*0.7,0.024,0.398],0.003);
  }
  const lip: Point[] = [[-.141,.126,.335],[-.133,.124,.362],[-.11,.125,.38],
    [-.067,.124,.388],[0,.122,.392],[.067,.124,.388],[.11,.125,.38],[.133,.124,.362],[.141,.126,.335]];
  tape(bag,dark,lip,[0,.014,0]);
  tape(bag,edge,lip.map(([x,y,z]) => [x,y+.009,z]),[0,.004,0]);
  tube(bag,edge,[-.062,.122,.392],[-.046,.122,.396],.004);
  tube(bag,dark,[-.05,.122,.4],[-.037,.082,.395],.004);
  const flap: Point[] = [[-.162,.348,.305],[-.132,.35,.333],[-.079,.346,.349],
    [0,.345,.352],[.079,.347,.349],[.132,.35,.333],[.162,.347,.305]];
  tape(bag,seam,flap,[0,.008,0]);
  tape(bag,web,flap.map(([x,y,z]) => [x,y+.006,z]),[0,.006,0]);
  pad(bag,0x575039,[0,.382,.346],[.09,.042,.009],true);
  tube(bag,dark,[-0.169,0.25,0.233],[-0.19,0.482,0.247],0.009);
  tube(bag,dark,[-0.19,0.48,0.247],[-0.196,0.651,0.257],0.0038);
}

function winterBoot({ loft, tape, tread, tube }: Tailor, foot: Rig['limbs'][number]['foot']) {
  tread(foot);
  loft(foot, rubber, [[-.07,0,0,-.065],[-.07,.065,.151,-.065],[-.044,.068,.154,-.065]], .63,false,12);
  // Scuffed heel counter and toe cap below the creased ankle and padded cuff.
  loft(foot, 0x695747, [[-.044,.068,.154,-.065],[-.037,.069,.155,-.065],
    [-.005,.063,.14,-.064]], .63,false,12,true);
  loft(foot, 0x887860, [[-.005,.063,.14,-.064],[.018,.061,.115,-.046],[.05,.058,.078],
    [.073,.066,.083],[.1,.062,.075]], .63,false,12,true);
  loft(foot, 0x655e50, [[.1,.062,.075],[.121,.074,.089],[.146,.069,.081],[.147,0,0]], .63,false,12,'band');
  tape(foot, 0x80725a, [[0,-.008,.078],[0,.07,.086],[0,.098,.078],[0,.135,.093]], [-.032,0,0]);
  for (const [y,z,nextY,nextZ] of [
    [.018,-.157,.034,-.116], [.034,-.116,.05,-.075], [.05,-.075,.073,-.08], [.073,-.08,.1,-.072],
  ] as const) {
    for (const s of [-1,1]) tube(foot, 0xa29278, [s*.031,y,z], [-s*.031,nextY,nextZ], .005,3);
  }
}

export function fieldGear(cut: Tailor, r: Rig, role: Role, band?: number, cloth: Cloth = cut.detail ? weathered : plain, commander = false) {
  helmet(cut, r, role, cloth, band, commander);
  pack(cut, r, role, cloth);
  const { loft, pad, tube, tape, detail } = cut;
  const { olive, canvas, web } = cloth;
  for (const { side: s, upperArm, forearm, thigh, shin, foot } of r.limbs) {
    const tab = cloth.patch && s < 0;
    if (role === 'heavy') {
      // Overlapping plates follow the upper arm rather than the vest.
      loft(upperArm,0x393e44,[[-.184,.091,.1,0,s*.042],[-.169,.113,.134,0,s*.04],
        [-.128,.11,.133,0,s*.04],[-.102,.111,.136,0,s*.041]],.78,true,10);
      loft(upperArm,0x4d545e,[[-.121,.117,.143,0,s*.038],[-.059,.126,.144,0,s*.035],
        [.015,.118,.126,0,s*.032],[.06,.082,.089,0,s*.02],[.075,0,0]],.85,true,10);
      loft(upperArm,0x2b313a,[[-.125,.118,.144,0,s*.038],[-.113,.12,.146,0,s*.037]],.78,false,10);
      if (commander) {
        // The forward arm lifts its plate a little higher under the vest tab.
        const x = s*.213, y = s < 0 ? .508 : .495, z = s < 0 ? -.144 : -.113;
        loft(r.chest,0x353234,[[.416,0,0,0,x],[y-.054,.068,.085,z+.093,x],
          [y-.014,.074,.085,z+.087,x],[y-.004,.07,.076,z+.091,x],[y,0,0,z+.091,x]],.49,false,10,true);
        tape(r.chest,0xdfb263,[[x,y-.043,z],[x,y-.016,z],
          [x,y-.002,z+.013],[x,y+.003,z+.063]],[.111,0,0]);
      }
    }
    else if (band !== undefined) {
      // Replace the shoulder patch with a soft woven sleeve, sharing the atlas.
      loft(upperArm,band,[[-.179,.089,.095],[-.119,.105,.109],
        [-.055,.095,.1]],1,false,tab ? 6 : 8,'band');
    } else if (role === 'foe') {
      const dye = cloth.body ?? 0x84543b;
      loft(upperArm,dye,[[-.192,.075,.085],[-.158,.088,.095],[-.079,.104,.108],
        [-.016,.097,.095],[.025,.081,.086]],.9,true,10);
      loft(upperArm,cloth.web,[[-.186,.083,.092],[-.171,.09,.097]],.92,false,10,true);
      tape(upperArm,cloth.web,[[s*.073,-.022,-.06],[s*.093,-.032,-.034],
        [s*.101,-.036,.02],[s*.079,-.041,.065]],[0,-s*.013,0]);
    } else pad(upperArm,olive,[s*.076,-.107,0],[.045,.146,.132],true,tab ? 10 : undefined);
    if (tab) cut.shoulderTab(upperArm);
    pad(thigh,olive,[s*0.091,-0.233,0],[0.068,0.183,0.181],true);
    pad(thigh,canvas,[s*0.114,-0.174,0],[0.039,0.065,0.177],true);
    pad(shin,seam,[0,-0.021,-0.076],[0.14,0.155,0.058],true);
    pad(shin,olive,[0,-0.017,-0.099],[0.109,0.119,0.048],true);
    loft(forearm,dark,[[-0.337,0,0],[-0.315,0.042,0.057],[-0.284,0.044,0.056],[-0.236,0.045,0.049]]);
    if (!detail) {
      loft(foot,rubber,[[-0.08,0.064,0.151,-0.065],[-0.05,0.067,0.155,-0.065]],0.63);
      if (role === 'foe' || role === 'heavy') {
        loft(foot, 0x514839, [[-.052,.069,.157,-.067],[-.029,.071,.155,-.066],
          [.003,.069,.136,-.065],[.037,.061,.085,-.028],[.126,.071,.083],[.146,.069,.079]],.63,true,12);
        loft(foot, rubber, [[-.07,.07,.154,-.068],[-.051,.072,.158,-.067],[-.041,.071,.158,-.067]],.65,false,12);
        for (const y of [.049,.08,.111]) tube(foot,0x25211b,[-.039,y,-.092 + y*.16],[.039,y+.011,-.093 + y*.16],.005,4);
        loft(foot,0x332d27,[[.106,.075,.084],[.135,.079,.088],[.151,.073,.085]],.84,true,8);
        loft(shin,0x242924,[[-.139,.081,.093],[-.116,.086,.096]],.9,false,8);
        loft(shin,0x4d5044,[[-.079,.021,.012,-.099],[-.054,.057,.025,-.11],
          [.018,.059,.026,-.11],[.05,.034,.015,-.111],[.054,0,0,-.1]],.72,true,10);
        for (const y of [-.031,-.011]) tube(shin,0x292d25,[-.038,y,-.132],[.038,y,-.132],.005,4);
        tape(thigh,web,[[s*.13,-.155,-.066],[s*.136,-.182,-.039],[s*.136,-.182,.033],
          [s*.13,-.155,.066]],[0,-s*.032,0]);
      }
      continue;
    }
    winterBoot(cut, foot);
    pad(upperArm,seam,[s*.096,-.099,0],[.014,.073,.092],true);
    tape(upperArm,web,[[s*.085,-.055,-.061],[s*.098,-.055,-.045],[s*.106,-.055,-.016],
      [s*.106,-.055,.024],[s*.099,-.055,.046],[s*.085,-.055,.06]],[0,-s*.025,0]);
    tape(upperArm,canvas,[[s*.078,-.139,-.065],[s*.094,-.14,-.05],[s*.105,-.14,0],
      [s*.094,-.14,.05],[s*.078,-.139,.061]],[0,-s*.012,0]);
    for (const y of [-.226,-.242]) loft(forearm,seam,[[y-.002,.054,.063],[y+.002,.054,.063]],1,false,14,true);
    for (const y of [-0.06,-0.153]) tube(upperArm,web,[s*0.099,y,-0.048],[s*0.099,y,0.048],0.003);
    for (const y of [-0.087,0.008]) loft(shin,seam,[[y-0.009,0.082,0.094],[y+0.009,0.082,0.094]]);
    tube(thigh,seam,[s*0.101,-0.078,0.01],[s*0.087,-0.332,0.01],0.003);
    loft(forearm,seam,[[-0.251,0.05,0.057],[-0.212,0.056,0.064]]);
  }
}

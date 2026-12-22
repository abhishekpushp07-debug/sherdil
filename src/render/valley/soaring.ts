import { BufferGeometry, Color, DoubleSide, DynamicDrawUsage, Float32BufferAttribute, Mesh, MeshBasicMaterial } from 'three';
import type { MissionDef } from '../../core/types.ts';
import { METRE } from './camera.ts';

// Adult lammergeier in metres, breast toward +Z. Bake the sunlit leading
// edge into the coverts so the whole distant bird takes one unlit draw.
function lammergeier() {
  const position: number[] = [], colour: number[] = [], faces: number[] = [];
  const ink = 0x171a21, slate = 0x383b43, rim = 0x986d49;
  const tint = new Color();
  function point(x: number, y: number, z: number, rgb: number) {
    position.push(x,y,z);
    tint.setHex(rgb).toArray(colour,colour.length);
    return position.length/3-1;
  }
  function strip(a: number,b: number,c: number,d: number) {
    faces.push(a,b,c,b,d,c);
  }
  const rump = point(0,.04,-.1,ink), tail = point(0,-.04,-.69,slate);
  const nape = point(0,.082,.22,0xad7844), keel = point(0,-.096,.07,0x9a542e);
  const crown = point(0,.066,.38,0xe3b779), chin = point(0,-.056,.35,0x593b26);
  const bill = point(0,-.026,.485,ink);
  for (const side of [-1,1]) {
    const flank = point(side*.105,0,.094,0x50352a), cheek = point(side*.066,.01,.357,0x97683b);
    strip(nape,flank,rump,keel);
    strip(nape,flank,crown,cheek);
    strip(keel,flank,chin,cheek);
    faces.push(crown,cheek,bill,cheek,chin,bill);
    const fan = point(side*.169,-.014,-.457,ink);
    faces.push(rump,fan,tail,rump,fan,flank);

    // Shoulder, elbow, raised wrist, swept hand. Camber over dark,
    // trailing secondaries with individually separated outer primaries.
    let wrist = 0;
    for (const [x,y,front,back] of [[.06,.05,.21,-.17],[.5,.12,.143,-.26],
      [.92,.076,.21,-.186],[1.075,.061,.145,-.157]] as const) {
      const leading = point(side*x,y,front,rim);
      point(side*x,y+.018,front-.037,slate);
      point(side*x,y+.03,front-.155,ink);
      point(side*x,y-.026,back,0x292c32);
      if (wrist) for (let j=0;j<3;j++) strip(wrist+j,wrist+j+1,leading+j,leading+j+1);
      wrist = leading;
    }
    for (let i=0;i<6;i++) {
      const reach = 1.41-.023*(i-2)**2;
      const tip = point(side*reach,.115-.009*i,.17-.084*i,ink);
      const root = point(side*1.135,.085-.006*i,.099-.047*i,slate);
      const start = wrist+Math.floor(i/2);
      faces.push(start,start+1,root,start,root,tip);
    }
  }
  const geometry = new BufferGeometry();
  geometry.setIndex(faces);
  const surface = new Float32BufferAttribute(position,3).setUsage(DynamicDrawUsage);
  geometry.setAttribute('position',surface);
  geometry.setAttribute('color',new Float32BufferAttribute(colour,3));
  const mesh = new Mesh(geometry,new MeshBasicMaterial({vertexColors:true,side:DoubleSide}));
  mesh.name = 'Bearded vulture';
  // Outer feathers bend under load. Delay one hand slightly as the
  // breeze crosses the span, keeping the inner wing in a steady glide.
  function trim(u: number) {
    const left = .061+.042*Math.sin(8*u+1.1), right = .068+.035*Math.sin(8*u-.5);
    for (let i=0;i<surface.count;i++) {
      const x = surface.getX(i);
      if (Math.abs(x)<=.9) continue;
      const bend = (Math.abs(x)-.9)/.51;
      surface.setY(i,position[3*i+1]!+bend*bend*(x<0 ? left : right));
    }
    surface.setY(tail,-.04-.052*u);
    surface.needsUpdate = true;
  }
  return {mesh,trim};
}

export function soaringBird({start,modifiers}: MissionDef) {
  if (modifiers.night || modifiers.blizzard) return null;
  const {mesh,trim} = lammergeier();
  // Glide through the shoulder of an updraft. Differentiate the same
  // parabola for the heading, angle of attack and coordinated bank.
  const duration = 4.2, drift = 4.3, lift = .94;
  const x = start.x/METRE-13, z = start.y/METRE-64;
  let previous = -1;
  function update(seconds: number) {
    const u = Math.min(1,Math.max(0,seconds/duration)), arc = 4*u*(1-u);
    if (previous===u) return;
    previous = u;
    trim(u);
    mesh.position.set(x+14*u+drift*arc,13.35-2.45*u+lift*arc,z+38*u);
    const dx = 14+4*drift*(1-2*u), dy = -2.45+4*lift*(1-2*u);
    const yaw = Math.atan2(dx,38);
    const bank = Math.atan(8*drift*Math.cos(yaw)/(duration*duration*9.81));
    mesh.rotation.set(-Math.atan2(dy,Math.hypot(dx,38))-.055,yaw,bank,'YXZ');
  }
  update(0);
  return {mesh,update};
}

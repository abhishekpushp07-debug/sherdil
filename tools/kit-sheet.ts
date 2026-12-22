// Browser-only art bake. Bundle this entry with esbuild using the global name
// KitSheet and the webp dataurl loader. Save await KitSheet.render() as kit.webp.
import { Box3, Vector3, DirectionalLight, Mesh, OrthographicCamera, SkinnedMesh, WebGLRenderer } from 'three';
import atlas from '../art/valley/epilogue.webp';
import { ITEMS } from '../src/app/shop.ts';
import { lookFor } from '../src/render/look.ts';
import { fitting } from '../src/render/valley/fitting.ts';
import { release } from '../src/render/valley/release.ts';

export async function render() {
  const image = new Image();
  image.src = atlas;
  await image.decode();
  const renderer = new WebGLRenderer({ alpha: true, antialias: true });
  const sheet = document.createElement('canvas');
  const tile = 144;
  renderer.setSize(tile*2,tile*2);
  sheet.width = tile * 6;
  sheet.height = tile * Math.ceil(ITEMS.length / 6);
  const c = sheet.getContext('2d')!;
  c.imageSmoothingQuality = 'high';
  for (const [i, item] of ITEMS.entries()) {
    const slot = { uniforms: 'uniform', guns: 'gun', helmets: 'helmet' }[item.tab];
    const look = lookFor({ uniform: 'jungle', gun: 'steel', helmet: 'standard', [slot]:item.rowId });
    const pose = fitting(image,look,item.tab);
    pose.inspect(item.tab === 'helmets' ? .08 : 1.5);
    const { scene, camera } = pose;
    const back = scene.background;
    scene.background = null;
    const key = new DirectionalLight(0xffefde,2.25);
    key.position.set(2,3,-4);
    scene.add(key);
    if (item.tab === 'guns') {
      const uniform = scene.getObjectByName('uniform');
      if (!(uniform instanceof SkinnedMesh)) throw new Error('Missing rig');
      const part = uniform.skeleton.bones.findIndex(b => b.name === 'rifle');
      const geo = uniform.geometry.clone(), joints = geo.getAttribute('skinIndex');
      const indices = Array.from(geo.index!.array as ArrayLike<number>).filter(i => joints.getX(i) === part);
      if (!indices.length || indices.length % 3) throw new Error('Incomplete rifle');
      geo.setIndex(indices);
      // Centre only the rifle vertices. The rest of the skin is unreferenced.
      const gun = new Mesh(geo, uniform.material);
      gun.rotation.set(0,-Math.PI/2,.32,'ZXY');
      const extent = new Box3(), point = new Vector3();
      for (const index of indices) {
        point.fromBufferAttribute(geo.getAttribute('position'),index).applyQuaternion(gun.quaternion);
        extent.expandByPoint(point);
      }
      extent.getCenter(gun.position).negate();
      const eye = new OrthographicCamera(-.52,.52,.52,-.52,.01,5);
      eye.position.z = 2;
      uniform.visible = false;
      scene.add(gun);
      renderer.render(scene,eye);
    } else {
      if (item.tab === 'helmets') {
        camera.position.set(-.049,1.652,-1.49);
        camera.fov=18.5;
      } else {
        camera.position.set(-.042,1.434,-2.52);
        camera.fov=20;
      }
      camera.updateProjectionMatrix();
      renderer.render(scene,camera);
    }
    c.drawImage(renderer.domElement,(i%6)*tile,Math.floor(i/6)*tile,tile,tile);
    scene.background=back;
    pose.dispose();
    release(scene);
  }
  renderer.dispose();
  return sheet.toDataURL('image/webp',.93);
}

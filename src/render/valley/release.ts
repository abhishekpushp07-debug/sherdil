import { InstancedMesh, Mesh, SkinnedMesh, Texture, type Material, type Object3D } from 'three';

// Release an entire view together. The rigs and effect pools share materials and buffers.
export function release(root: Object3D): void {
  const resources = new Set<{ dispose(): void }>();
  function addSurface(material: Material): void {
    if (resources.has(material)) return;
    resources.add(material);
    for (const value of Object.values(material)) if (value instanceof Texture) resources.add(value);
  }
  root.traverse(node => {
    if (!(node instanceof Mesh)) return;
    if (node instanceof InstancedMesh) resources.add(node);
    if (node instanceof SkinnedMesh) resources.add(node.skeleton);
    resources.add(node.geometry);
    if (Array.isArray(node.material)) node.material.forEach(addSurface);
    else addSurface(node.material);
  });
  for (const resource of resources) resource.dispose();
  root.clear();
}

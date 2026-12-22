import type { WebGLRenderer } from 'three';

// Round both outer edges away from the opening. Never leave a strip of the
// previous frame along the border when the pixel ratio is fractional.
export function renderInset(renderer: Pick<WebGLRenderer,'setViewport'|'setScissor'|'setScissorTest'>,
  width: number, height: number, box: {x:number; y:number; w:number; h:number}, render: () => void) {
  const left = Math.floor(box.x*width/720);
  const right = Math.ceil((box.x+box.w)*width/720);
  const top = Math.floor(box.y*height/1280);
  const bottom = Math.ceil((box.y+box.h)*height/1280);
  const area = [left,height-bottom,right-left,bottom-top] as const;
  renderer.setViewport(...area);
  renderer.setScissor(...area);
  renderer.setScissorTest(true);
  try {
    render();
  } finally {
    renderer.setScissorTest(false);
    renderer.setViewport(0,0,width,height);
  }
}

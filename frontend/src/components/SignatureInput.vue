<script setup lang="ts">
import { ref, onMounted } from "vue";
const value = defineModel<string>(),
  canvas = ref<HTMLCanvasElement>();
let drawing = false;
function pos(e: PointerEvent) {
  const c = canvas.value!,
    b = c.getBoundingClientRect();
  return [
    ((e.clientX - b.left) * c.width) / b.width,
    ((e.clientY - b.top) * c.height) / b.height,
  ] as const;
}
function down(e: PointerEvent) {
  const c = canvas.value!,
    ctx = c.getContext("2d")!;
  c.setPointerCapture(e.pointerId);
  ctx.lineWidth = 3;
  ctx.lineCap = "round";
  ctx.strokeStyle = "#1c364a";
  ctx.beginPath();
  ctx.moveTo(...pos(e));
  drawing = true;
}
function move(e: PointerEvent) {
  if (!drawing) return;
  const ctx = canvas.value!.getContext("2d")!;
  ctx.lineTo(...pos(e));
  ctx.stroke();
}
function end() {
  if (!drawing) return;
  drawing = false;
  value.value = canvas.value!.toDataURL();
}
onMounted(() => {
  if (value.value) {
    const img = new Image();
    img.onload = () => canvas.value?.getContext("2d")?.drawImage(img, 0, 0);
    img.src = value.value;
  }
});
</script>
<template>
  <canvas
    width="800"
    height="200"
    ref="canvas"
    aria-label="手写签名区"
    @pointerdown="down"
    @pointermove="move"
    @pointerup="end"
    @pointercancel="end"
  ></canvas
  ><button
    type="button"
    class="link"
    @click="
      canvas?.getContext('2d')?.clearRect(0, 0, 800, 200);
      value = '';
    "
  >
    清除签名
  </button>
</template>

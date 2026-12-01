<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue';
import type { YaoValue } from '../domain/types';

const props = defineProps<{ cast: readonly YaoValue[] }>();
const emit = defineEmits<{ done: [] }>();

const scene = ref<HTMLElement | null>(null);
const glyphs = ref<HTMLElement | null>(null);
const caption = ref<HTMLElement | null>(null);
const flip = ref<HTMLElement | null>(null);

const timers: number[] = [];
function later(fn: () => void, ms: number): void {
  timers.push(window.setTimeout(fn, ms));
}
onBeforeUnmount(() => timers.forEach((id) => window.clearTimeout(id)));

onMounted(() => {
  const sceneEl = scene.value;
  const glyphsEl = glyphs.value;
  const captionEl = caption.value;
  const flipEl = flip.value;
  if (!sceneEl || !glyphsEl || !captionEl || !flipEl || props.cast.length !== 6) {
    emit('done');
    return;
  }

  const sc = sceneEl.getBoundingClientRect();
  const gr = glyphsEl.getBoundingClientRect();
  const gx = gr.width / 2;
  const scale = 0.68;
  const rowH = 9;
  const h = 10 * scale;
  const top = (gr.height - (5 * rowH + h)) / 2;

  interface Flier { el: SVGElement; tx: number; ty: number }
  const fliers: Flier[] = [];
  for (let i = 0; i < 6; i += 1) {
    const src = document.querySelector(`.gua-line[data-i="${i}"] .gmark svg`);
    if (!src) { emit('done'); return; }
    const r = src.getBoundingClientRect();
    const clone = src.cloneNode(true) as SVGElement;
    clone.removeAttribute('width');
    clone.removeAttribute('height');
    clone.classList.add('book-glyph');
    clone.style.cssText = `position:absolute;left:${r.left + r.width / 2 - sc.left}px;top:${r.top + r.height / 2 - sc.top}px;width:128px;height:10px;opacity:1;pointer-events:none`;
    sceneEl.appendChild(clone);
    fliers.push({
      el: clone,
      tx: gr.left - sc.left + gx,
      ty: gr.top - sc.top + top + (5 - i) * rowH + h / 2,
    });
  }

  requestAnimationFrame(() => {
    sceneEl.classList.add('in');
    fliers.forEach((f, idx) => later(() => {
      f.el.style.left = `${f.tx}px`;
      f.el.style.top = `${f.ty}px`;
      f.el.style.transform = `translate(-50%,-50%) scale(${scale})`;
    }, 120 + idx * 70));
  });

  const flyDone = 120 + 5 * 70 + 520;
  later(() => {
    fliers.forEach((f) => {
      glyphsEl!.appendChild(f.el);
      f.el.style.transition = 'none';
      f.el.style.left = `${f.tx - (gr.left - sc.left)}px`;
      f.el.style.top = `${f.ty - (gr.top - sc.top)}px`;
    });
    glyphsEl!.classList.add('glow');
    later(() => {
      captionEl!.innerHTML = '一卦既成 · 请阅解读<small>正在展开卦爻之辞</small>';
      flipEl!.classList.add('closed');
      later(() => {
        sceneEl!.classList.remove('in');
        later(() => emit('done'), 280);
      }, 620);
    }, 460);
  }, flyDone);
});
</script>

<template>
  <div ref="scene" class="book-scene">
    <div class="book-stage">
      <div class="book-half left"></div>
      <div ref="flip" class="book-half right">
        <div class="book-face front"><div ref="glyphs" class="book-glyphs"></div></div>
        <div class="book-face back"><div class="book-cover-title">周易</div></div>
      </div>
      <div class="book-spine"></div>
    </div>
    <div ref="caption" class="book-caption">六爻既成 · 汇入《周易》<small>正在整理卦象，稍候进入解读</small></div>
  </div>
</template>

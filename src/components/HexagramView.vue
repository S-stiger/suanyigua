<script setup lang="ts">
import { LINE_NAMES, VALUE_NAMES } from '../data/trigrams';
import { isMoving } from '../domain/hexagram';
import type { YaoValue } from '../domain/types';
import YaoSvg from './YaoSvg.vue';

const props = withDefaults(defineProps<{
  cast: readonly YaoValue[];
  withPending?: boolean;
  landIdx?: number;
}>(), { withPending: false, landIdx: -1 });

const rowOrder = [5, 4, 3, 2, 1, 0];
const valueAt = (i: number): YaoValue => props.cast[i] ?? 0;
const hasAt = (i: number): boolean => i < props.cast.length;
const isPending = (i: number): boolean => props.withPending && !hasAt(i);
</script>

<template>
  <div class="gua-panel">
    <div
      v-for="i in rowOrder"
      :key="i"
      class="gua-line"
      :class="{
        moving: hasAt(i) && isMoving(valueAt(i)),
        pending: isPending(i),
        split: i === 2,
        'just-landed': i === landIdx,
      }"
      :data-i="i"
    >
      <span class="gname">{{ LINE_NAMES[i] }}</span>
      <span class="gmark"><YaoSvg :value="valueAt(i)" :pending="isPending(i)" /></span>
      <span class="gval">{{ hasAt(i) ? `${VALUE_NAMES[valueAt(i)]} ${valueAt(i)}` : '待摇' }}</span>
    </div>
  </div>
</template>

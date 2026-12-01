<script setup lang="ts">
import { isMoving, isYang } from '../domain/hexagram';
import type { YaoValue } from '../domain/types';

defineProps<{ cast: readonly YaoValue[] }>();
const rowOrder = [5, 4, 3, 2, 1, 0];

function rowY(i: number): number {
  return (5 - i) * 14 + (i <= 2 ? 4 : 0);
}

function lineColor(v: YaoValue): string {
  return isMoving(v) ? '#A83232' : '#2B2B2B';
}
</script>

<template>
  <svg viewBox="0 0 76 86" width="76" height="86" aria-hidden="true">
    <g v-for="i in rowOrder" :key="i" :transform="`translate(0,${rowY(i)})`">
      <template v-if="isYang(cast[i])">
        <rect x="0" y="2" width="76" height="4" rx="2" :fill="lineColor(cast[i])" />
      </template>
      <template v-else>
        <rect x="0" y="2" width="32" height="4" rx="2" :fill="lineColor(cast[i])" />
        <rect x="44" y="2" width="32" height="4" rx="2" :fill="lineColor(cast[i])" />
      </template>
    </g>
  </svg>
</template>

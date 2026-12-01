<script setup lang="ts">
import { computed } from 'vue';

const props = withDefaults(defineProps<{
  /** 6 老阴 / 7 少阳 / 8 少阴 / 9 老阳；0 表示未摇 */
  value: number;
  pending?: boolean;
}>(), { pending: false });

const yang = computed(() => props.value === 7 || props.value === 9);
const moving = computed(() => props.value === 6 || props.value === 9);
const color = computed(() => moving.value ? '#A83232' : '#2B2B2B');
</script>

<template>
  <svg viewBox="0 0 128 10" width="128" height="10" aria-hidden="true">
    <template v-if="pending">
      <rect x="8" y="4" width="92" height="2" rx="1" fill="none" stroke="#D9D2C4" stroke-dasharray="4 4" />
    </template>
    <template v-else-if="yang">
      <rect x="0" y="2" width="108" height="6" rx="3" :fill="color" />
    </template>
    <template v-else>
      <rect x="0" y="2" width="45" height="6" rx="3" :fill="color" />
      <rect x="63" y="2" width="45" height="6" rx="3" :fill="color" />
    </template>
    <text v-if="moving && !pending" x="118" y="12" font-size="14" fill="#A83232" text-anchor="middle">{{ value === 9 ? '○' : '×' }}</text>
  </svg>
</template>

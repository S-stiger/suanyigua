<script setup lang="ts">
import type { CoinFace } from '../domain/types';
import { coinSvg } from '../utils/coin';

withDefaults(defineProps<{
  face: CoinFace;
  flipping?: boolean;
}>(), { flipping: false });
</script>

<template>
  <span class="coin" :class="{ 'tap-flip': flipping }" v-html="coinSvg(face)"></span>
</template>

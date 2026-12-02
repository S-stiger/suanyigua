<script setup lang="ts">
withDefaults(defineProps<{
  title: string;
  back?: boolean;
  action?: string;
}>(), { back: false, action: '' });

defineEmits<{ back: []; action: [] }>();
</script>

<template>
  <div class="navbar">
    <button v-if="back" class="nav-icon" type="button" aria-label="返回" @click="$emit('back')"></button>
    <span v-else class="nav-icon-placeholder" aria-hidden="true"></span>
    <span class="nav-title">{{ title }}</span>
    <button v-if="action" class="nav-action" type="button" @click="$emit('action')">{{ action }}</button>
  </div>
</template>

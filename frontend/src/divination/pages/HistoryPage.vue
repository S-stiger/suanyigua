<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import NavBar from '../../shared/components/NavBar.vue';
import { app, clearAllRecords, confirmBox, go, openRecord, showToast } from '../../app/stores/app';
import type { CastRecord } from '../utils/storage';

interface Entry { index: number; record: CastRecord }
const entries = computed<Entry[]>(() => app.history.map((record, index) => ({ index, record })).reverse());
const pageSize = ref(6);
const page = ref(0);
const totalPages = computed(() => Math.max(1, Math.ceil(entries.value.length / pageSize.value)));
const visible = computed(() => entries.value.slice(page.value * pageSize.value, (page.value + 1) * pageSize.value));

function measure(): void {
  const h = document.querySelector('.app-shell')?.clientHeight ?? window.innerHeight;
  pageSize.value = Math.max(3, Math.min(12, Math.floor((h - 150) / 76)));
  page.value = Math.min(page.value, totalPages.value - 1);
}
function prev(): void { if (page.value > 0) page.value -= 1; }
function next(): void { if (page.value < totalPages.value - 1) page.value += 1; }

onMounted(() => {
  measure();
  window.addEventListener('resize', measure);
});
onBeforeUnmount(() => window.removeEventListener('resize', measure));
watch(totalPages, () => { page.value = Math.min(page.value, totalPages.value - 1); });

function clear(): void {
  if (!app.history.length) { showToast('暂无记录'); return; }
  confirmBox('清空全部记录', '所有本地历史将被删除，且不可恢复。确定吗？', () => {
    clearAllRecords();
    showToast('已清空');
  });
}
</script>

<template>
  <section class="screen" v-show="app.screen === 'history'">
    <NavBar title="历史记录" :back="true" action="清空" @back="go('home')" @action="clear" />
    <template v-if="entries.length">
      <div v-for="entry in visible" :key="entry.index" class="card hist-item" role="button" tabindex="0" @click="openRecord(entry.index)">
        <div class="t">{{ entry.record.time }}</div>
        <div class="q">{{ entry.record.question }}</div>
        <div class="g">
          {{ entry.record.ben }}
          {{ entry.record.bian !== entry.record.ben ? '→ ' + entry.record.bian : '· 无动爻' }}
        </div>
      </div>
      <div v-if="totalPages > 1" class="history-pager">
        <button type="button" :disabled="page === 0" @click="prev">上一页</button>
        <span>{{ page + 1 }} / {{ totalPages }}</span>
        <button type="button" :disabled="page >= totalPages - 1" @click="next">下一页</button>
      </div>
    </template>
    <div v-else class="empty">
      <div class="pic">易</div>
      <div>还没有起过卦</div>
      <button class="btn" style="width:60%;margin:16px auto 0" type="button" @click="go('ask')">去问一个问题</button>
    </div>
  </section>
</template>

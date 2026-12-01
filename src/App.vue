<script setup lang="ts">
import BookTransition from './components/BookTransition.vue';
import AskPage from './pages/AskPage.vue';
import CastingPage from './pages/CastingPage.vue';
import HistoryPage from './pages/HistoryPage.vue';
import HomePage from './pages/HomePage.vue';
import ResultPage from './pages/ResultPage.vue';
import { app, closeBook, closeModal } from './stores/app';

function confirmOk(): void {
  const fn = app.modal?.onOk;
  closeModal();
  fn?.();
}
</script>

<template>
  <!-- 铜钱渐变全局定义：SVG 与飞行动画的克隆共用 -->
  <svg width="0" height="0" style="position:absolute" aria-hidden="true">
    <defs>
      <radialGradient id="coinGold" cx="34%" cy="28%" r="78%">
        <stop offset="0" stop-color="#F8EDC8" />
        <stop offset="0.5" stop-color="#DCC17E" />
        <stop offset="1" stop-color="#A5843F" />
      </radialGradient>
      <radialGradient id="coinGoldDark" cx="34%" cy="28%" r="78%">
        <stop offset="0" stop-color="#EAD49A" />
        <stop offset="0.55" stop-color="#C3A05A" />
        <stop offset="1" stop-color="#8A6C31" />
      </radialGradient>
    </defs>
  </svg>

  <div class="app-shell">
    <HomePage />
    <AskPage />
    <CastingPage />
    <ResultPage />
    <HistoryPage />

    <div id="flyLayer"></div>

    <div class="toast" :class="{ show: !!app.toast }">{{ app.toast }}</div>

    <div v-if="app.modal" class="mask">
      <div class="modal">
        <h3>{{ app.modal.title }}</h3>
        <p>{{ app.modal.text }}</p>
        <div class="row">
          <button class="btn ghost" type="button" @click="closeModal">取消</button>
          <button class="btn primary" style="font-size:14px" type="button" @click="confirmOk">确定</button>
        </div>
      </div>
    </div>

    <BookTransition v-if="app.bookVisible" :cast="app.bookCast" @done="closeBook" />
  </div>
</template>

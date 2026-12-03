<script setup lang="ts">
import { ref, watch } from 'vue';
import NavBar from '../../shared/components/NavBar.vue';
import { app, go, showToast, startCasting } from '../../app/stores/app';
import { ApiError, api } from '../../shared/api/request';
import { validateQuestion } from '../utils/question';

const question = ref('');
const error = ref('');
const busy = ref(false);

watch(() => app.screen, (screen) => {
  if (screen === 'ask') {
    question.value = '';
    error.value = '';
  }
}, { immediate: true });

async function next(): Promise<void> {
  if (busy.value) return;
  const q = question.value.trim();
  const msg = validateQuestion(q);
  if (msg) { error.value = msg; return; }
  busy.value = true;
  error.value = '';
  try {
    // 服务端权威扣 1 积分，扣失败则不进入起卦
    await api<{ points: number }>('/divination/consume', { method: 'POST' });
    startCasting(q);
  } catch (e) {
    const message = e instanceof ApiError ? e.message : '积分扣除失败，请稍后重试';
    error.value = message;
    showToast(message);
  } finally {
    busy.value = false;
  }
}
</script>

<template>
  <section class="screen" v-show="app.screen === 'ask'">
    <NavBar title="提问" :back="true" @back="go('home')" />
    <p class="hint">一次只问一件事。问题越具体，参考越贴合。<br />例如：这个月是否适合主动争取某个机会？<br />卦象提供文化视角，不预测具体结果，也不替代医学或投资判断。</p>
    <textarea v-model="question" maxlength="60" placeholder="把你的困惑写成一个具体问题……" @input="error = ''"></textarea>
    <div class="counter">{{ question.length }}/60</div>
    <p class="cost">每次起卦消耗 1 积分，积分不足可在「积分兑换」页兑换。</p>
    <div class="accent" style="font-size:13px;min-height:22px;margin-top:10px">{{ error }}</div>
    <button class="btn primary" type="button" :disabled="busy" @click="next">
      {{ busy ? '扣除积分中…' : '下一步 · 去起卦' }}
    </button>
  </section>
</template>

<style scoped>
.cost { margin: 8px 0 0; font-size: 11px; color: var(--muted); }
</style>

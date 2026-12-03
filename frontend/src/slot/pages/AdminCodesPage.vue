<script setup lang="ts">
/** 管理员「生成兑换码」页：生成/复制兑换码，普通用户在积分兑换页使用。 */
import { ref } from 'vue';
import NavBar from '../../shared/components/NavBar.vue';
import { pointsApi, type PointsCode } from '../api/slotApi';
import { app, go, showToast } from '../../app/stores/app';
import { auth } from '../../app/stores/auth';
import { onScreenEnter } from '../../app/stores/screenEnter';
import { copyText } from '../../shared/utils/clipboard';

const amount = ref(100);
const codes = ref<PointsCode[]>([]);
const generating = ref(false);
const loading = ref(true);
const copiedId = ref<number | null>(null);

async function load(): Promise<void> {
  loading.value = true;
  try {
    codes.value = await pointsApi.list();
  } catch (e) {
    showToast(e instanceof Error ? e.message : '兑换码列表加载失败');
  } finally {
    loading.value = false;
  }
}

async function generate(): Promise<void> {
  const value = Number(amount.value);
  if (!Number.isInteger(value) || value < 1 || value > 100000) {
    showToast('积分数需为 1 ~ 100000 的整数');
    return;
  }
  generating.value = true;
  try {
    codes.value.unshift(await pointsApi.generate(value));
    showToast('兑换码已生成，可点击复制');
  } catch (e) {
    showToast(e instanceof Error ? e.message : '生成失败');
  } finally {
    generating.value = false;
  }
}

async function copy(item: PointsCode): Promise<void> {
  const ok = await copyText(item.code);
  if (ok) {
    copiedId.value = item.id;
    showToast('兑换码已复制，发给用户即可兑换');
  } else {
    showToast('复制失败，请长按兑换码手动复制');
  }
}

onScreenEnter('adminCodes', () => {
  if (auth.role !== 'ADMIN') {
    loading.value = false;
    showToast('仅管理员可访问');
    go('menu');
    return;
  }
  void load();
});
</script>

<template>
  <section class="screen codes-screen" v-show="app.screen === 'adminCodes'">
    <NavBar title="生 成 兑 换 码" back @back="go('menu')" />

    <div class="codes-body">
      <div class="create-card">
        <h3>新建兑换码</h3>
        <p>设置兑换码内含积分，生成后复制发给用户。</p>
        <div class="create-row">
          <label for="codePoints">积分数</label>
          <input id="codePoints" v-model.number="amount" type="number" min="1" max="100000" />
          <button class="primary" type="button" :disabled="generating" @click="generate">
            {{ generating ? '生成中…' : '生成兑换码' }}
          </button>
        </div>
      </div>

      <div class="list-head">
        <h3>兑换码列表</h3>
        <small>最近 100 条</small>
      </div>

      <div v-if="loading" class="empty">加载中…</div>
      <div v-else-if="codes.length === 0" class="empty">暂无兑换码，先生成一个吧。</div>
      <div v-for="item in codes" :key="item.id" class="code-row">
        <div class="code-text">
          <b>{{ item.code }}</b>
          <small>{{ item.points }} 积分 · {{ item.used ? `已兑换 #${item.usedBy}` : '未使用' }}</small>
        </div>
        <button class="copy-btn" type="button" :disabled="item.used" @click="copy(item)">
          {{ item.used ? '已用' : (copiedId === item.id ? '已复制' : '复制') }}
        </button>
      </div>
    </div>
  </section>
</template>

<style scoped>
.codes-screen { display: flex; flex-direction: column; }
.codes-body { flex: 1; min-height: 0; overflow-y: auto; padding: 4px 20px 20px; scrollbar-width: none; }
.codes-body::-webkit-scrollbar { display: none; }
.create-card { border: 1px solid var(--gold, #B8873A); border-radius: 16px; background: linear-gradient(160deg, #FBF6E9, #F1E4C8); padding: 14px; }
.create-card h3, .list-head h3 { font-family: serif; font-size: 16px; letter-spacing: 2px; margin: 0; }
.create-card p { font-size: 11px; color: var(--muted); line-height: 1.6; margin: 4px 0 12px; }
.create-row { display: flex; align-items: center; gap: 8px; }
.create-row label { font-size: 12px; color: var(--muted); white-space: nowrap; }
.create-row input { flex: 1; min-width: 0; border: 1px solid var(--border); border-radius: 10px; padding: 9px 10px; font-size: 14px; background: #FBF8F0; color: var(--ink); text-align: right; }
.create-row .primary { margin: 0; width: auto; flex: none; padding: 10px 14px; font-size: 13px; letter-spacing: 2px; }
.list-head { display: flex; align-items: baseline; justify-content: space-between; margin: 18px 0 6px; }
.list-head small { font-size: 10px; color: var(--hint); }
.empty { text-align: center; color: var(--hint); font-size: 12px; padding: 26px 0; }
.code-row { display: flex; align-items: center; justify-content: space-between; gap: 10px; padding: 10px 2px; border-bottom: 1px dashed var(--border); }
.code-text { display: flex; flex-direction: column; gap: 3px; min-width: 0; }
.code-text b { font-size: 13px; letter-spacing: .5px; font-variant-numeric: tabular-nums; }
.code-text small { font-size: 10px; color: var(--hint); }
.copy-btn { flex: none; border: 1px solid var(--accent); border-radius: 9px; background: var(--accent-soft); color: var(--accent); font-size: 12px; padding: 7px 12px; }
.copy-btn:disabled { opacity: .45; }
</style>

<script setup lang="ts">
/** 管理员参数配置页：编辑老虎机全部可调参数，保存后写库并立即生效。 */
import { onMounted, reactive, ref } from 'vue';
import { adminApi, slotApi, type SlotConfig } from '../slot/slotApi';
import { app, go, showToast } from '../stores/app';
import { auth } from '../stores/auth';

const SYM_NAMES: Record<string, string> = {
  apple: '苹果', orange: '橘子', grape: '葡萄', bell: '铃铛',
  watermelon: '西瓜', star: '双星', seven: '77', bar: 'BAR',
};
const SP_NAMES: Record<string, string> = {
  grandSlam: '大满贯', nineLights: '九莲宝灯', bigThree: '大三元',
  bigFour: '大四喜', smallThree: '小三元', train: '开火车',
};
const CELLS = [
  { key: 'luckyTriggerP', label: '幸运格触发概率', hint: '0~1，其余被吃掉', kind: 'ratio' },
  { key: 'freeP', label: '送灯概率', hint: '0~1', kind: 'ratio' },
  { key: 'initPoints', label: '初始积分', hint: '首次进入赠送', kind: 'int' },
  { key: 'reliefAmount', label: '救济金', hint: '每日一次', kind: 'int' },
  { key: 'maxBetPerSpin', label: '单局押注上限', hint: '分', kind: 'int' },
  { key: 'maxRounds', label: '比倍连猜上限', hint: '次', kind: 'int' },
];

const form = reactive<Record<string, number>>({});
const board = ref<{ sym: string; size: string }[]>([]);
const odds = reactive<Record<string, { small: number; big: number }>>({});
const specials = reactive<Record<string, { weight: number; mult: number }>>({});
const loading = ref(true);
const saving = ref(false);
const dirty = ref(false);
const version = ref(0);

function setKV(key: string, value: number) {
  form[key] = value;
  dirty.value = true;
}

function fill(cfg: SlotConfig) {
  version.value = cfg.version;
  board.value = cfg.board.map((c) => ({ ...c }));
  Object.keys(SYM_NAMES).forEach((id) => {
    odds[id] = { small: cfg.odds[id]?.small ?? 0, big: cfg.odds[id]?.big ?? 0 };
  });
  Object.keys(SP_NAMES).forEach((id) => {
    const sp = cfg.specials.find((s) => s.id === id);
    specials[id] = { weight: sp?.weight ?? 0, mult: sp?.mult ?? 0 };
  });
  form.luckyTriggerP = cfg.luckyTriggerP;
  form.freeP = cfg.freeSpin.p;
  form.initPoints = cfg.economy.initialPoints;
  form.reliefAmount = cfg.economy.reliefAmount;
  form.maxBetPerSpin = cfg.economy.maxBetPerSpin;
  form.maxRounds = cfg.doubleRule.maxRounds;
  dirty.value = false;
}

async function load() {
  loading.value = true;
  try {
    fill(await slotApi.config());
  } catch {
    showToast('加载配置失败');
  } finally {
    loading.value = false;
  }
}

/** 组装完整配置：保留服务端返回的结构，只覆盖管理员编辑的字段 */
function buildConfig(): SlotConfig {
  return {
    version: version.value,
    board: board.value.map((c) => ({ sym: c.sym, size: c.size as 'small' | 'big' | 'lucky' })),
    odds: Object.fromEntries(Object.keys(SYM_NAMES).map((id) => [id, { ...odds[id] }])),
    luckyTriggerP: Number(form.luckyTriggerP),
    specials: Object.keys(SP_NAMES).map((id) => ({
      id, name: SP_NAMES[id], weight: Number(specials[id].weight),
      mult: Number(specials[id].mult), cells: id,
    })),
    freeSpin: {
      p: Number(form.freeP),
      times: [{ count: 1, weight: 70 }, { count: 2, weight: 22 }, { count: 3, weight: 8 }],
    },
    doubleRule: {
      maxRounds: Number(form.maxRounds), smallMax: 6, bigMin: 7, bigMax: 12,
    },
    economy: {
      initialPoints: Number(form.initPoints),
      reliefAmount: Number(form.reliefAmount),
      maxBetPerSpin: Number(form.maxBetPerSpin),
    },
  };
}

async function save() {
  saving.value = true;
  try {
    const cfg = await adminApi.saveConfig(buildConfig());
    fill(cfg);
    showToast(`已保存 v${cfg.version}，下一局立即生效`);
  } catch (e) {
    showToast(e instanceof Error ? e.message : '保存失败');
  } finally {
    saving.value = false;
  }
}

async function reset() {
  if (!window.confirm('确定恢复默认参数？当前修改将丢失。')) return;
  saving.value = true;
  try {
    fill(await adminApi.resetConfig());
    showToast('已恢复默认参数');
  } catch (e) {
    showToast(e instanceof Error ? e.message : '重置失败');
  } finally {
    saving.value = false;
  }
}

/** 切换某个灯格的大小（幸运格不可改），直观编辑灯盘序列 */
function cycleCell(i: number) {
  const c = board.value[i];
  if (c.sym === 'lucky') return;
  c.size = c.size === 'small' ? 'big' : 'small';
  dirty.value = true;
}

onMounted(() => {
  if (auth.role !== 'ADMIN') {
    showToast('仅管理员可访问');
    go('menu');
    return;
  }
  void load();
});
</script>

<template>
  <section class="screen admin-screen" v-show="app.screen === 'admin'">
    <header class="navbar">
      <button class="nav-back" aria-label="返回" @click="go('menu')"></button>
      <div class="nav-title">参 数 配 置</div>
      <div class="nav-side"><span class="ver">v{{ version }}</span></div>
    </header>

    <div v-if="loading" class="loading">加载中…</div>
    <div v-else class="admin-body">
      <p class="tip">改动保存后立即生效：服务端每局开始前都会读取最新配置，前端也会先拉取再开跑。</p>

      <div class="group">
        <h3>基础参数</h3>
        <div v-for="c in CELLS" :key="c.key" class="row">
          <label>{{ c.label }}<small>{{ c.hint }}</small></label>
          <input type="number" :step="c.kind === 'ratio' ? 0.01 : 1" :min="0"
                 :value="form[c.key]" @input="setKV(c.key, Number(($event.target as HTMLInputElement).value))" />
        </div>
      </div>

      <div class="group">
        <h3>大小水果赔率</h3>
        <div v-for="(o, id) in odds" :key="id" class="row">
          <label>{{ SYM_NAMES[id] }}</label>
          <div class="pair">
            <span>小</span><input type="number" min="0" v-model.number="o.small" @input="dirty = true" />
            <span>大</span><input type="number" min="0" v-model.number="o.big" @input="dirty = true" />
          </div>
        </div>
      </div>

      <div class="group">
        <h3>特殊奖权重 / 倍率</h3>
        <div v-for="(s, id) in specials" :key="id" class="row">
          <label>{{ SP_NAMES[id] }}</label>
          <div class="pair">
            <span>权重</span><input type="number" min="0" v-model.number="s.weight" @input="dirty = true" />
            <span>倍率</span><input type="number" min="0" v-model.number="s.mult" @input="dirty = true" />
          </div>
        </div>
      </div>

      <div class="group">
        <h3>灯盘 24 格 <small>点击非幸运格切换大 / 小</small></h3>
        <div class="board-grid">
          <button v-for="(c, i) in board" :key="i" type="button"
                  :class="['cell', c.size]" @click="cycleCell(i)">
            <span>{{ c.sym === 'lucky' ? '幸运' : SYM_NAMES[c.sym] }}</span>
            <small>{{ c.sym === 'lucky' ? 'LUCKY' : (c.size === 'big' ? '大' : '小') }}</small>
          </button>
        </div>
      </div>

      <div class="actions">
        <button class="btn ghost" type="button" :disabled="saving" @click="reset">恢复默认</button>
        <button class="btn primary" type="button" :disabled="saving || !dirty" @click="save">
          {{ saving ? '保存中…' : '保存并生效' }}
        </button>
      </div>
    </div>
  </section>
</template>

<style scoped>
.admin-screen { display: flex; flex-direction: column; overflow: hidden; }
.ver { font-size: 11px; color: var(--hint); font-variant-numeric: tabular-nums; }
.loading { flex: 1; display: flex; align-items: center; justify-content: center; color: var(--muted); }
.admin-body { flex: 1; min-height: 0; overflow-y: auto; padding: 6px 16px 20px; scrollbar-width: none; }
.admin-body::-webkit-scrollbar { display: none; }
.tip { font-size: 11px; line-height: 1.6; color: var(--accent); background: var(--accent-soft); border-radius: 10px; padding: 8px 10px; margin: 4px 0 12px; }
.group { margin-bottom: 14px; border: 1px solid var(--border); border-radius: 12px; padding: 10px 12px; background: var(--card); }
.group h3 { font-family: serif; font-size: 14px; margin: 0 0 8px; letter-spacing: 1px; }
.group h3 small { font-size: 10px; color: var(--hint); font-weight: normal; letter-spacing: 0; }
.row { display: flex; align-items: center; justify-content: space-between; gap: 8px; padding: 5px 0; border-top: 1px dashed var(--border); }
.row:first-of-type { border-top: 0; }
.row label { font-size: 12px; display: flex; flex-direction: column; }
.row label small { font-size: 9px; color: var(--hint); }
.row input, .pair input { width: 76px; border: 1px solid var(--border); border-radius: 7px; padding: 5px 7px; font-size: 12px; background: #FBF8F0; color: var(--ink); text-align: right; font-variant-numeric: tabular-nums; }
.pair { display: flex; align-items: center; gap: 4px; }
.pair span { font-size: 10px; color: var(--muted); }
.board-grid { display: grid; grid-template-columns: repeat(6, 1fr); gap: 4px; }
.cell { border: 1px solid var(--border); border-radius: 7px; padding: 4px 2px; background: #FBF8F0; color: var(--muted); display: flex; flex-direction: column; align-items: center; line-height: 1.3; }
.cell span { font-size: 9px; }
.cell small { font-size: 8px; color: var(--hint); }
.cell.big { border-color: var(--accent); background: var(--accent-soft); color: var(--accent); }
.cell.lucky { border-color: var(--gold); background: var(--gold-soft, rgba(184,135,58,.14)); color: var(--gold, #B8873A); }
.actions { display: flex; gap: 8px; padding: 4px 0; }
.actions .btn { margin: 0; flex: 1; }
</style>

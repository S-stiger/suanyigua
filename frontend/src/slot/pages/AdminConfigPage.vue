<script setup lang="ts">
/** 管理员参数配置页：编辑老虎机全部可调参数，保存后写库并立即生效。 */
import { computed, reactive, ref } from 'vue';
import { adminApi, slotApi, type SlotConfig } from '../api/slotApi';
import { app, go, showToast } from '../../app/stores/app';
import { auth } from '../../app/stores/auth';
import { onScreenEnter } from '../../app/stores/screenEnter';

const SYM_NAMES: Record<string, string> = {
  apple: '苹果', orange: '橘子', grape: '葡萄', bell: '铃铛',
  watermelon: '西瓜', star: '双星', seven: '77', bar: 'BAR',
};
const SP_NAMES: Record<string, string> = {
  grandSlam: '大满贯', nineLights: '九莲宝灯', bigThree: '大三元',
  bigFour: '大四喜', smallThree: '小三元', train: '开火车', eaten: '被吃掉',
};
const CELLS = [
  { key: 'freeP', label: '送灯概率', hint: '0~1', kind: 'ratio' },
  { key: 'initPoints', label: '初始积分', hint: '首次进入赠送', kind: 'int' },
  { key: 'reliefAmount', label: '救济金', hint: '每日一次', kind: 'int' },
  { key: 'doubleWinP', label: '比倍猜中概率', hint: '0~1，如 0.5', kind: 'ratio' },
  { key: 'maxRounds', label: '比倍连猜上限', hint: '次', kind: 'int' },
];

interface BoardCell {
  sym: string;
  size: 'small' | 'big' | 'lucky';
  hitWeight: number;
}

/** 与游戏灯盘一致的 24 格正方形坐标（百分比） */
const BOARD_POS: { left: number; top: number }[] = (() => {
  const margin = 8, span = 84, step = span / 6;
  const pos: { left: number; top: number }[] = [];
  for (let i = 0; i <= 6; i++) pos.push({ left: margin + i * step, top: margin });
  for (let i = 1; i <= 6; i++) pos.push({ left: margin + span, top: margin + i * step });
  for (let i = 5; i >= 0; i--) pos.push({ left: margin + i * step, top: margin + span });
  for (let i = 5; i >= 1; i--) pos.push({ left: margin, top: margin + i * step });
  return pos;
})();

const form = reactive<Record<string, number>>({});
const board = ref<BoardCell[]>([]);
const odds = reactive<Record<string, { small: number; big: number }>>({});
const specials = reactive<Record<string, { weight: number; mult: number }>>({});
const loading = ref(true);
const saving = ref(false);
const dirty = ref(false);
const version = ref(0);
const selected = ref<number | null>(null);
const weightTotal = computed(() =>
  board.value.reduce((sum, c) => sum + (Number(c.hitWeight) || 0), 0));
/** 幸运格 7 个结果的权重合计（含「被吃掉」），用于展示各项占比 */
const spWeightTotal = computed(() =>
  Object.keys(specials).reduce((sum, id) => sum + Math.max(0, Number(specials[id].weight) || 0), 0));

function setKV(key: string, value: number) {
  form[key] = value;
  dirty.value = true;
}

function fill(cfg: SlotConfig) {
  version.value = cfg.version;
  board.value = cfg.board.map((c) => ({
    sym: c.sym, size: c.size, hitWeight: Number(c.hitWeight ?? 100),
  }));
  selected.value = null;
  Object.keys(SYM_NAMES).forEach((id) => {
    odds[id] = { small: cfg.odds[id]?.small ?? 0, big: cfg.odds[id]?.big ?? 0 };
  });
  Object.keys(SP_NAMES).forEach((id) => {
    const sp = cfg.specials.find((s) => s.id === id);
    specials[id] = { weight: sp?.weight ?? 0, mult: sp?.mult ?? 0 };
  });
  form.freeP = cfg.freeSpin.p;
  form.initPoints = cfg.economy.initialPoints;
  form.reliefAmount = cfg.economy.reliefAmount;
  form.doubleWinP = cfg.doubleRule.winP ?? 0.5;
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
    board: board.value.map((c) => ({
      sym: c.sym, size: c.size, hitWeight: Number(c.hitWeight) || 0,
    })),
    odds: Object.fromEntries(Object.keys(SYM_NAMES).map((id) => [id, { ...odds[id] }])),
    specials: Object.keys(SP_NAMES).map((id) => ({
      id, name: SP_NAMES[id], weight: Number(specials[id].weight),
      mult: id === 'eaten' ? 0 : Number(specials[id].mult),
      cells: id === 'eaten' ? '' : id,
    })),
    freeSpin: {
      p: Number(form.freeP),
      times: [{ count: 1, weight: 70 }, { count: 2, weight: 22 }, { count: 3, weight: 8 }],
    },
    doubleRule: {
      winP: Number(form.doubleWinP),
      maxRounds: Number(form.maxRounds), smallMax: 6, bigMin: 7, bigMax: 12,
    },
    economy: {
      initialPoints: Number(form.initPoints),
      reliefAmount: Number(form.reliefAmount),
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

function cellStyle(i: number) {
  const p = BOARD_POS[i] ?? { left: 0, top: 0 };
  return { left: p.left + '%', top: p.top + '%' };
}

/** 交换两格的全部属性（符号、大小、命中权重），位置编号不变 */
function swapCells(a: number, b: number) {
  if (a === b || a < 0 || b < 0) return;
  const tmp = { ...board.value[a] };
  board.value[a] = { ...board.value[b] };
  board.value[b] = tmp;
  dirty.value = true;
}

/** 手机端：先点一格选中，再点另一格换位；再点自己取消 */
function onCellClick(i: number) {
  if (selected.value === null) {
    selected.value = i;
    return;
  }
  if (selected.value === i) {
    selected.value = null;
    return;
  }
  swapCells(selected.value, i);
  selected.value = null;
}

function onDragStart(i: number, e: DragEvent) {
  e.dataTransfer?.setData('text/plain', String(i));
  selected.value = i;
}

function onDrop(i: number, e: DragEvent) {
  e.preventDefault();
  const raw = e.dataTransfer?.getData('text/plain');
  const from = raw ? Number(raw) : selected.value;
  if (from !== null && !Number.isNaN(from)) swapCells(from, i);
  selected.value = null;
}

/** 切换某个灯格的大小（幸运格不可改） */
function cycleCell(i: number) {
  const c = board.value[i];
  if (c.size === 'lucky') return;
  c.size = c.size === 'small' ? 'big' : 'small';
  dirty.value = true;
}

function setWeight(i: number, value: number) {
  const v = Number.isFinite(value) ? Math.round(value) : 0;
  board.value[i].hitWeight = Math.max(0, Math.min(1000000, v));
  dirty.value = true;
}

function hitPercent(i: number) {
  if (weightTotal.value <= 0) return '0.00';
  return ((Number(board.value[i].hitWeight) || 0) / weightTotal.value * 100).toFixed(2);
}

/** 幸运格抽到某个结果的概率：与服务端 rollSpecial 的权重归一一致 */
function spPercent(id: string) {
  if (spWeightTotal.value <= 0) return '0.00';
  return (Math.max(0, Number(specials[id].weight) || 0) / spWeightTotal.value * 100).toFixed(2);
}

onScreenEnter('admin', () => {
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
  <section class="screen admin-screen" v-show="app.screen === 'admin'">
    <header class="navbar">
      <button class="nav-back" aria-label="返回" @click="go('menu')"></button>
      <div class="nav-title">游 戏 调 参</div>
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
        <h3>幸运格结果权重 / 倍率 <small>含「被吃掉」，按权重归一抽取</small></h3>
        <div v-for="(s, id) in specials" :key="id" class="row">
          <label>{{ SP_NAMES[id] }}<small>占比 {{ spPercent(id) }}%</small></label>
          <div class="pair">
            <span>权重</span><input type="number" min="0" v-model.number="s.weight" @input="dirty = true" />
            <template v-if="id === 'eaten'">
              <span class="no-mult">倍率 —</span>
            </template>
            <template v-else>
              <span>倍率</span><input type="number" min="1" v-model.number="s.mult" @input="dirty = true" />
            </template>
          </div>
        </div>
      </div>

      <div class="group">
        <h3>灯盘 24 格 <small>与游戏中正方形排布一致</small></h3>
        <p class="board-tip">拖动一格到另一格，或先点一格再点目标格即可换位（符号 / 大小 / 权重一起移动）；点格右下角 ⇄ 切换大小。</p>
        <div class="board-square">
          <div v-for="(c, i) in board" :key="i"
               :class="['sq-cell', c.size, { picked: selected === i }]"
               :style="cellStyle(i)"
               draggable="true"
               @dragstart="onDragStart(i, $event)"
               @dragover.prevent
               @drop.prevent="onDrop(i, $event)"
               @click="onCellClick(i)">
            <span class="sq-no">{{ i + 1 }}</span>
            <span class="sq-name">{{ c.sym === 'lucky' ? '幸运' : (SYM_NAMES[c.sym] ?? c.sym) }}</span>
            <span class="sq-sz">{{ c.sym === 'lucky' ? '★' : (c.size === 'big' ? '大' : '小') }}</span>
            <button v-if="c.sym !== 'lucky'" class="sz-btn" type="button" title="切换大小"
                    @click.stop="cycleCell(i)">⇄</button>
          </div>
          <div class="sq-hub">灯 盘</div>
        </div>
        <div class="weight-head">各格命中权重 <small>权重越大越容易停中，右侧为实际概率</small></div>
        <div class="weight-list">
          <div v-for="(c, i) in board" :key="'w' + i" class="weight-row">
            <span class="w-no">{{ i + 1 }}</span>
            <span class="w-name">{{ c.sym === 'lucky' ? '幸运' : (SYM_NAMES[c.sym] ?? c.sym) }}<b>{{ c.sym === 'lucky' ? '' : (c.size === 'big' ? '大' : '小') }}</b></span>
            <input type="number" min="0" max="1000000" step="1" :value="c.hitWeight"
                   @input="setWeight(i, Number(($event.target as HTMLInputElement).value))" />
            <span class="w-pct">{{ hitPercent(i) }}%</span>
          </div>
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
.no-mult { width: 76px; text-align: right; font-variant-numeric: tabular-nums; }

.board-tip { font-size: 10px; line-height: 1.5; color: var(--hint); margin: 0 0 4px; }
.board-square { position: relative; width: min(100%, 300px); aspect-ratio: 1 / 1; margin: 4px auto 10px; border: 1px solid var(--border); border-radius: 12px; background: linear-gradient(155deg, #FFFCF2, #EDE3CC); }
.board-square::before { content: ""; position: absolute; inset: 19%; border: 1px dashed rgba(168, 50, 50, .18); border-radius: 10px; pointer-events: none; }
.sq-hub { position: absolute; left: 50%; top: 50%; transform: translate(-50%, -50%); width: 52%; height: 52%; border: 1px solid var(--gold-line); border-radius: 12px; background: rgba(255, 255, 255, .55); display: flex; align-items: center; justify-content: center; font-family: serif; font-size: 12px; letter-spacing: 4px; color: var(--gold); pointer-events: none; }
.sq-cell { position: absolute; width: 11.5%; height: 12.6%; transform: translate(-50%, -50%); border: 1px solid var(--border); border-radius: 6px; background: var(--card); display: flex; flex-direction: column; align-items: center; justify-content: center; line-height: 1.05; cursor: grab; z-index: 2; }
.sq-cell.small { border-color: var(--gold-line); background: #FFFAEF; }
.sq-cell.big { border-color: var(--accent); background: var(--accent-soft); color: var(--accent); }
.sq-cell.lucky { border-color: var(--gold); background: var(--gold-soft, rgba(184, 135, 58, .14)); color: var(--gold, #B8873A); }
.sq-cell.picked { outline: 2px solid var(--accent); outline-offset: 1px; }
.sq-no { position: absolute; top: -6px; left: -3px; font-size: 7px; color: var(--hint); background: var(--card); border-radius: 4px; padding: 0 1px; }
.sq-name { font-size: 9px; font-weight: 600; white-space: nowrap; }
.sq-sz { font-size: 8px; color: var(--hint); }
.sz-btn { position: absolute; right: -5px; bottom: -5px; width: 14px; height: 14px; border: 1px solid var(--border); border-radius: 50%; background: var(--card); color: var(--accent); font-size: 9px; line-height: 1; padding: 0; display: flex; align-items: center; justify-content: center; z-index: 3; }
.weight-head { font-size: 12px; margin: 2px 0 6px; }
.weight-head small { font-size: 9px; color: var(--hint); }
.weight-list { display: flex; flex-direction: column; gap: 4px; }
.weight-row { display: flex; align-items: center; gap: 8px; min-width: 0; padding: 4px 8px; border: 1px dashed var(--border); border-radius: 8px; background: #FFFCF5; }
.w-no { font-size: 11px; color: var(--hint); width: 22px; flex: none; font-variant-numeric: tabular-nums; }
.w-name { font-size: 12px; flex: 1; min-width: 0; white-space: nowrap; }
.w-name b { font-weight: normal; color: var(--hint); margin-left: 3px; }
.weight-row input { width: 96px; flex: none; border: 1px solid var(--border); border-radius: 6px; padding: 5px 6px; font-size: 12px; background: #FBF8F0; color: var(--ink); text-align: right; }
.w-pct { font-size: 12px; color: var(--accent); width: 64px; flex: none; text-align: right; font-variant-numeric: tabular-nums; }

.actions { display: flex; gap: 8px; padding: 4px 0; }
.actions .btn { margin: 0; flex: 1; }
</style>

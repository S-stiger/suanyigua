<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue';
import NavBar from '../../shared/components/NavBar.vue';
import TurtleShell from '../components/TurtleShell.vue';
import CoinIcon from '../components/CoinIcon.vue';
import HexagramView from '../components/HexagramView.vue';
import { tossCoins } from '../domain/casting';
import { changedCast, hexName } from '../domain/hexagram';
import type { CastTuple, CoinFace, YaoValue } from '../domain/types';
import { VALUE_NAMES } from '../data/trigrams';
import { addRecord, app, confirmBox, go, showBook } from '../../app/stores/app';
import { flyCoinsIntoTurtle, flyCoinsToTarget } from '../utils/animation';
import { formatTime, type HoldRecord } from '../utils/storage';

interface CoinStyle { dx: number; dy: number; rot: number }
const blankStyle = (): CoinStyle => ({ dx: 0, dy: 0, rot: 0 });

const cast = ref<YaoValue[]>([]);
const holds = ref<HoldRecord[]>([]);
const faces = ref<CoinFace[]>(['字', '字', '字']);
const flipping = ref<[boolean, boolean, boolean]>([false, false, false]);
const scatterStyles = ref<CoinStyle[]>([blankStyle(), blankStyle(), blankStyle()]);
const scattered = ref(false);
const turtleReady = ref(false);
const turtleShaking = ref(false);
const busy = ref(false);
const holding = ref(false);
const charge = ref(0);
const status = ref('');
const landIdx = ref(-1);
const coinsOpacity = ref(1);
/** 克隆铜钱起飞后，原始铜钱需要立即隐藏，不能走 .16s 淡出，否则会留下残影 */
const coinsNoFade = ref(false);
const coinsRoot = ref<HTMLElement | null>(null);

const timers: number[] = [];
let holdTimer: number | undefined;
let holdStart = 0;

function later(fn: () => void, ms: number): void {
  timers.push(window.setTimeout(fn, ms));
}
function clearAllTimers(): void {
  timers.forEach((id) => window.clearTimeout(id));
  timers.length = 0;
  if (holdTimer) window.clearInterval(holdTimer);
  holdTimer = undefined;
}

function reset(): void {
  clearAllTimers();
  cast.value = [];
  holds.value = [];
  faces.value = ['字', '字', '字'];
  flipping.value = [false, false, false];
  scatterStyles.value = [blankStyle(), blankStyle(), blankStyle()];
  scattered.value = false;
  turtleReady.value = false;
  turtleShaking.value = false;
  busy.value = false;
  holding.value = false;
  charge.value = 0;
  status.value = '';
  landIdx.value = -1;
  coinsOpacity.value = 1;
  coinsNoFade.value = false;
}

watch(() => app.sessionId, reset, { immediate: true });
onBeforeUnmount(clearAllTimers);

function flipCoin(i: number): void {
  if (busy.value || holding.value || scattered.value || flipping.value[i]) return;
  flipping.value[i] = true;
  later(() => { faces.value[i] = faces.value[i] === '字' ? '背' : '字'; }, 250);
  later(() => { flipping.value[i] = false; }, 520);
}

function startHold(e: PointerEvent): void {
  if (e.cancelable) e.preventDefault();
  if (busy.value || holding.value || cast.value.length >= 6 || app.bookBusy) return;
  holding.value = true;
  holdStart = Date.now();
  charge.value = 0;
  holdTimer = window.setInterval(() => {
    const d = Date.now() - holdStart;
    charge.value = Math.min(100, d / 30);
    status.value = `已蓄力 ${(d / 1000).toFixed(1)} 秒 · 松手掷钱`;
  }, 80);
}

function endHold(): void {
  if (!holding.value) return;
  holding.value = false;
  if (holdTimer) window.clearInterval(holdTimer);
  holdTimer = undefined;
  charge.value = 0;
  const dur = Date.now() - holdStart;
  doCast(dur, Date.now());
}

function finishCast(): void {
  const tuple = cast.value as unknown as CastTuple;
  const ben = hexName(tuple);
  const bian = hexName(changedCast(tuple));
  const index = addRecord({
    question: app.question,
    cast: [...cast.value],
    holds: [...holds.value],
    ben,
    bian,
    time: formatTime(new Date()),
  });
  app.current = index;
  app.readonly = false;
  showBook(cast.value);
}

/** 松手瞬间已由 domain 的随机源定卦；后续动画只呈现过程 */
function doCast(dur: number, at: number): void {
  if (busy.value || cast.value.length >= 6 || app.bookBusy) return;
  busy.value = true;
  const landYao = cast.value.length;
  const toss = tossCoins();
  const value = toss.value;
  const nextFaces: CoinFace[] = [...toss.coins];
  const shakeMs = Math.max(450, Math.round(dur));
  const flyLayer = document.getElementById('flyLayer') as HTMLElement | null;

  const settle = (): void => {
    cast.value.push(value);
    holds.value.push({ dur: Math.max(1, dur), at });
    status.value = `${VALUE_NAMES[value]} ${value} · ${value === 6 || value === 9 ? '动爻' : '静爻'} · 蓄力 ${(dur / 1000).toFixed(1)}s`;
    landIdx.value = landYao;
    later(() => { if (landIdx.value === landYao) landIdx.value = -1; }, 520);
    busy.value = false;
    if (cast.value.length >= 6) {
      later(finishCast, 760);
    } else {
      faces.value = ['字', '字', '字'];
      scatterStyles.value = [blankStyle(), blankStyle(), blankStyle()];
      scattered.value = false;
      coinsOpacity.value = 1;
      coinsNoFade.value = false;
    }
  };

  if (!flyLayer || !coinsRoot.value) { settle(); return; }

  // ① 铜钱入壳
  status.value = '铜钱入壳 · 静心待卦';
  turtleShaking.value = false;
  turtleReady.value = true;
  coinsNoFade.value = true;
  flyCoinsIntoTurtle(coinsRoot.value, flyLayer, () => {
    // ② 摇壳：频率固定 0.4s，总时长等于蓄力时长
    status.value = `龟壳摇动中 · ${(shakeMs / 1000).toFixed(1)} 秒`;
    turtleShaking.value = true;
    later(() => {
      turtleShaking.value = false;
      turtleReady.value = false;
      // ③ 铜钱随机散落
      faces.value = nextFaces;
      scatterStyles.value = nextFaces.map(() => ({
        dx: Math.round((Math.random() - 0.5) * 100),
        dy: Math.round((Math.random() - 0.5) * 56),
        rot: Math.round((Math.random() - 0.5) * 60),
      }));
      scattered.value = true;
      coinsNoFade.value = false;
      coinsOpacity.value = 1;
      status.value = '铜钱落定 · 静观其变';
      // ④ 停留 1.8 秒
      later(() => {
        status.value = '铜钱归于一爻…';
        const target = document.querySelector(`.gua-line[data-i="${landYao}"] .gmark`) as HTMLElement | null;
        if (!target || !coinsRoot.value) { settle(); return; }
        // ⑤ 飞集落爻：第 N 次 → 第 N 爻
        coinsNoFade.value = true;
        flyCoinsToTarget(target, coinsRoot.value, flyLayer, settle);
        coinsOpacity.value = 0;
      }, 1800);
    }, shakeMs);
  });
  // 克隆铜钱已在同一位置起飞，原始铜钱立即隐藏，避免"原地不动、摇壳时才消失"
  coinsOpacity.value = 0;
}

function onBack(): void {
  if (app.bookBusy || busy.value) return;
  confirmBox('放弃本次起卦', '当前进度将不会保存，确定返回吗？', () => go('home'));
}

onMounted(() => {
  window.addEventListener('pointerup', endHold);
  window.addEventListener('pointercancel', endHold);
});
onBeforeUnmount(() => {
  window.removeEventListener('pointerup', endHold);
  window.removeEventListener('pointercancel', endHold);
});
</script>

<template>
  <section class="screen" v-show="app.screen === 'cast'">
    <NavBar title="起卦" :back="true" @back="onBack" />
    <div class="center">
      <div class="hint">默念你的问题 · 心诚则灵</div>
      <div style="font-size:15px;margin:6px 0 0">{{ app.question }}</div>
      <div class="cast-stage">
        <TurtleShell :class="{ ready: turtleReady, shake: turtleShaking }" />
        <div ref="coinsRoot" class="coins" :class="{ shaking: holding, appear: scattered, 'no-fade': coinsNoFade }" :style="{ opacity: coinsOpacity }">
          <div
            v-for="(face, i) in faces"
            :key="i"
            class="coin-wrap"
            :class="{ appear: scattered }"
            :style="scattered ? { '--dx': scatterStyles[i].dx + 'px', '--dy': scatterStyles[i].dy + 'px', '--rot': scatterStyles[i].rot + 'deg' } : undefined"
            @click="flipCoin(i)"
          >
            <CoinIcon :face="face" :flipping="flipping[i]" />
            <span class="coin-face">{{ face }}</span>
          </div>
        </div>
      </div>
      <div class="hint" style="margin:-2px 0 6px">轻点铜钱翻面 · 长按蓄力起卦</div>
      <div style="font-size:14px">第 {{ Math.min(cast.length + 1, 6) }} 次 / 共 6 次</div>
      <div class="progress"><span v-for="i in 6" :key="i" class="dot" :class="{ on: i <= cast.length }"></span></div>
      <div class="hint" style="min-height:18px">{{ status }}</div>
    </div>

    <button
      class="btn primary shake-btn"
      :class="{ holding, busy }"
      type="button"
      :disabled="busy || cast.length >= 6"
      @pointerdown="startHold"
    >
      <span class="charge" :style="{ width: charge + '%' }"></span>
      <svg viewBox="0 0 48 34" width="36" height="26" aria-hidden="true">
        <g fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" opacity=".9">
          <path d="M12 9 Q17 3 22 8" /><path d="M28 7 Q33 1 38 6" />
        </g>
        <g>
          <circle cx="16" cy="21" r="10.5" fill="url(#coinGoldDark)" stroke="#6E531F" stroke-width="1" />
          <circle cx="16" cy="21" r="8.5" fill="none" stroke="#A5823C" stroke-width=".6" opacity=".8" />
          <text x="16" y="15.5" font-family="serif" font-size="6.5" font-weight="700" fill="#4E3812" text-anchor="middle">乾</text>
          <text x="16" y="29" font-family="serif" font-size="6.5" font-weight="700" fill="#4E3812" text-anchor="middle">坤</text>
          <rect x="13.5" y="18.5" width="5" height="5" fill="#F4E8C6" stroke="#6E531F" stroke-width=".9" />
        </g>
        <g>
          <circle cx="32" cy="20" r="10.5" fill="url(#coinGold)" stroke="#6E531F" stroke-width="1" />
          <circle cx="32" cy="20" r="8.5" fill="none" stroke="#A5823C" stroke-width=".6" opacity=".8" />
          <text x="32" y="14.5" font-family="serif" font-size="6.5" font-weight="700" fill="#4E3812" text-anchor="middle">通</text>
          <text x="32" y="28" font-family="serif" font-size="6.5" font-weight="700" fill="#4E3812" text-anchor="middle">寶</text>
          <rect x="29.5" y="17.5" width="5" height="5" fill="#F4E8C6" stroke="#6E531F" stroke-width=".9" />
        </g>
      </svg>
      <span>{{ holding ? '凝 神 蓄 力' : '长按蓄力 · 松手起卦' }}</span>
    </button>

    <div class="section-title">已得之爻 <span class="hint" style="font-weight:400">（自下而上成卦）</span></div>
    <HexagramView :cast="cast" :with-pending="true" :land-idx="landIdx" />
  </section>
</template>

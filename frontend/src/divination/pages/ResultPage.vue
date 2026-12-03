<script setup lang="ts">
import { computed } from 'vue';
import HexagramGlyph from '../components/HexagramGlyph.vue';
import HexagramView from '../components/HexagramView.vue';
import NavBar from '../../shared/components/NavBar.vue';
import { HEX_DATA } from '../data/hexagrams';
import { changedCast, movingCount } from '../domain/hexagram';
import { interpret } from '../domain/interpretation';
import { focusReading } from '../domain/questionFocus';
import type { CastTuple } from '../domain/types';
import { app, go } from '../../app/stores/app';
import { contextOf } from '../utils/context';

const record = computed(() => app.history[app.current] ?? null);
const tuple = computed<CastTuple>(() => (record.value?.cast ?? [7, 7, 7, 7, 7, 7]) as unknown as CastTuple);
const interpretation = computed(() => (record.value ? interpret(tuple.value) : null));
const benData = computed(() => {
  const name = interpretation.value?.benName;
  return name ? HEX_DATA[name] : null;
});
const changed = computed(() => changedCast(tuple.value));
const moving = computed(() => (record.value ? movingCount(tuple.value) : 0));
const context = computed(() => (record.value ? contextOf(record.value.holds) : null));
const focus = computed(() => (
  record.value && interpretation.value && benData.value
    ? focusReading(record.value.question, interpretation.value.benName, interpretation.value)
    : null
));

function back(): void {
  go(app.readonly ? 'history' : 'home');
}
</script>

<template>
  <section class="screen result-screen" v-show="app.screen === 'result'">
    <NavBar title="卦象解读" :back="true" @back="back" />
    <template v-if="record && interpretation && benData">
      <div class="hint">你的问题</div>
      <div class="focus-question">{{ record.question }}</div>

      <div v-if="focus" class="card focus-card">
        <div class="focus-top">
          <span class="focus-seal">问</span>
          <span class="focus-topic">{{ focus.topic }}</span>
          <span class="focus-source">依据 {{ focus.source }}</span>
        </div>
        <div class="focus-lens"><b>着眼点</b> {{ focus.lens }}</div>
        <div v-if="focus.boundary" class="focus-boundary">{{ focus.boundary }}</div>
        <div class="focus-reading">{{ focus.reading }}</div>
        <div class="focus-reflect">再问自己一句：{{ focus.reflection }}</div>
      </div>

      <HexagramView :cast="record.cast" />

      <div v-if="context" class="card ctx-card">
        <div class="hint">起卦心象 · 时机</div>
        <div class="ctx-row"><b>{{ context.mind.key }}</b> · 平均蓄力 {{ (context.avgMs / 1000).toFixed(1) }} 秒（六次）</div>
        <div class="ctx-note">{{ context.mind.tip }}</div>
        <div class="ctx-row">起卦于 <b>{{ context.sc }}时</b> · {{ context.scTip }}</div>
        <div class="ctx-foot">蓄力时长与时机作为本次起卦的状态记录纳入解读参考；不改变铜钱概率与卦象生成。</div>
      </div>

      <div class="hex-pair">
        <div class="hex-card">
          <div class="tag">本 卦</div>
          <div class="pic"><HexagramGlyph :cast="record.cast" /></div>
          <div class="nm">{{ interpretation.benName }}</div>
        </div>
        <template v-if="moving > 0">
          <div class="hex-arrow">→</div>
          <div class="hex-card bian">
            <div class="tag">变 卦</div>
            <div class="pic"><HexagramGlyph :cast="changed" /></div>
            <div class="nm">{{ interpretation.bianName }}</div>
          </div>
        </template>
      </div>

      <div class="section-title interp-title">解读 <span class="st-note">以《周易》卦爻辞为据</span></div>
      <div class="card interp-card">
        <div class="interp-head">
          <div class="interp-seal">卦</div>
          <div>
            <div class="interp-kicker">本卦解读 · 据《周易》卦爻辞</div>
            <div class="interp-title-main">{{ interpretation.benName }}<small>卦</small></div>
          </div>
        </div>

        <div class="interp-block">
          <div class="blk-head"><span class="blk-num">壹</span><span class="blk-label">卦辞原文</span></div>
          <div class="interp-quote">{{ benData.text }}</div>
          <div class="interp-plain"><span class="tag">白话</span><span>{{ benData.p }}</span></div>
        </div>

        <div class="interp-block">
          <div class="blk-head"><span class="blk-num">贰</span><span class="blk-label">卦义</span></div>
          <div class="blk-body">{{ benData.c }}</div>
        </div>

        <div class="interp-block">
          <div class="blk-head"><span class="blk-num">叁</span><span class="blk-label">所处之境</span></div>
          <div class="blk-body">{{ benData.s }}</div>
        </div>

        <div class="interp-block action">
          <div class="blk-head"><span class="blk-num">肆</span><span class="blk-label">行动参考</span></div>
          <div class="action-body">{{ benData.a }}</div>
        </div>

        <div class="interp-block rule">
          <div class="blk-head"><span class="blk-num">伍</span><span class="blk-label">取辞依据</span><span class="rule-count">{{ moving }} 个动爻</span></div>
          <div class="blk-body">{{ interpretation.rule }}</div>

          <div v-if="interpretation.bianText" class="bian-quote">
            <div class="bq-t">变卦卦辞 · {{ interpretation.bianName }}</div>
            <div class="bq-s">{{ interpretation.bianText }}</div>
            <div class="bq-p">{{ HEX_DATA[interpretation.bianName]?.p }}</div>
          </div>

          <div v-if="interpretation.citations.length" class="yao-list">
            <div v-for="(item, i) in interpretation.citations" :key="i" class="yao-item">
              <span class="yao-dot">爻</span>
              <div class="yao-content">
                <div class="yao-t">{{ item.label }}</div>
                <div class="yao-s">{{ item.line.s }}</div>
                <div class="yao-p">{{ item.line.p }}</div>
                <div class="yao-tip">{{ item.line.tip }}</div>
              </div>
            </div>
          </div>

          <div v-if="interpretation.extra?.length" class="yao-list">
            <div class="yao-item">
              <span class="yao-dot">用</span>
              <div class="yao-content">
                <div class="yao-t">用九 / 用六</div>
                <div class="yao-s">{{ interpretation.extra.join('；') }}</div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="rule-line">按 {{ moving }} 个动爻取辞：{{ interpretation.rule }}</div>
      <div class="disclaimer result">内容基于《周易》文本与传统文化视角，仅供文化体验与决策参考，不构成任何现实承诺。</div>
      <button v-if="!app.readonly" class="btn" type="button" @click="go('ask')">再问一个</button>
    </template>
  </section>
</template>

<style scoped>
.focus-question { font-size: 15px; margin: 6px 0 12px; line-height: 1.6; }
.focus-card { margin-bottom: var(--gap); border-left: 3px solid var(--accent); }
.focus-top { display: flex; align-items: center; gap: 8px; }
.focus-seal { display: inline-flex; align-items: center; justify-content: center; width: 24px; height: 24px; border-radius: 6px; background: var(--accent); color: #FFFDF8; font-family: serif; font-size: 14px; }
.focus-topic { font-family: serif; font-size: 16px; font-weight: 600; letter-spacing: 1px; }
.focus-source { margin-left: auto; font-size: 11px; color: var(--hint); }
.focus-lens { margin-top: 9px; font-size: 12px; color: var(--muted); line-height: 1.6; }
.focus-lens b { color: var(--accent); font-weight: 600; margin-right: 4px; }
.focus-boundary { margin-top: 9px; padding: 8px 10px; border-radius: 8px; background: rgba(168, 50, 50, .07); border: 1px solid rgba(168, 50, 50, .18); color: var(--accent); font-size: 12px; line-height: 1.65; }
.focus-reading { margin-top: 9px; font-size: 13px; line-height: 1.85; color: var(--ink); text-align: justify; }
.focus-reflect { margin-top: 9px; padding-top: 8px; border-top: 1px dashed var(--border); font-size: 12px; color: var(--muted); line-height: 1.6; }
</style>

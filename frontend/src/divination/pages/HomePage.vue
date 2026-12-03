<script setup lang="ts">
import HomeLogo from '../components/HomeLogo.vue';
import NavBar from '../../shared/components/NavBar.vue';
import { app, go, openRecord, type Screen } from '../../app/stores/app';
import { auth, ensureAuth, openLogin } from '../../app/stores/auth';

async function requireLogin(next: () => void): Promise<void> {
  await ensureAuth();
  if (!auth.loggedIn) {
    openLogin(next);
    return;
  }
  next();
}

function goto(screen: Screen): void {
  void requireLogin(() => go(screen));
}

function openLatest(): void {
  void requireLogin(() => {
    if (app.history.length) openRecord(app.history.length - 1);
  });
}
</script>

<template>
  <section class="screen" v-show="app.screen === 'home'">
    <NavBar title="算一卦" :back="true" @back="go('menu')" />
    <div class="home-hero">
      <HomeLogo />
      <h1 class="home-title">算一卦</h1>
      <p class="home-sub">以易为镜 · 以决为用</p>
    </div>
    <div class="home-verse">易有太极，是生两仪，两仪生四象，四象生八卦<small>——《周易·系辞上》</small></div>
    <div class="bagua-chars">☰ ☱ ☲ ☳ ☴ ☵ ☶ ☷</div>
    <div class="home-ornament">◆ ───── ◆</div>
    <button class="btn primary home-start" type="button" @click="goto('ask')">开 始 起 卦</button>

    <div class="section-title">最近一次</div>
    <div v-if="app.history.length" class="card" role="button" tabindex="0" @click="openLatest">
      <div class="hint">{{ app.history[app.history.length - 1].time }}</div>
      <div style="margin:8px 0;font-size:15px">{{ app.history[app.history.length - 1].question }}</div>
      <div class="muted" style="font-size:13px">
        {{ app.history[app.history.length - 1].ben }}
        {{ app.history[app.history.length - 1].bian !== app.history[app.history.length - 1].ben
          ? '→ ' + app.history[app.history.length - 1].bian
          : '· 无动爻' }}
      </div>
    </div>
    <div v-else class="card"><div class="hint">还没有起过卦，问一个问题开始吧。</div></div>

    <div style="margin-top:22px"><button class="btn ghost" style="margin:0" type="button" @click="goto('history')">历史记录</button></div>
    <p class="disclaimer">文化参考 · 非命运预测</p>
  </section>
</template>

<script setup lang="ts">
import NavBar from '../../shared/components/NavBar.vue';
import { app, go, type Screen } from '../stores/app';
import { auth, openLogin } from '../stores/auth';

function enterFeature(screen: Screen): void {
  if (!auth.loggedIn) {
    openLogin(() => go(screen));
    return;
  }
  go(screen);
}
</script>

<template>
  <section class="screen menu-screen" v-show="app.screen === 'menu'">
    <NavBar title="功能菜单" />

    <div class="menu-head">
      <svg class="menu-taiji" viewBox="0 0 80 80" aria-hidden="true">
        <circle cx="40" cy="40" r="36" fill="#F7F4ED" stroke="#C9B896" stroke-width="1" />
        <path d="M40 4 A36 36 0 0 1 40 76 A18 18 0 0 1 40 40 A18 18 0 0 0 40 4 Z" fill="#2B2B2B" />
        <circle cx="40" cy="22" r="5" fill="#2B2B2B" />
        <circle cx="40" cy="58" r="5" fill="#F7F4ED" />
      </svg>
      <h1>所有功能</h1>
      <p>一器一用 · 各从其时</p>
    </div>

    <div class="feature-list">
      <button class="feature-card" type="button" @click="enterFeature('home')">
        <span class="feature-icon">
          <svg viewBox="0 0 48 48" aria-hidden="true">
            <circle cx="24" cy="24" r="20" fill="none" stroke="#C9B896" stroke-width="1" />
            <circle cx="24" cy="24" r="16" fill="none" stroke="#D8C9A8" stroke-width=".8" />
            <path d="M24 8 A16 16 0 0 1 24 40 A8 8 0 0 1 24 24 A8 8 0 0 0 24 8 Z" fill="#2B2B2B" />
            <circle cx="24" cy="16" r="3.4" fill="#2B2B2B" />
            <circle cx="24" cy="32" r="3.4" fill="#F7F4ED" />
          </svg>
        </span>
        <span class="feature-body">
          <b>算一卦</b>
          <small>铜钱六爻 · 周易逐卦解读</small>
        </span>
        <span class="feature-arrow" aria-hidden="true">›</span>
      </button>

      <button class="feature-card" type="button" @click="enterFeature('slot')">
        <span class="feature-icon">
          <svg viewBox="0 0 48 48" aria-hidden="true">
            <rect x="7" y="8" width="34" height="32" rx="5" fill="none" stroke="#B8873A" stroke-width="2" />
            <rect x="11" y="12" width="26" height="16" rx="2" fill="#F7F4ED" stroke="#D8C9A8" stroke-width="1" />
            <circle cx="18" cy="20" r="3.2" fill="#A83232" />
            <circle cx="24" cy="20" r="3.2" fill="#B8873A" />
            <circle cx="30" cy="20" r="3.2" fill="#3E7A46" />
            <rect x="14" y="32" width="20" height="4" rx="2" fill="#B9A982" />
          </svg>
        </span>
        <span class="feature-body">
          <b>老虎机</b>
          <small>街机跑灯 · 水果机</small>
        </span>
        <span class="feature-arrow" aria-hidden="true">›</span>
      </button>

      <button class="feature-card" type="button" @click="enterFeature('points')">
        <span class="feature-icon">
          <svg viewBox="0 0 48 48" aria-hidden="true">
            <circle cx="24" cy="24" r="18" fill="none" stroke="#B8873A" stroke-width="2" />
            <path d="M24 12v24M17 18h10a4 4 0 0 1 0 8h-6a4 4 0 0 0 0 8h10" fill="none" stroke="#A83232" stroke-width="2.5" stroke-linecap="round" />
          </svg>
        </span>
        <span class="feature-body">
          <b>积分秘钥</b>
          <small>输入秘钥 · 兑换积分</small>
        </span>
        <span class="feature-arrow" aria-hidden="true">›</span>
      </button>

      <button v-if="auth.role === 'ADMIN'" class="feature-card" type="button" @click="enterFeature('admin')">
        <span class="feature-icon">
          <svg viewBox="0 0 48 48" aria-hidden="true">
            <circle cx="24" cy="24" r="18" fill="none" stroke="#B8873A" stroke-width="2" />
            <path d="M24 10l2.5 5.5 6 .8-4.4 4.2 1.1 6-5.2-2.8-5.2 2.8 1.1-6-4.4-4.2 6-.8z" fill="#A83232" />
            <path d="M15 32h18" stroke="#B8873A" stroke-width="2" stroke-linecap="round" />
          </svg>
        </span>
        <span class="feature-body">
          <b>参数配置</b>
          <small>管理员 · 数值与积分秘钥</small>
        </span>
        <span class="feature-arrow" aria-hidden="true">›</span>
      </button>
    </div>

    <div class="menu-foot">
      <div class="bagua-chars">☰ ☱ ☲ ☳ ☴ ☵ ☶ ☷</div>
      <div class="home-ornament">◆ ───── ◆</div>
      <p class="disclaimer">文化参考 · 非命运预测</p>
    </div>
  </section>
</template>

<style scoped>
.menu-screen { display: flex; flex-direction: column; }
.menu-head { display: flex; flex-direction: column; align-items: center; margin-top: clamp(10px, 3vh, 26px); }
.menu-taiji { width: clamp(56px, 10vh, 76px); height: clamp(56px, 10vh, 76px); filter: drop-shadow(0 4px 8px rgba(90, 60, 20, .14)); }
.menu-head h1 { font-family: serif; font-size: clamp(20px, 3.6vh, 27px); letter-spacing: 8px; margin: calc(var(--gap) * .8) 0 2px; }
.menu-head p { font-size: clamp(11px, 1.7vh, 13px); color: var(--muted); letter-spacing: 2px; margin: 0; }

.feature-list { display: flex; flex-direction: column; gap: var(--gap); margin-top: clamp(16px, 4vh, 34px); }
.feature-card { display: flex; align-items: center; gap: 14px; width: 100%; min-height: clamp(66px, 11vh, 88px); padding: 12px 14px; border: 1px solid var(--border); border-radius: 16px; background: var(--card); box-shadow: 0 4px 18px rgba(43, 43, 43, .05); text-align: left; color: var(--ink); transition: border-color .15s, transform .1s; }
.feature-card:not(.coming):active { transform: scale(.99); }
.feature-card:not(.coming):hover { border-color: var(--accent); }
.feature-icon { display: flex; align-items: center; justify-content: center; width: clamp(42px, 7vh, 54px); height: clamp(42px, 7vh, 54px); flex: 0 0 auto; border-radius: 12px; background: linear-gradient(140deg, #FBF6E9, #EFE5CE); }
.feature-icon svg { width: 100%; height: 100%; display: block; }
.feature-icon.placeholder { font-size: 22px; color: #B9A982; border: 1px dashed #D8C9A8; background: transparent; }
.feature-body { display: flex; flex-direction: column; gap: 4px; min-width: 0; }
.feature-body b { font-family: serif; font-size: clamp(16px, 2.4vh, 19px); letter-spacing: 2px; font-weight: 600; }
.feature-body small { font-size: clamp(11px, 1.7vh, 13px); color: var(--muted); }
.feature-arrow { margin-left: auto; font-size: 22px; color: var(--accent); }
.feature-badge { margin-left: auto; font-size: 11px; color: var(--hint); border: 1px dashed var(--border); border-radius: 999px; padding: 3px 8px; white-space: nowrap; }
.coming { opacity: .62; border-style: dashed; }
.coming .feature-badge { color: var(--muted); }

.menu-foot { margin-top: auto; text-align: center; }
.menu-foot .bagua-chars { margin: 0; }
.menu-foot .disclaimer { margin: calc(var(--gap) * .6) 0 0; }
</style>

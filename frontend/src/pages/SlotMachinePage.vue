<script setup lang="ts">
/**
 * 老虎机页面：视觉与动画沿用交互原型，所有结果由服务端决定。
 * 每局开始前先拉取最新配置（管理员改动即时生效），再播放动画。
 */
import { onMounted, onBeforeUnmount, ref } from 'vue';
import { slotApi } from '../slot/slotApi';
import { createSlotGame } from '../slot/slotGame';
import '../slot/slot.css';
import { app, go } from '../stores/app';

const root = ref<HTMLElement | null>(null);
let controller: { start: () => Promise<void>; destroy: () => void } | null = null;

onMounted(() => {
  if (!root.value) return;
  const scope = root.value;
  const $ = (id: string) => scope.querySelector<HTMLElement>('#' + id)!;
  const game = createSlotGame({
    root: scope,
    $,
    api: slotApi,
    goBack: () => go('menu'),
  });
  controller = game;
  void game.start();
});

onBeforeUnmount(() => controller?.destroy());
</script>

<template>
  <section class="screen slot-screen slot-page" v-show="app.screen === 'slot'" ref="root">
    <div class="phone">
      <!-- 顶栏 -->
      <header class="navbar">
        <button class="nav-back" id="backBtn" aria-label="返回"></button>
        <div class="nav-title">老 虎 机</div>
        <div class="nav-side">
          <button class="nav-btn" id="soundBtn">♪ 音效</button>
          <button class="nav-btn" id="debugBtn">调参</button>
          <button class="nav-btn" id="rulesBtn">规则</button>
        </div>
      </header>

      <!-- 积分 -->
      <div class="points-row">
        <div class="points-main"><span class="points-label">积分</span><span class="points-num" id="pointsNum">1,000</span></div>
        <button class="relief-btn" id="reliefBtn" style="display:none">领取救济金 +500</button>
      </div>

      <!-- 灯盘 -->
      <div class="board" id="board">
        <div class="hub" id="hub">
          <div class="hub-state" id="hubState">准 备 中</div>
          <div class="hub-ico" id="hubIco"></div>
          <div class="hub-name" id="hubName">—</div>
          <div class="hub-odds" id="hubOdds"></div>
          <div class="hub-score" id="hubScore"></div>
        </div>
      </div>

      <!-- 赔率 -->
      <div class="odds-line" id="oddsLine">上轮赔率：— <span class="sep">·</span> 押分后点「跑一次」</div>

      <!-- 押注 -->
      <div class="bet-panel" id="betPanel"></div>
      <div class="bet-foot">
        <span class="total">总押注 <b id="totalBet">0</b> / 500</span>
        <button class="clear-btn" id="clearBtn">全部押分 +1</button>
      </div>

      <button class="spin-btn" id="spinBtn" disabled>请 先 押 分</button>

      <div class="toast" id="toast"></div>
      <div class="win-pop" id="winPop"><div class="big" id="winBig">+0</div><div class="small" id="winSmall">本次获得</div></div>

      <!-- 规则 -->
      <div class="overlay" id="rulesOverlay">
        <div class="modal">
          <div class="modal-head"><h3>玩 法 规 则</h3><button class="modal-close" data-close="rulesOverlay">×</button></div>
          <div class="modal-body" id="rulesBody"></div>
          <div class="modal-foot"><button class="primary" data-close="rulesOverlay">知道了</button></div>
        </div>
      </div>

      <!-- 特殊奖演出 -->
      <div class="overlay" id="awardOverlay">
        <div class="award-modal" id="awardBox"></div>
      </div>

      <!-- 比倍 -->
      <div class="overlay" id="doubleOverlay">
        <div class="modal double-modal">
          <div class="modal-head"><h3>比 倍 猜 大 小</h3><button class="modal-close" id="doubleSkipTop">×</button></div>
          <div class="modal-body">
            <div class="double-stake"><div class="lbl">当前比倍本金</div><div class="num" id="doubleStake">0</div></div>
            <div class="double-reveal">
              <div class="dice" id="dice">?</div>
              <div class="dice-hint" id="diceHint">猜小 = 1~6　猜大 = 7~12</div>
            </div>
            <div class="double-result" id="doubleResult"></div>
            <div class="double-btns">
              <button class="guess" id="guessSmall">猜 小 (1-6)</button>
              <button class="guess" id="guessBig">猜 大 (7-12)</button>
            </div>
            <div class="double-btns">
              <button id="cashoutBtn">收手落袋</button>
            </div>
            <div class="debug-note" id="doubleNote">最多连猜 5 次；猜错本金清零。本金未落袋前不计入积分。</div>
          </div>
        </div>
      </div>

      <!-- 二次确认 -->
      <div class="overlay" id="confirmOverlay">
        <div class="modal" style="width:82%">
          <div class="modal-head"><h3>提 示</h3></div>
          <div class="modal-body" style="text-align:center;padding:22px 16px" id="confirmText">确定放弃本次动画吗？</div>
          <div class="modal-foot"><button id="confirmNo">继续</button><button class="primary" id="confirmYes">放弃</button></div>
        </div>
      </div>

      <!-- 调参 -->
      <div class="overlay" id="debugOverlay">
        <div class="modal">
          <div class="modal-head"><h3>研 究 调 参</h3><button class="modal-close" data-close="debugOverlay">×</button></div>
          <div class="modal-body">
            <div class="debug-row"><label>停格符号</label><select id="dbgStop"></select></div>
            <div class="debug-row"><label>特殊奖</label><select id="dbgSpecial"></select></div>
            <div class="debug-row"><label>送灯次数</label><select id="dbgFree"></select></div>
            <div class="debug-row"><label>比倍结果</label><select id="dbgDouble"></select></div>
            <div class="debug-presets">
              <button data-preset="grandSlam">大满贯</button>
              <button data-preset="nineLights">九莲宝灯</button>
              <button data-preset="bigThree">大三元</button>
              <button data-preset="bigFour">大四喜</button>
              <button data-preset="smallThree">小三元</button>
              <button data-preset="train">开火车</button>
              <button data-preset="luckyEat">幸运格吃掉</button>
              <button data-preset="free">演示送灯</button>
            </div>
            <div class="debug-note">以上仅影响本地原型演示，方便逐一查看演出；正式玩法全部由服务端决定。调参面板不属于产品界面。</div>
          </div>
          <div class="modal-foot">
            <button id="resetPoints">重置积分为 1000</button>
            <button class="primary" data-close="debugOverlay">完成</button>
          </div>
        </div>
      </div>
    
    </div>
  </section>
</template>

<style>
.slot-screen { padding: 0; overflow: hidden; }
.slot-screen .phone { width: 100%; height: 100%; max-height: none; border-radius: 0; box-shadow: none; }
</style>

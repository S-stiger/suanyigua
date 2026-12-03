/**
 * 老虎机游戏引擎（由交互原型改造）。
 *
 * 职责：只负责「播放动画 + 交互」，所有结果由服务端决定，通过 ctx.api 获取。
 * - createSlotGame(ctx) 返回一个 { start, destroy } 控制器。
 * - ctx 注入：$（DOM 查询）、api（后端接口）、sfx（音效）、iconSVG/hubIcon（图标）、
 *   goBack（返回菜单）、isAdmin（是否管理员）。
 *
 * 关键：每局开始前先 ctx.api.config() 拉取最新配置（管理员改动即时生效），
 * 再用最新配置渲染灯盘/赔率，然后才调用 spin。
 */
import { iconSVG, hubIcon } from './slotIcons';
import { sfx, setSoundOn, isSoundOn } from './slotAudio';

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const rnd = (n) => Math.floor(Math.random() * n);
const fmt = (n) => (n ?? 0).toLocaleString('zh-CN');

/** 固定 8 门符号展示元数据（名称/颜色），赔率由服务端配置提供 */
const SYM_META = {
  apple: { name: '苹果', icon: 'apple' },
  orange: { name: '橘子', icon: 'orange' },
  grape: { name: '葡萄', icon: 'grape' },
  bell: { name: '铃铛', icon: 'bell' },
  watermelon: { name: '西瓜', icon: 'watermelon' },
  star: { name: '双星', icon: 'star' },
  seven: { name: '77', icon: 'seven' },
  bar: { name: 'BAR', icon: 'bar' },
};
const SYMBOL_IDS = Object.keys(SYM_META);
const SPECIAL_META = {
  grandSlam: { name: '大满贯', seal: '满', desc: '24 格全盘点亮 · 总押注 ×200' },
  nineLights: { name: '九莲宝灯', seal: '莲', desc: '九格连亮 · 总押注 ×80' },
  bigThree: { name: '大三元', seal: '三', desc: '西瓜 + 双星 + 77 同开 · 总押注 ×40' },
  bigFour: { name: '大四喜', seal: '喜', desc: '四格同符号亮 · 总押注 ×30' },
  smallThree: { name: '小三元', seal: '小', desc: '橘子 + 葡萄 + 铃铛同开 · 总押注 ×15' },
  train: { name: '开火车', seal: '车', desc: '三节车厢逐节派彩 · 每节 ×5，共 ×15' },
};

export function createSlotGame(ctx) {
  const $ = ctx.$;
  const board = $('board');
  const betPanel = $('betPanel');
  const pointsNum = $('pointsNum');
  const spinBtn = $('spinBtn');
  const totalBetEl = $('totalBet');
  const oddsLine = $('oddsLine');
  const toastEl = $('toast');
  const winPop = $('winPop');
  const hub = $('hub');

  // 运行时状态（服务端为准）
  let config = null;          // 当前配置（每局前刷新）
  let points = 0;
  let reliefAvailable = false;
  let reliefUsed = false;
  let doubleStake = 0;
  let doubleCount = 0;
  let phase = 'idle';         // idle | spinning | settling | double
  let runId = 0;              // 动画代际，用于中断
  let lastIndex = 0;
  let destroyed = false;
  const bets = Object.fromEntries(SYMBOL_IDS.map((id) => [id, 0]));

  // 音效：引擎内 audio() 依赖模块 state，通过 isSoundOn 同步
  const audio = () => isSoundOn() ? true : false;

  function toast(msg, ms = 1700) {
    if (destroyed) return;
    toastEl.textContent = msg;
    toastEl.classList.add('show');
    clearTimeout(toast._t);
    toast._t = setTimeout(() => toastEl.classList.remove('show'), ms);
  }

  function symName(sym) {
    return sym === 'lucky' ? '幸运格' : (SYM_META[sym] ? SYM_META[sym].name : '—');
  }
  function symIconHTML(sym) {
    return sym === 'lucky' ? iconSVG('lucky') : (sym ? hubIcon(SYM_META[sym]?.icon || sym) : '');
  }
  function oddsText(id) {
    const o = config?.odds?.[id];
    if (!o) return '';
    return id === 'bar' ? `×${o.big}` : `小×${o.small} 大×${o.big}`;
  }
  function totalBet() {
    return SYMBOL_IDS.reduce((a, id) => a + bets[id], 0);
  }
  function maxBet() {
    return config?.economy?.maxBetPerSpin || 500;
  }

  // ---------- 渲染 ----------
  function renderBoard() {
    board.querySelectorAll('.lamp').forEach((el) => el.remove());
    if (!config) return;
    const margin = 8, span = 84, step = span / 6;
    const positions = [];
    for (let i = 0; i <= 6; i++) positions.push([margin + i * step, margin]);
    for (let i = 1; i <= 6; i++) positions.push([margin + span, margin + i * step]);
    for (let i = 5; i >= 0; i--) positions.push([margin + i * step, margin + span]);
    for (let i = 5; i >= 1; i--) positions.push([margin, margin + i * step]);
    config.board.forEach((cell, i) => {
      const el = document.createElement('div');
      el.className = 'lamp' + (cell.size === 'small' ? ' small' : '') + (cell.sym === 'lucky' ? ' lucky' : '');
      el.dataset.i = i;
      el.style.left = positions[i][0] + '%';
      el.style.top = positions[i][1] + '%';
      const badge = cell.size === 'small' ? '<span class="sz">小</span>' : '';
      el.innerHTML = iconSVG(cell.sym) + badge + '<span class="dot"></span>';
      board.appendChild(el);
    });
  }
  function renderBets() {
    betPanel.innerHTML = '';
    SYMBOL_IDS.slice().reverse().forEach((id) => {
      const card = document.createElement('div');
      card.className = 'bet-card';
      card.dataset.id = id;
      card.innerHTML = `<div class="bet-head">${iconSVG(id)}<span class="nm">${SYM_META[id].name}</span></div>
        <div class="bet-odds">${oddsText(id)}</div>
        <div class="bet-num">0</div>`;
      card.addEventListener('click', () => {
        if (phase !== 'idle' && phase !== 'double') return;
        changeBet(id);
      });
      betPanel.appendChild(card);
    });
  }
  function changeBet(id) {
    const cur = bets[id], next = (cur + 1) % 10;
    if (next > cur) {
      const total = totalBet();
      if (total + 1 > points) { sfx.warn(); toast('积分不足'); return; }
      if (total >= maxBet()) { sfx.warn(); toast('总押注上限 ' + maxBet()); return; }
    }
    bets[id] = next;
    next > cur ? sfx.betUp() : sfx.betDown();
    const numEl = betPanel.querySelector(`[data-id="${id}"] .bet-num`);
    if (numEl) { numEl.classList.remove('pop'); void numEl.offsetWidth; numEl.classList.add('pop'); }
    syncBetUI();
  }
  function syncBetUI() {
    const total = totalBet();
    SYMBOL_IDS.forEach((id) => {
      const card = betPanel.querySelector(`[data-id="${id}"]`);
      if (!card) return;
      card.querySelector('.bet-num').textContent = bets[id];
      card.classList.toggle('bet', bets[id] > 0);
    });
    totalBetEl.textContent = fmt(total) + ' / ' + maxBet();
    const canSpin = phase === 'idle' && total > 0 && total <= points;
    spinBtn.disabled = !canSpin;
    spinBtn.textContent = phase !== 'idle' ? '进 行 中 …'
      : total < 1 ? '请 先 押 分' : (total > points ? '积 分 不 足' : '跑 一 次');
    $('clearBtn').style.visibility = total > 0 && phase === 'idle' ? 'visible' : 'hidden';
  }
  function syncPoints(animate) {
    pointsNum.textContent = fmt(points);
    if (animate) { pointsNum.classList.remove('bump'); void pointsNum.offsetWidth; pointsNum.classList.add('bump'); }
    const broke = points < 1 && phase === 'idle';
    const btn = $('reliefBtn');
    btn.style.display = broke ? 'inline-block' : 'none';
    btn.disabled = !reliefAvailable || reliefUsed;
    btn.textContent = reliefUsed ? '今日已领取' : `领取救济金 +${config?.economy?.reliefAmount || 500}`;
    syncBetUI();
  }
  function setHub(state, sym, odds, score) {
    $('hubState').textContent = state;
    $('hubIco').innerHTML = symIconHTML(sym);
    $('hubName').textContent = sym ? symName(sym) : '—';
    $('hubOdds').textContent = odds ? ('赔率 ×' + odds) : '';
    $('hubScore').textContent = score != null ? score : '';
  }
  function showWin(amount, label) {
    $('winBig').textContent = '+' + fmt(amount);
    $('winSmall').textContent = label || '本次获得';
    winPop.classList.remove('show'); void winPop.offsetWidth; winPop.classList.add('show');
  }
  function setLamps(fn) { board.querySelectorAll('.lamp').forEach(fn); }
  function lampAt(i) { return board.querySelector(`.lamp[data-i="${i}"]`); }

  /** 特殊奖点亮格（本地演出用，与服务端一致） */
  function specialCells(id) {
    if (!config) return [];
    const n = config.board.length;
    const all = config.board.map((_, i) => i);
    if (id === 'grandSlam') return all;
    const pick = (sym) => config.board.map((c, i) => c.sym === sym ? i : -1).filter((i) => i >= 0);
    const take = (arr, k) => { const a = arr.slice(), out = []; while (out.length < k && a.length) out.push(a.splice(rnd(a.length), 1)[0]); return out; };
    switch (id) {
      case 'nineLights': { const st = rnd(n); return Array.from({ length: 9 }, (_, k) => (st + k) % n); }
      case 'bigThree': return [...take(pick('watermelon'), 1), ...take(pick('star'), 1), ...take(pick('seven'), 1)];
      case 'bigFour': return take(pick(['apple', 'orange', 'grape', 'bell'][rnd(4)]), 4);
      case 'smallThree': return [...take(pick('orange'), 1), ...take(pick('grape'), 1), ...take(pick('bell'), 1)];
      case 'train': { const st = rnd(n); return [0, 1, 2].map((k) => (st + k) % n); }
      default: return [];
    }
  }
  function spName(id) { return SPECIAL_META[id]?.name || id || '特殊奖'; }

  function buildRules() {
    const oddsRows = SYMBOL_IDS.map((id) => `<tr><td>${SYM_META[id].name}</td><td>${oddsText(id)}</td></tr>`).join('');
    const awardRows = Object.values(SPECIAL_META).map((a) => `<tr><td>${a.name}</td><td>${a.desc.replace(' · ', '／')}</td></tr>`).join('');
    $('rulesBody').innerHTML = `
      <div class="rule-h">一、基本玩法</div>
      8 门符号整张卡片即押分按钮：点一次 +1，到 9 后再点回到 0 循环。单次总押注 ≤ ${maxBet()} 且不超过当前积分。点「跑一次」后一次性扣除总押注，灯盘沿正方形边框绕圈跑动并停在一格；仅停格符号所在门派彩。每种水果分<b>大 / 小</b>两种格位，大水果赔率高、小水果赔率低。
      <table class="rule-tbl"><tr><th>符号</th><th>赔率（小 / 大）</th></tr>${oddsRows}</table>
      <div class="rule-h">二、幸运格与特殊奖</div>
      灯盘<b>左右两边正中间各有一个「幸运格」</b>。停到幸运格时按 ${Math.round((config?.luckyTriggerP ?? 0.55) * 100)}% 概率触发一个特殊奖，另有 ${Math.round((1 - (config?.luckyTriggerP ?? 0.55)) * 100)}% 概率<b>被吃掉</b>。特殊奖按本轮总押注计算，互斥最多中一个。
      <table class="rule-tbl">${awardRows}</table>
      <div class="rule-h">三、送灯</div>
      每次跑灯结束后按概率送 1~3 次免费跑灯，保留原押注、不再扣分；送灯轮直接进入派彩，不参与比倍。
      <div class="rule-h">四、比倍猜大小</div>
      主动押注轮产生派彩后可比倍：服务端出 1~12，猜小(1-6)/猜大(7-12)，猜中本金 ×2，最多连猜 ${config?.doubleRule?.maxRounds || 5} 次，可随时收手落袋；猜错本金清零。
      <div class="rule-h">五、积分</div>
      初始 ${config?.economy?.initialPoints ?? 20} 分；积分不足时每日可领一次救济金 ${config?.economy?.reliefAmount ?? 500} 分，也可在「积分秘钥」页兑换。`;
  }

  // ---------- 动画（原型原样保留） ----------
  async function animateRun(stopIndex, token, fast = false) {
    let cur = lastIndex;
    setLamps((l) => l.classList.remove('on', 'stop', 'special'));
    hub.classList.add('spinning');
    const laps = fast ? 1 : 2;
    const steps = laps * 24 + ((stopIndex - cur + 24) % 24);
    for (let k = 1; k <= steps; k++) {
      if (token !== runId || destroyed) return false;
      cur = (cur + 1) % 24;
      setLamps((l) => l.classList.remove('on'));
      lampAt(cur)?.classList.add('on');
      const prog = k / steps;
      const dur = (fast ? 26 : 44) + Math.pow(prog, 2.6) * (fast ? 90 : 170);
      sfx.tick(k, steps);
      setHub('跑 灯 中 …', config.board[cur]?.sym, null, '第 ' + k + ' 格');
      await sleep(dur);
    }
    if (token !== runId || destroyed) return false;
    hub.classList.remove('spinning');
    setLamps((l) => l.classList.remove('on'));
    lampAt(stopIndex)?.classList.add('stop');
    lastIndex = stopIndex;
    sfx.stop();
    setHub('停 格', config.board[stopIndex]?.sym, null, '');
    await sleep(fast ? 220 : 340);
    return token === runId;
  }

  async function playSpecial(special, cells, win, token) {
    if (!special || token !== runId || destroyed) return;
    hub.classList.add('spinning');
    const a = SPECIAL_META[special] || { name: spName(special), seal: '奖', desc: '' };
    for (const idx of cells) {
      if (token !== runId || destroyed) return;
      lampAt(idx)?.classList.add('special');
      sfx.roll();
      await sleep(85);
    }
    hub.classList.remove('spinning');
    sfx.special(special);
    $('awardBox').innerHTML = `<div class="award-banner">
      <div class="award-seal">${a.seal}</div>
      <div class="award-name">${a.name}</div>
      <div class="award-desc">${a.desc}</div>
      <div class="award-win">+ ${fmt(win)} 分</div>
    </div>`;
    $('awardOverlay').classList.add('show');
    await sleep(1400);
    $('awardOverlay').classList.remove('show');
    setLamps((l) => l.classList.remove('special'));
    if (special === 'train') {
      for (let i = 1; i <= 3; i++) {
        if (token !== runId || destroyed) return;
        toast(`第 ${i} 节车厢 +${fmt(Math.round(win / 3))}`);
        sfx.trainCar(i);
        await sleep(420);
      }
    }
    setLamps((l) => l.classList.remove('stop'));
  }

  // ---------- 核心：spin（服务端权威） ----------
  async function doSpin() {
    if (phase !== 'idle') return;
    const total = totalBet();
    if (total < 1 || total > points) { sfx.warn(); toast('请先押分'); return; }

    // 每局开始前：先拉最新配置（管理员改动即时生效），必要时重建灯盘
    try {
      const fresh = await ctx.api.config();
      if (fresh.version !== config?.version) {
        config = fresh;
        renderBoard();
        renderBets();
        buildRules();
      } else {
        config = fresh;
      }
    } catch (e) {
      toast('配置获取失败，请检查网络'); sfx.warn(); return;
    }

    audio(); sfx.click(); sfx.rollStart();
    const token = ++runId;
    phase = 'spinning';
    const betMap = { ...bets };
    points -= total; syncPoints(true);
    setLamps((l) => l.classList.remove('stop', 'special', 'on'));
    spinBtn.disabled = true;

    // 一次请求拿到所有轮次结果（付费轮 + 送灯轮），停格/赔率/特殊奖都由服务端定
    let result;
    try {
      result = await ctx.api.spin(crypto.randomUUID?.() || `${Date.now()}-${Math.random()}`, betMap);
    } catch (e) {
      phase = 'idle'; points += total; syncPoints(true);
      toast(e?.message || '跑灯失败，请重试'); sfx.warn(); return;
    }
    if (token !== runId || destroyed) return;

    const rounds = result.rounds || [];
    let totalWon = 0;
    const canDouble = !!result.canDouble;
    let doubleBase = result.doubleBase || 0;

    for (let i = 0; i < rounds.length; i++) {
      if (token !== runId || destroyed) return;
      const r = rounds[i];
      const isFree = i > 0;
      if (isFree) {
        sfx.free(); toast(`送灯 ${i}/${rounds.length - 1} · 保留押注免费再跑`, 2100);
        await sleep(650);
      }
      const ok = await animateRun(r.stopIndex, token, isFree);
      if (!ok) return;
      if (r.baseWin > 0) sfx.win(r.baseWin >= 1000 ? 3 : r.baseWin >= 300 ? 2 : 1);

      const cell = config.board[r.stopIndex] || { sym: r.stopSymbol, size: r.size };
      const luckyEat = cell.sym === 'lucky' && !r.special;
      const spId = r.special || result.special;
      if (r.special || (i === 0 && result.special)) {
        await playSpecial(spId, specialCells(spId), r.specialWin || result.specialWin || 0, token);
      } else if (luckyEat) {
        sfx.doubleLose();
        lampAt(r.stopIndex)?.classList.add('lucky');
        toast(isFree ? '送灯 · 幸运格被吃掉' : '幸运格 · 特殊奖被吃掉了', 1800);
        await sleep(700);
      }

      if (token !== runId || destroyed) return;
      totalWon += r.roundWin;
      // 付费轮派彩留作比倍本金；送灯轮直接入账
      if (!isFree) {
        const cellName = symName(r.stopSymbol) + (r.stopSymbol === 'lucky' ? '' : (r.size === 'small' ? '（小）' : '（大）'));
        const label = spId ? spName(spId) : (luckyEat ? '幸运格被吃掉' : (r.baseWin > 0 ? '基础派彩' : '本次未中'));
        if (r.roundWin > 0) showWin(r.roundWin, label);
        $('hubOdds').textContent = r.stopSymbol === 'lucky' ? '幸运格' : ('赔率 ×' + (r.odds ?? 0));
        $('hubScore').textContent = '本次 +' + fmt(r.roundWin);
        oddsLine.innerHTML = r.stopSymbol === 'lucky'
          ? `本轮：<b>幸运格</b> <span class="sep">·</span> ${spId ? '触发 ' + spName(spId) : '特殊奖被吃掉'} <span class="sep">·</span> 本次获得 <b>+${fmt(r.roundWin)}</b>`
          : `本轮：<b>${cellName} ×${r.odds}</b> <span class="sep">·</span> 本次获得 <b>+${fmt(r.roundWin)}</b>`;
      } else {
        points += r.roundWin; syncPoints(true);
        if (r.roundWin > 0) showWin(r.roundWin, '送灯派彩');
        $('hubScore').textContent = '送灯 +' + fmt(r.roundWin);
      }
      await sleep(isFree ? 420 : 500);
    }

    // 以服务端返回的最新积分校准
    if (result.points != null) { points = result.points; syncPoints(true); }
    phase = 'idle'; syncBetUI();
    if (token !== runId || destroyed) return;
    if (canDouble && doubleBase > 0) {
      openDouble(doubleBase);
    } else {
      toast(totalWon > 0 ? `本轮合计 +${fmt(totalWon)} 分` : '本轮未中奖，再试一次');
    }
  }

  // ---------- 比倍（服务端权威） ----------
  function openDouble(stake) {
    phase = 'double'; doubleStake = stake; doubleCount = 0;
    syncBetUI();
    $('doubleStake').textContent = fmt(doubleStake);
    $('dice').textContent = '?'; $('dice').classList.remove('rolling');
    $('diceHint').textContent = `猜小 = 1~${config?.doubleRule?.smallMax || 6}　猜大 = ${config?.doubleRule?.bigMin || 7}~${config?.doubleRule?.bigMax || 12}`;
    $('doubleResult').textContent = ''; $('doubleResult').className = 'double-result';
    $('doubleOverlay').classList.add('show');
    setDoubleBtns(false);
    sfx.free();
  }
  function setDoubleBtns(disabled) {
    ['guessSmall', 'guessBig', 'cashoutBtn'].forEach((id) => { $(id).disabled = disabled; });
    $('doubleSkipTop').disabled = disabled;
    $('doubleNote').textContent = disabled ? '揭晓中…'
      : `已连猜 ${doubleCount} / ${config?.doubleRule?.maxRounds || 5} 次 · 收手可将 ${fmt(doubleStake)} 分落袋`;
  }
  async function playDouble(guess) {
    if (phase !== 'double') return;
    audio(); sfx.click();
    phase = 'settling'; setDoubleBtns(true);
    const token = runId;
    $('dice').classList.add('rolling');
    const rollMax = config?.doubleRule?.bigMax || 12;
    for (let i = 0; i < 10; i++) {
      if (token !== runId || destroyed) return;
      $('dice').textContent = 1 + rnd(rollMax); sfx.roll(); await sleep(55);
    }
    $('dice').classList.remove('rolling');

    let res;
    try {
      res = await ctx.api.double(guess);
    } catch (e) {
      phase = 'double'; setDoubleBtns(false);
      toast(e?.message || '比倍失败，请重试'); sfx.warn(); return;
    }
    if (token !== runId || destroyed) return;

    const number = res.number;
    $('dice').textContent = number;
    sfx.reveal();
    const resultEl = $('doubleResult');
    if (res.win) {
      doubleStake = res.stake; doubleCount++;
      resultEl.textContent = `猜中了！本金翻倍 → ${fmt(doubleStake)}`;
      resultEl.className = 'double-result win';
      sfx.doubleWin();
      $('doubleStake').textContent = fmt(doubleStake);
      await sleep(950);
      if (res.canDouble === false) {
        toast('已达连猜上限，自动落袋');
        if (res.points != null) points = res.points;
        finishDouble(res.settled || doubleStake, '连猜上限 · 自动落袋');
        return;
      }
      phase = 'double'; setDoubleBtns(false);
    } else {
      resultEl.textContent = `猜错了（${number}），本金清零`;
      resultEl.className = 'double-result lose';
      sfx.doubleLose();
      await sleep(1100);
      if (res.points != null) points = res.points;
      $('doubleOverlay').classList.remove('show');
      doubleStake = 0; phase = 'idle'; syncPoints(true);
      toast('比倍结束，本金未落袋');
    }
  }
  function finishDouble(amount, label) {
    points += amount; doubleStake = 0;
    syncPoints(true); sfx.relief();
    $('doubleOverlay').classList.remove('show');
    phase = 'idle'; syncBetUI();
    showWin(amount, label);
    toast('已落袋 +' + fmt(amount) + ' 分');
  }
  async function cashout() {
    if (doubleStake <= 0) return;
    const token = runId;
    let res;
    try {
      res = await ctx.api.cashout();
    } catch (e) { toast(e?.message || '落袋失败，请重试'); return; }
    if (token !== runId || destroyed) return;
    if (res.points != null) points = res.points;
    finishDouble(res.settled, '收手落袋');
  }
  function skipDouble() { if (doubleStake > 0) void cashout(); }

  // ---------- 救济金（服务端权威） ----------
  async function claimRelief() {
    if (!reliefAvailable || reliefUsed || points >= 1) return;
    try {
      const res = await ctx.api.relief();
      points = res.points; reliefUsed = true; reliefAvailable = false;
      sfx.relief(); syncPoints(true);
      showWin(res.granted, '救济金');
      toast('已领取救济金 ' + fmt(res.granted) + ' 分');
    } catch (e) { toast(e?.message || '领取失败'); }
  }

  // ---------- 事件绑定 ----------
  function bind() {
    spinBtn.addEventListener('click', doSpin);
    $('clearBtn').addEventListener('click', () => {
      if (phase !== 'idle') return;
      let added = 0;
      SYMBOL_IDS.forEach((id) => {
        if (totalBet() >= points || totalBet() >= maxBet()) return;
        bets[id] = (bets[id] + 1) % 10; added++;
      });
      if (added) sfx.betUp(); else sfx.warn();
      syncBetUI();
    });
    $('soundBtn').addEventListener('click', () => {
      const on = !isSoundOn();
      setSoundOn(on);
      $('soundBtn').textContent = on ? '♪ 音效' : '× 静音';
      $('soundBtn').classList.toggle('on', !on);
      if (on) sfx.click();
      toast(on ? '音效已开启' : '音效已关闭');
    });
    $('rulesBtn').addEventListener('click', () => { sfx.click(); $('rulesOverlay').classList.add('show'); });
    $('debugBtn').style.display = ''; // 研究调参：保留入口，但结果由服务端定，仅提示
    $('debugBtn').addEventListener('click', () => { sfx.click(); toast('正式玩法由服务端决定，调参请在管理页修改'); });
    (ctx.root?.querySelectorAll('[data-close]') || document.querySelectorAll('.slot-page [data-close]')).forEach((b) =>
      b.addEventListener('click', () => { sfx.click(); $(b.dataset.close).classList.remove('show'); }));
    ['rulesOverlay'].forEach((id) => $(id).addEventListener('click', (e) => { if (e.target === $(id)) $(id).classList.remove('show'); }));
    $('reliefBtn').addEventListener('click', claimRelief);
    $('guessSmall').addEventListener('click', () => playDouble('small'));
    $('guessBig').addEventListener('click', () => playDouble('big'));
    $('cashoutBtn').addEventListener('click', () => { sfx.click(); void cashout(); });
    $('doubleSkipTop').addEventListener('click', () => { sfx.click(); skipDouble(); });
    $('backBtn').addEventListener('click', () => {
      if (phase === 'spinning' || phase === 'settling' || phase === 'double' || doubleStake > 0) {
        $('confirmText').textContent = '动画或比倍尚未结束，确定放弃本次结果吗？';
        $('confirmOverlay').classList.add('show');
      } else {
        ctx.goBack();
      }
    });
    $('confirmNo').addEventListener('click', () => $('confirmOverlay').classList.remove('show'));
    $('confirmYes').addEventListener('click', () => {
      $('confirmOverlay').classList.remove('show');
      runId++; phase = 'idle'; doubleStake = 0;
      $('doubleOverlay').classList.remove('show'); $('awardOverlay').classList.remove('show');
      setLamps((l) => l.classList.remove('on', 'stop', 'special'));
      syncBetUI(); toast('已放弃本次结果');
    });
  }

  async function start() {
    bind();
    try {
      config = await ctx.api.config();
      const acc = await ctx.api.account();
      points = acc.points;
      reliefAvailable = !!acc.reliefAvailable;
      reliefUsed = !!acc.dailyReliefUsed;
      if (acc.doublePending && acc.doubleStake > 0) {
        // 恢复未落袋的比倍会话
        doubleStake = acc.doubleStake;
        toast(`有 ${fmt(doubleStake)} 分未落袋`, 2400);
      }
    } catch (e) {
      toast('加载账户失败，请检查网络');
    }
    renderBoard(); renderBets(); buildRules();
    setHub('准 备 中', null, null, '');
    syncPoints(false);
  }

  function destroy() {
    destroyed = true;
    runId++;
  }

  return { start, destroy };
}

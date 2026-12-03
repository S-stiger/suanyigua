import type { CoinFace } from '../domain/types';
import { coinSvg } from './coin';

interface Point { x: number; y: number }

function shellRect(): DOMRect {
  const shell = document.querySelector('.app-shell');
  if (!shell) throw new Error('未找到应用容器');
  return shell.getBoundingClientRect();
}

function centerOf(el: Element, base: DOMRect): Point {
  const r = el.getBoundingClientRect();
  return { x: r.left + r.width / 2 - base.left, y: r.top + r.height / 2 - base.top };
}

function flyOne(
  from: Point,
  to: Point,
  face: CoinFace,
  flyLayer: HTMLElement,
  endScale: number,
  duration: number,
  done: () => void,
): void {
  const el = document.createElement('div');
  el.className = 'fly-coin';
  el.innerHTML = coinSvg(face);
  el.style.left = `${from.x - 23}px`;
  el.style.top = `${from.y - 23}px`;
  el.style.transition = `transform ${duration}ms cubic-bezier(.45,0,.2,1), opacity ${duration}ms ease`;
  flyLayer.appendChild(el);
  requestAnimationFrame(() => requestAnimationFrame(() => {
    const dx = to.x - from.x;
    const dy = to.y - from.y;
    const rot = Math.round((Math.random() - 0.5) * 540);
    el.style.transform = `translate(${dx}px, ${dy}px) scale(${endScale}) rotate(${rot}deg)`;
    el.style.opacity = endScale < 0.2 ? '0' : '0.12';
  }));
  window.setTimeout(() => {
    el.remove();
    done();
  }, duration + 10);
}

/** 铜钱飞入龟壳：以当前展示面飞行，只呈现过程，不改卦象 */
export function flyCoinsIntoTurtle(
  coinsRoot: HTMLElement,
  flyLayer: HTMLElement,
  done: () => void,
): void {
  const wraps = Array.from(coinsRoot.querySelectorAll<HTMLElement>('.coin-wrap'));
  if (!wraps.length) { done(); return; }
  const base = shellRect();
  const stage = document.querySelector('.cast-stage');
  if (!stage) { done(); return; }
  const center = centerOf(stage, base);
  let left = wraps.length;
  wraps.forEach((wrap) => {
    const face = (wrap.querySelector('.coin-face')?.textContent === '背' ? '背' : '字') as CoinFace;
    flyOne(centerOf(wrap, base), center, face, flyLayer, 0.14, 520, () => {
      left -= 1;
      if (left === 0) done();
    });
  });
}

/** 铜钱从散落位置飞向目标爻：克隆到全局层，不被滚动裁剪 */
export function flyCoinsToTarget(
  target: HTMLElement,
  coinsRoot: HTMLElement,
  flyLayer: HTMLElement,
  done: () => void,
): void {
  const wraps = Array.from(coinsRoot.querySelectorAll<HTMLElement>('.coin-wrap'));
  if (!wraps.length) { done(); return; }
  const base = shellRect();
  const to = centerOf(target, base);
  let left = wraps.length;
  wraps.forEach((wrap) => {
    const face = (wrap.querySelector('.coin-face')?.textContent === '背' ? '背' : '字') as CoinFace;
    flyOne(centerOf(wrap, base), to, face, flyLayer, 0.26, 500, () => {
      left -= 1;
      if (left === 0) done();
    });
  });
}

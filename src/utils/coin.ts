import type { CoinFace } from '../domain/types';

/** 铜钱正面/背面内部图案，与原型保持一致 */
export function coinInner(face: CoinFace): string {
  const marks = face === '字'
    ? '<g font-family="serif" font-size="10" font-weight="700" fill="#583F16" text-anchor="middle"><text x="32" y="17">乾</text><text x="32" y="53">隆</text><text x="52" y="36">通</text><text x="12" y="36">寶</text></g>'
    : '<g fill="none" stroke="#5E4318" stroke-width="2.2" stroke-linecap="round" opacity=".9"><path d="M25 23v18"/><path d="M39 23v18"/><path d="M25 30h14"/><path d="M25 37h14"/></g>';
  const gradient = face === '字' ? 'coinGold' : 'coinGoldDark';
  return '<circle cx="32" cy="32" r="29" fill="url(#' + gradient + ')" stroke="#7A5D27" stroke-width="1.6"/>' +
    '<circle cx="32" cy="32" r="25.2" fill="none" stroke="#A88642" stroke-width=".9" opacity=".85"/>' +
    marks +
    '<rect x="27" y="27" width="10" height="10" rx="1" fill="#F4E8C6" stroke="#7A5D27" stroke-width="1.3"/>';
}

export function coinSvg(face: CoinFace): string {
  return '<svg viewBox="0 0 64 64" aria-hidden="true">' + coinInner(face) + '</svg>';
}

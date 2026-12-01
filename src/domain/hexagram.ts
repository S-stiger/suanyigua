import { HEX_NAME_TABLE, TRIGRAM_BITS } from '../data/trigrams';
import type { CastTuple, YaoValue } from './types';

/** 阳爻：少阳 7、老阳 9 */
export function isYang(v: YaoValue): boolean {
  return v === 7 || v === 9;
}

/** 动爻：老阴 6、老阳 9 */
export function isMoving(v: YaoValue): boolean {
  return v === 6 || v === 9;
}

/** 三爻转八卦索引。索引按 TRIGRAM_BITS 顺序（'111'→0 … '000'→7） */
function trigramIndex(yaos: readonly YaoValue[]): number {
  const bits = yaos.slice(0, 3).map((v) => (isYang(v) ? '1' : '0')).join('');
  const index = TRIGRAM_BITS.indexOf(bits as (typeof TRIGRAM_BITS)[number]);
  if (index < 0) throw new RangeError('无效的八卦位: ' + bits);
  return index;
}

/** 下卦（初爻、二爻、三爻）索引 */
export function lowerTrigramIndex(cast: CastTuple): number {
  return trigramIndex(cast.slice(0, 3));
}

/** 上卦（四爻、五爻、上爻）索引 */
export function upperTrigramIndex(cast: CastTuple): number {
  return trigramIndex(cast.slice(3, 6));
}

/** 本卦名：[上卦][下卦] */
export function hexName(cast: CastTuple): string {
  return HEX_NAME_TABLE[upperTrigramIndex(cast)][lowerTrigramIndex(cast)];
}

/** 变卦：老阳 9 → 少阴 8，老阴 6 → 少阳 7，静爻不变 */
export function changedCast(cast: CastTuple): CastTuple {
  return cast.map((v) => (v === 9 ? 8 : v === 6 ? 7 : v)) as unknown as CastTuple;
}

/** 动爻索引（0 初爻 … 5 上爻），升序 */
export function movingIndices(cast: CastTuple): number[] {
  const result: number[] = [];
  cast.forEach((v, i) => {
    if (isMoving(v)) result.push(i);
  });
  return result;
}

/** 不变爻索引，升序 */
export function staticIndices(cast: CastTuple): number[] {
  const result: number[] = [];
  cast.forEach((v, i) => {
    if (!isMoving(v)) result.push(i);
  });
  return result;
}

export function movingCount(cast: CastTuple): number {
  return movingIndices(cast).length;
}

/** 六十四卦名全集，用于完整性校验 */
export function allHexagramNames(): string[] {
  return HEX_NAME_TABLE.flat();
}

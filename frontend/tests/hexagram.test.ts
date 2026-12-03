import { describe, expect, it } from 'vitest';
import { HEX_NAME_TABLE, TRIGRAM_BITS } from '../src/divination/data/trigrams';
import { HEX_DATA } from '../src/divination/data/hexagrams';
import {
  allHexagramNames,
  changedCast,
  hexName,
  isMoving,
  isYang,
  lowerTrigramIndex,
  movingCount,
  movingIndices,
  staticIndices,
  upperTrigramIndex,
} from '../src/divination/domain/hexagram';
import type { CastTuple, YaoValue } from '../src/divination/domain/types';

const cast = (...v: YaoValue[]) => v as unknown as CastTuple;

describe('爻性判断', () => {
  it('7/9 为阳，6/8 为阴', () => {
    expect(isYang(7)).toBe(true);
    expect(isYang(9)).toBe(true);
    expect(isYang(6)).toBe(false);
    expect(isYang(8)).toBe(false);
  });

  it('6/9 为动爻', () => {
    expect(isMoving(6)).toBe(true);
    expect(isMoving(9)).toBe(true);
    expect(isMoving(7)).toBe(false);
    expect(isMoving(8)).toBe(false);
  });
});

describe('八卦与六十四卦查表', () => {
  it('八卦位串顺序正确', () => {
    expect(TRIGRAM_BITS[0]).toBe('111');
    expect(TRIGRAM_BITS[7]).toBe('000');
  });

  it('全阳下卦为乾，全阴下卦为坤', () => {
    expect(lowerTrigramIndex(cast(7, 7, 7, 8, 8, 8))).toBe(0);
    expect(lowerTrigramIndex(cast(8, 8, 8, 7, 7, 7))).toBe(7);
    expect(upperTrigramIndex(cast(8, 8, 8, 7, 7, 7))).toBe(0);
  });

  it('乾为天、坤为地、水火既济均能正确命名', () => {
    expect(hexName(cast(7, 7, 7, 7, 7, 7))).toBe('乾为天');
    expect(hexName(cast(8, 8, 8, 8, 8, 8))).toBe('坤为地');
    // 下卦阳阴阳=离(火)，上卦阴阳阴=坎(水)
    expect(hexName(cast(7, 8, 7, 8, 7, 8))).toBe('水火既济');
  });

  it('上卦索引在行、下卦索引在列', () => {
    expect(HEX_NAME_TABLE[0][0]).toBe('乾为天');
    expect(HEX_NAME_TABLE[7][7]).toBe('坤为地');
  });

  it('六十四卦名齐全、无重复，且都有解读数据', () => {
    const names = allHexagramNames();
    expect(names).toHaveLength(64);
    expect(new Set(names).size).toBe(64);
    names.forEach((name) => {
      expect(HEX_DATA[name], `缺少 ${name} 的数据`).toBeDefined();
      expect(HEX_DATA[name].lines).toHaveLength(6);
    });
  });
});

describe('变卦与动爻', () => {
  it('老阳变少阴、老阴变少阳、静爻不变', () => {
    expect(changedCast(cast(9, 6, 7, 8, 6, 9))).toEqual(cast(8, 7, 7, 8, 7, 8));
    expect(changedCast(cast(7, 7, 7, 7, 7, 7))).toEqual(cast(7, 7, 7, 7, 7, 7));
  });

  it('变卦仍是合法六爻', () => {
    const changed = changedCast(cast(9, 8, 6, 7, 6, 9));
    expect(changed).toHaveLength(6);
    changed.forEach((v) => expect([7, 8]).toContain(v));
  });

  it('动爻与静爻索引互补且升序', () => {
    const c = cast(9, 7, 6, 8, 9, 8);
    expect(movingIndices(c)).toEqual([0, 2, 4]);
    expect(staticIndices(c)).toEqual([1, 3, 5]);
    expect(movingCount(c)).toBe(3);
    expect(movingIndices(c).length + staticIndices(c).length).toBe(6);
  });
});

import { describe, expect, it } from 'vitest';
import {
  FACE_COMBINATIONS,
  VALUE_PROBABILITIES,
  castSix,
  coinsToValue,
  tossCoins,
} from '../src/divination/domain/casting';
import type { RandomSource } from '../src/divination/domain/casting';
import type { CoinFace, YaoValue } from '../src/divination/domain/types';

function lcg(seed: number): RandomSource {
  let s = seed >>> 0;
  return () => {
    s = (Math.imul(s, 1664525) + 1013904223) >>> 0;
    return s / 0x100000000;
  };
}

describe('coinsToValue', () => {
  it('字记 2、背记 3，三枚之和即爻值', () => {
    expect(coinsToValue(['字', '字', '字'])).toBe(6);
    expect(coinsToValue(['背', '字', '字'])).toBe(7);
    expect(coinsToValue(['背', '背', '字'])).toBe(8);
    expect(coinsToValue(['背', '背', '背'])).toBe(9);
  });

  it('与面组合对照表一致', () => {
    Object.keys(FACE_COMBINATIONS).forEach((key) => {
      const v = Number(key) as YaoValue;
      expect(coinsToValue(FACE_COMBINATIONS[v])).toBe(v);
    });
  });

  it('铜钱数量不是三枚时抛错', () => {
    expect(() => coinsToValue(['字', '字'] as CoinFace[])).toThrow(RangeError);
    expect(() => coinsToValue(['字', '字', '字', '字'] as CoinFace[])).toThrow(RangeError);
  });
});

describe('tossCoins / castSix', () => {
  it('注入固定随机源时，面与爻值严格对应', () => {
    const rng = lcg(42);
    for (let i = 0; i < 200; i += 1) {
      const { coins, value } = tossCoins(rng);
      expect(coinsToValue(coins)).toBe(value);
      expect(FACE_COMBINATIONS[value].slice().sort()).toEqual(coins.slice().sort());
    }
  });

  it('castSix 恰好返回六爻，且都在 6-9 之间', () => {
    const cast = castSix(lcg(7));
    expect(cast).toHaveLength(6);
    cast.forEach((v) => expect([6, 7, 8, 9]).toContain(v));
  });

  it('同一随机源可复现', () => {
    expect(castSix(lcg(123))).toEqual(castSix(lcg(123)));
    expect(castSix(lcg(123))).not.toEqual(castSix(lcg(456)));
  });

  it('大样本频率接近铜钱法理论分布', () => {
    const rng = lcg(20261201);
    const count: Record<YaoValue, number> = { 6: 0, 7: 0, 8: 0, 9: 0 };
    const total = 100_000;
    for (let i = 0; i < total; i += 1) {
      count[tossCoins(rng).value] += 1;
    }
    ([6, 7, 8, 9] as YaoValue[]).forEach((v) => {
      expect(Math.abs(count[v] / total - VALUE_PROBABILITIES[v])).toBeLessThan(0.01);
    });
  });
});

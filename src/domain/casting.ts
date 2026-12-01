import type { CastTuple, CoinFace, YaoValue } from './types';

/** 随机源：返回 [0, 1) 区间的数。通过注入实现可复现测试。 */
export type RandomSource = () => number;

/** 默认随机源：优先密码学随机，不可用时降级 Math.random */
export const defaultRandom: RandomSource = () => {
  const c = globalThis.crypto;
  if (c && typeof c.getRandomValues === 'function') {
    const buf = new Uint32Array(1);
    c.getRandomValues(buf);
    return buf[0] / 0x100000000;
  }
  return Math.random();
};

/** 三枚铜钱合成爻值：字=2、背=3，和即 6/7/8/9 */
export function coinsToValue(coins: readonly CoinFace[]): YaoValue {
  if (coins.length !== 3) {
    throw new RangeError('起卦必须恰好三枚铜钱');
  }
  const sum = coins.reduce((acc, face) => acc + (face === '背' ? 3 : 2), 0);
  return sum as YaoValue;
}

/** 单次掷钱：返回三枚面与对应爻值 */
export function tossCoins(
  rng: RandomSource = defaultRandom,
): { coins: [CoinFace, CoinFace, CoinFace]; value: YaoValue } {
  const coins: [CoinFace, CoinFace, CoinFace] = [
    rng() < 0.5 ? '背' : '字',
    rng() < 0.5 ? '背' : '字',
    rng() < 0.5 ? '背' : '字',
  ];
  return { coins, value: coinsToValue(coins) };
}

/** 连续掷六次，自下而上成卦 */
export function castSix(rng: RandomSource = defaultRandom): CastTuple {
  const result: YaoValue[] = [];
  for (let i = 0; i < 6; i += 1) {
    result.push(tossCoins(rng).value);
  }
  return result as unknown as CastTuple;
}

/** 铜钱法的理论分布：老阴 1/8、少阳 3/8、少阴 3/8、老阳 1/8 */
export const VALUE_PROBABILITIES: Readonly<Record<YaoValue, number>> = {
  6: 1 / 8,
  7: 3 / 8,
  8: 3 / 8,
  9: 1 / 8,
};

/** 面组合 → 爻值对照，便于 UI 展示时复用同一映射 */
export const FACE_COMBINATIONS: Readonly<Record<YaoValue, readonly CoinFace[]>> = {
  6: ['字', '字', '字'],
  7: ['背', '字', '字'],
  8: ['背', '背', '字'],
  9: ['背', '背', '背'],
};

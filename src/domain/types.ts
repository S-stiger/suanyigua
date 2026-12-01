/** 爻值：6 老阴（动）、7 少阳、8 少阴、9 老阳（动） */
export type YaoValue = 6 | 7 | 8 | 9;

/** 六爻自下而上：索引 0 为初爻，5 为上爻 */
export type CastTuple = readonly [
  YaoValue,
  YaoValue,
  YaoValue,
  YaoValue,
  YaoValue,
  YaoValue,
];

/** 三枚铜钱：字记 2，背记 3 */
export type CoinFace = '字' | '背';

export interface YaoLine {
  /** 爻题：初九 / 六二 / 上九 … */
  t: string;
  /** 爻辞原文 */
  s: string;
  /** 白话 */
  p: string;
  /** 提示 */
  tip: string;
}

export interface Hexagram {
  /** 简称：乾 / 坤 / 屯 … */
  n: string;
  /** 全名：乾为天 / 水火既济 … */
  name: string;
  /** 卦辞原文 */
  text: string;
  /** 白话卦辞 */
  p: string;
  /** 卦义 */
  c: string;
  /** 处境 */
  s: string;
  /** 行动参考 */
  a: string;
  /** 六爻，索引 0 为初爻 */
  lines: YaoLine[];
  /** 用九 / 用六，仅乾坤有 */
  extra?: string[];
}

import { HEX_DATA } from '../data/hexagrams';
import { LINE_NAMES } from '../data/trigrams';
import {
  changedCast,
  hexName,
  movingIndices,
  staticIndices,
} from './hexagram';
import type { CastTuple, YaoLine } from './types';

/** 朱熹《易学启蒙》变占七条 */
export const RULES: Readonly<Record<0 | 1 | 2 | 3 | 4 | 5 | 6, string>> = {
  0: '六爻皆不变，以本卦卦辞为主要参考。',
  1: '一爻变，以本卦变爻爻辞为主要参考。',
  2: '二爻变，以本卦二变爻爻辞为主要参考，以上爻为主。',
  3: '三爻变，以本卦与变卦卦辞并参。',
  4: '四爻变，以变卦二不变爻爻辞为主要参考，以下爻为主。',
  5: '五爻变，以变卦不变爻爻辞为主要参考。',
  6: '六爻变，以变卦卦辞为主要参考；乾坤用九、用六。',
};

export type SourceKind = 'ben-gua-ci' | 'yao-ci' | 'both' | 'bian-gua-ci';

/** 一条被引用的爻辞 */
export interface YaoCitation {
  /** 爻位：0 初爻 … 5 上爻 */
  index: number;
  /** 展示用标签，如「五爻 · 老阳动」「二爻 · 不变爻」 */
  label: string;
  /** 取自本卦还是变卦 */
  from: 'ben' | 'bian';
  line: YaoLine;
}

/** 按动爻数取辞的完整结果 */
export interface Interpretation {
  movingCount: number;
  rule: string;
  benName: string;
  bianName: string;
  source: SourceKind;
  /** 本卦卦辞，0 爻动或 3 爻动时给出 */
  benText?: string;
  /** 变卦卦辞，3 爻动或 6 爻动时给出 */
  bianText?: string;
  /** 取用的爻辞，已按主次排序 */
  citations: YaoCitation[];
  /** 用九 / 用六，仅乾坤六爻全动时有 */
  extra?: string[];
}

function citation(
  index: number,
  cast: CastTuple,
  from: 'ben' | 'bian',
  line: YaoLine,
): YaoCitation {
  const tag = from === 'bian' ? '不变爻' : cast[index] === 9 ? '老阳动' : '老阴动';
  return {
    index,
    label: `${LINE_NAMES[index]} · ${tag}`,
    from,
    line,
  };
}

/**
 * 按朱熹变占规则取辞。
 * 注意：4/5 爻动时取「变卦」的不变爻爻辞，而非本卦——这是与简化版原型的差异。
 */
export function interpret(cast: CastTuple): Interpretation {
  const benName = hexName(cast);
  const bianName = hexName(changedCast(cast));
  const ben = HEX_DATA[benName];
  const bian = HEX_DATA[bianName];
  if (!ben || !bian) {
    throw new Error(`缺少卦数据：${benName} / ${bianName}`);
  }

  const idx = movingIndices(cast);
  const n = idx.length;
  const base: Interpretation = {
    movingCount: n,
    rule: RULES[n as 0 | 1 | 2 | 3 | 4 | 5 | 6],
    benName,
    bianName,
    source: 'ben-gua-ci',
    citations: [],
  };

  if (n === 0) {
    return { ...base, benText: ben.text };
  }

  if (n === 1) {
    const i = idx[0];
    return {
      ...base,
      source: 'yao-ci',
      citations: [citation(i, cast, 'ben', ben.lines[i])],
    };
  }

  if (n === 2) {
    // 以上爻为主，故高索引在前
    return {
      ...base,
      source: 'yao-ci',
      citations: [idx[1], idx[0]].map((i) => citation(i, cast, 'ben', ben.lines[i])),
    };
  }

  if (n === 3) {
    return {
      ...base,
      source: 'both',
      benText: ben.text,
      bianText: bian.text,
    };
  }

  if (n === 4) {
    // 变卦二不变爻，以下爻为主——staticIndices 升序即下爻在前
    const still = staticIndices(cast).slice(0, 2);
    return {
      ...base,
      source: 'yao-ci',
      citations: still.map((i) => citation(i, cast, 'bian', bian.lines[i])),
    };
  }

  if (n === 5) {
    const i = staticIndices(cast)[0];
    return {
      ...base,
      source: 'yao-ci',
      citations: [citation(i, cast, 'bian', bian.lines[i])],
    };
  }

  return {
    ...base,
    source: 'bian-gua-ci',
    bianText: bian.text,
    extra: ben.extra && ben.extra.length ? ben.extra : undefined,
  };
}

import { describe, expect, it } from 'vitest';
import { HEX_DATA } from '../src/divination/data/hexagrams';
import {
  RULES,
  interpret,
} from '../src/divination/domain/interpretation';
import type { CastTuple, YaoValue } from '../src/divination/domain/types';

const cast = (...v: YaoValue[]) => v as unknown as CastTuple;

describe('变占规则', () => {
  it('七条规则齐全', () => {
    expect(Object.keys(RULES)).toHaveLength(7);
    expect(RULES[4]).toContain('变卦');
    expect(RULES[6]).toContain('用九、用六');
  });

  it('0 爻动：取本卦卦辞', () => {
    const c = cast(7, 8, 7, 8, 7, 8);
    const r = interpret(c);
    expect(r.movingCount).toBe(0);
    expect(r.source).toBe('ben-gua-ci');
    expect(r.benName).toBe('水火既济');
    expect(r.benText).toBe(HEX_DATA['水火既济'].text);
    expect(r.citations).toHaveLength(0);
    expect(r.rule).toBe(RULES[0]);
  });

  it('1 爻动：取本卦动爻爻辞', () => {
    const r = interpret(cast(9, 8, 7, 8, 7, 8));
    expect(r.source).toBe('yao-ci');
    expect(r.citations).toHaveLength(1);
    expect(r.citations[0]).toMatchObject({ index: 0, from: 'ben' });
    expect(r.citations[0].label).toBe('初爻 · 老阳动');
    expect(r.citations[0].line).toEqual(HEX_DATA['水火既济'].lines[0]);
  });

  it('2 爻动：取本卦两动爻，以上爻为主', () => {
    const r = interpret(cast(9, 8, 7, 8, 7, 6));
    expect(r.citations).toHaveLength(2);
    expect(r.citations[0].index).toBe(5);
    expect(r.citations[0].label).toBe('上爻 · 老阴动');
    expect(r.citations[1].index).toBe(0);
    expect(r.citations.every((c) => c.from === 'ben')).toBe(true);
  });

  it('3 爻动：本卦与变卦卦辞并参', () => {
    const r = interpret(cast(9, 6, 7, 8, 7, 6));
    expect(r.source).toBe('both');
    expect(r.benText).toBe(HEX_DATA[r.benName].text);
    expect(r.bianText).toBe(HEX_DATA[r.bianName].text);
    expect(r.citations).toHaveLength(0);
  });

  it('4 爻动：取变卦二不变爻，以下爻为主', () => {
    // 本卦泽天夬，变卦坤为地；不变爻为五爻、上爻
    const r = interpret(cast(9, 9, 9, 9, 8, 8));
    expect(r.bianName).toBe('坤为地');
    expect(r.citations).toHaveLength(2);
    expect(r.citations[0].from).toBe('bian');
    expect(r.citations[0].index).toBe(4);
    expect(r.citations[1].index).toBe(5);
    expect(r.citations[0].line).toEqual(HEX_DATA['坤为地'].lines[4]);
    expect(r.citations[0].label).toBe('五爻 · 不变爻');
  });

  it('5 爻动：取变卦唯一不变爻', () => {
    const r = interpret(cast(9, 9, 9, 9, 9, 8));
    expect(r.citations).toHaveLength(1);
    expect(r.citations[0]).toMatchObject({ index: 5, from: 'bian' });
    expect(r.citations[0].line).toEqual(HEX_DATA['坤为地'].lines[5]);
  });

  it('6 爻动：乾用九、坤用六', () => {
    const qian = interpret(cast(9, 9, 9, 9, 9, 9));
    expect(qian.source).toBe('bian-gua-ci');
    expect(qian.benName).toBe('乾为天');
    expect(qian.bianName).toBe('坤为地');
    expect(qian.bianText).toBe(HEX_DATA['坤为地'].text);
    expect(qian.extra?.join('')).toContain('用九');

    const kun = interpret(cast(6, 6, 6, 6, 6, 6));
    expect(kun.benName).toBe('坤为地');
    expect(kun.bianName).toBe('乾为天');
    expect(kun.extra?.join('')).toContain('用六');
  });
});

import { describe, expect, it } from 'vitest';
import { HEX_DATA } from '../src/divination/data/hexagrams';
import { hexName } from '../src/divination/domain/hexagram';
import { interpret } from '../src/divination/domain/interpretation';
import {
  classifyQuestion,
  detectBoundary,
  focusReading,
} from '../src/divination/domain/questionFocus';
import type { CastTuple, YaoValue } from '../src/divination/domain/types';

const cast = (...v: YaoValue[]) => v as unknown as CastTuple;
const c = cast(9, 8, 7, 8, 7, 8); // 一爻动，有取用爻辞

describe('问事类别识别', () => {
  it('按问题关键词归类', () => {
    expect(classifyQuestion('这个月是否适合主动争取跳槽机会？')).toBe('career');
    expect(classifyQuestion('我们两个人最近相处总是冷淡，要不要摊开谈？')).toBe('love');
    expect(classifyQuestion('这笔投资该不该继续加码进去？')).toBe('wealth');
  });

  it('识别不出具体领域时归入抉择', () => {
    expect(classifyQuestion('这件事接下来要怎么决定呢')).toBe('decision');
  });
});

describe('问题边界识别', () => {
  it('识别胎儿性别问题', () => {
    expect(detectBoundary('预测生娃男女，看看怀的是男孩还是女孩')).toBe('gender');
  });

  it('识别疾病诊断与具体数字问题', () => {
    expect(detectBoundary('帮我看看这是什么病，能不能确诊')).toBe('medical');
    expect(detectBoundary('下一期彩票号码是多少')).toBe('number');
  });

  it('普通孕育问题不触发边界', () => {
    expect(detectBoundary('怀孕期间家里该怎么安排才更顺一些')).toBeNull();
  });
});

describe('问事视角解读', () => {
  const name = hexName(c);
  const interp = interpret(c);

  it('解读随问题变化，而不是同一套卦义模板', () => {
    const career = focusReading('这个月是否适合主动争取跳槽机会？', name, interp);
    const love = focusReading('我们两个人最近相处总是冷淡，要不要摊开谈？', name, interp);
    expect(career.topic).toBe('事业');
    expect(love.topic).toBe('感情');
    expect(career.reading).not.toBe(love.reading);
    expect(career.reading).toContain('求职、升迁或项目推进');
    expect(love.reading).toContain('关系相处');
  });

  it('把取用爻辞的提示落到问题上', () => {
    const r = focusReading('这个月是否适合主动争取跳槽机会？', name, interp);
    expect(r.source).toBe('初爻 · 老阳动');
    expect(r.reading).toContain(HEX_DATA[name].lines[0].tip);
    expect(r.reading).toContain(HEX_DATA[name].lines[0].s);
  });

  it('胎儿性别问题给出边界说明并切到孕育视角', () => {
    const r = focusReading('预测生娃男女，看看怀的是男孩还是女孩', name, interp);
    expect(r.topic).toBe('孕育');
    expect(r.boundary).toContain('不判断胎儿性别');
    expect(r.reading).not.toMatch(/生男孩|生女孩|一定是男|一定是女/);
  });

  it('疾病诊断问题给出不替代医生的说明', () => {
    const r = focusReading('帮我看看这是什么病，能不能确诊', name, interp);
    expect(r.topic).toBe('健康');
    expect(r.boundary).toContain('不能诊断疾病');
  });

  it('无取用爻辞时改用卦辞与行动参考', () => {
    const noMove = cast(7, 8, 7, 8, 7, 8);
    const r = focusReading('要不要换个工作方向呢', hexName(noMove), interpret(noMove));
    expect(r.source).toBe('本卦卦辞');
    expect(r.reading).toContain(HEX_DATA[hexName(noMove)].text);
    expect(r.reading).toContain(HEX_DATA[hexName(noMove)].a);
  });
});

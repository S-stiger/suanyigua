import { describe, expect, it } from 'vitest';
import { coinInner } from '../src/divination/utils/coin';
import { contextOf, mindOf, shichen } from '../src/divination/utils/context';
import { validateQuestion } from '../src/divination/utils/question';

describe('提问校验', () => {
  it('少于 10 字需写得更具体', () => {
    expect(validateQuestion('要不要换工作')).toContain('至少 10 个字');
  });

  it('具体数字类问题被拦截', () => {
    expect(validateQuestion('帮我算一下这期彩票号码')).toContain('不适合用卦象参考');
  });

  it('胎儿性别问题允许提问，在解读页给出边界说明', () => {
    expect(validateQuestion('我这次怀孕是生男生女呢')).toBe('');
  });

  it('具体问题可通过', () => {
    expect(validateQuestion('这个月是否适合主动争取新的合作机会')).toBe('');
  });
});

describe('起卦心象', () => {
  it('按平均蓄力分档', () => {
    expect(mindOf(500).key).toBe('心动');
    expect(mindOf(1200).key).toBe('心定');
    expect(mindOf(3200).key).toBe('心诚');
  });

  it('十二时辰换算', () => {
    const at = (h: number) => new Date(2026, 0, 1, h).getTime();
    expect(shichen(at(0))).toBe('子');
    expect(shichen(at(4))).toBe('寅');
    expect(shichen(at(6))).toBe('卯');
    expect(shichen(at(12))).toBe('午');
  });

  it('无蓄力记录时不展示心象卡', () => {
    expect(contextOf([])).toBeNull();
    expect(contextOf([{ dur: 1000, at: Date.now() }])?.mind.key).toBe('心定');
  });
});

describe('铜钱图案', () => {
  it('字面与背面使用不同渐变', () => {
    expect(coinInner('字')).toContain('url(#coinGold)');
    expect(coinInner('字')).toContain('>乾<');
    expect(coinInner('字')).toContain('>隆<');
    expect(coinInner('背')).toContain('url(#coinGoldDark)');
  });
});

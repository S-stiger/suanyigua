import type { HoldRecord } from './storage';

const SC_NAMES = ['子', '丑', '寅', '卯', '辰', '巳', '午', '未', '申', '酉', '戌', '亥'] as const;

const SC_TIPS: Record<(typeof SC_NAMES)[number], string> = {
  子: '夜深人静，宜向内审视',
  丑: '静极将动，宜蓄势待发',
  寅: '阳气初生，宜开启新事',
  卯: '日出东方，宜着手推进',
  辰: '云行雨施，宜沟通协作',
  巳: '阳气渐盛，宜梳理细节',
  午: '日中光明，宜决断要事',
  未: '日偏西斜，宜复盘调整',
  申: '收敛之时，宜整理收尾',
  酉: '日落西山，宜沉淀总结',
  戌: '暮色沉沉，宜守成勿进',
  亥: '万物归藏，宜休养生息',
};

export function shichen(ts: number): string {
  const h = new Date(ts).getHours();
  return SC_NAMES[Math.floor(((h + 1) % 24) / 2)];
}

export function shichenTip(name: string): string {
  return SC_TIPS[name as (typeof SC_NAMES)[number]] ?? '';
}

export function mindOf(ms: number): { key: string; tip: string } {
  if (ms < 800) {
    return { key: '心动', tip: '起念较快，心绪尚在浮动；下一个问题不妨慢一点再问。' };
  }
  if (ms < 2500) {
    return { key: '心定', tip: '蓄力平稳，杂念较少，注意力集中在当下最关心的一点。' };
  }
  return { key: '心诚', tip: '停留较久，问题在心中沉淀充分，更适合做一次深度反思。' };
}

export interface ContextInfo {
  avgMs: number;
  mind: { key: string; tip: string };
  sc: string;
  scTip: string;
}

export function contextOf(holds: readonly HoldRecord[]): ContextInfo | null {
  if (!holds.length) return null;
  const avgMs = holds.reduce((sum, h) => sum + h.dur, 0) / holds.length;
  const sc = shichen(holds[holds.length - 1].at);
  return { avgMs, mind: mindOf(avgMs), sc, scTip: shichenTip(sc) };
}

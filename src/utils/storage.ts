import type { YaoValue } from '../domain/types';

export interface HoldRecord {
  /** 本次蓄力毫秒数 */
  dur: number;
  /** 松手时刻（毫秒时间戳） */
  at: number;
}

export interface CastRecord {
  question: string;
  /** 六爻结果，索引 0 为初爻 */
  cast: YaoValue[];
  holds: HoldRecord[];
  ben: string;
  bian: string;
  time: string;
}

const KEY = 'syg_history';
const MAX_RECORDS = 100;

function isRecord(value: unknown): value is CastRecord {
  if (!value || typeof value !== 'object') return false;
  const r = value as Partial<CastRecord>;
  return (
    typeof r.question === 'string' &&
    Array.isArray(r.cast) &&
    r.cast.length === 6 &&
    r.cast.every((v) => v === 6 || v === 7 || v === 8 || v === 9) &&
    Array.isArray(r.holds) &&
    typeof r.ben === 'string' &&
    typeof r.bian === 'string' &&
    typeof r.time === 'string'
  );
}

/** 读取历史；损坏条目跳过，不白屏 */
export function loadHistory(): CastRecord[] {
  try {
    const raw = localStorage.getItem(KEY);
    if (!raw) return [];
    const parsed: unknown = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed.filter(isRecord).slice(-MAX_RECORDS);
  } catch {
    return [];
  }
}

export function saveHistory(records: readonly CastRecord[]): boolean {
  try {
    localStorage.setItem(KEY, JSON.stringify(records.slice(-MAX_RECORDS)));
    return true;
  } catch {
    return false;
  }
}

export function clearHistory(): void {
  try {
    localStorage.removeItem(KEY);
  } catch {
    // 存储不可用时静默忽略，页面状态仍会清空
  }
}

export function formatTime(date: Date): string {
  const p = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${p(date.getMonth() + 1)}-${p(date.getDate())} ${p(date.getHours())}:${p(date.getMinutes())}`;
}

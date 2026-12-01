import { reactive } from 'vue';
import type { YaoValue } from '../domain/types';
import { clearHistory, loadHistory, saveHistory, type CastRecord } from '../utils/storage';

export type Screen = 'home' | 'ask' | 'cast' | 'result' | 'history';

export interface ModalState {
  title: string;
  text: string;
  onOk: () => void;
}

interface AppState {
  screen: Screen;
  question: string;
  history: CastRecord[];
  current: number;
  readonly: boolean;
  toast: string;
  modal: ModalState | null;
  /** 每次开启新的起卦会话自增，供起卦页重置状态 */
  sessionId: number;
  /** 归书动画期间拦截返回与重复起卦 */
  bookBusy: boolean;
  bookVisible: boolean;
  bookCast: YaoValue[];
}

export const app = reactive<AppState>({
  screen: 'home',
  question: '',
  history: loadHistory(),
  current: -1,
  readonly: false,
  toast: '',
  modal: null,
  sessionId: 0,
  bookBusy: false,
  bookVisible: false,
  bookCast: [],
});

let toastTimer: number | undefined;

export function showToast(text: string): void {
  app.toast = text;
  if (toastTimer) window.clearTimeout(toastTimer);
  toastTimer = window.setTimeout(() => { app.toast = ''; }, 1800);
}

export function confirmBox(title: string, text: string, onOk: () => void): void {
  app.modal = { title, text, onOk };
}

export function closeModal(): void {
  app.modal = null;
}

export function go(screen: Screen): void {
  if (screen === 'result' && app.current < 0) {
    showToast('请先完成一次起卦');
    return;
  }
  app.screen = screen;
}

export function startCasting(question: string): void {
  app.question = question;
  app.sessionId += 1;
  app.readonly = false;
  app.bookBusy = false;
  app.bookVisible = false;
  app.bookCast = [];
  app.screen = 'cast';
}

export function openRecord(index: number, readonlyMode = true): void {
  if (!app.history[index]) return;
  app.current = index;
  app.readonly = readonlyMode;
  app.screen = 'result';
}

export function showBook(cast: readonly YaoValue[]): void {
  app.bookCast = [...cast];
  app.bookVisible = true;
  app.bookBusy = true;
}

export function closeBook(): void {
  app.bookVisible = false;
  app.bookBusy = false;
  app.bookCast = [];
  go('result');
}

export function addRecord(record: CastRecord): number {
  app.history.push(record);
  if (app.history.length > 100) app.history.splice(0, app.history.length - 100);
  if (!saveHistory(app.history)) showToast('本次记录未能保存');
  return app.history.length - 1;
}

export function clearAllRecords(): void {
  app.history = [];
  app.current = -1;
  clearHistory();
}

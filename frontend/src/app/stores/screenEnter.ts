import { watch } from 'vue';
import { app, type Screen } from './app';
import { auth } from './auth';

/**
 * 页面通过 v-show 常驻挂载，onMounted 只在 App 启动时触发一次。
 * 数据加载 / 权限判断请改用本函数：仅当页面进入且登录态识别完成后执行。
 * 离开再进入会重新执行，便于刷新积分、配置等数据。
 */
export function onScreenEnter(screen: Screen, run: () => void): void {
  watch(
    [() => app.screen, () => auth.checking],
    ([current, checking]) => {
      if (current === screen && !checking) run();
    },
    { immediate: true },
  );
}

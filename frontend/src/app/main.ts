import { createApp } from 'vue';
import App from './App.vue';
import './styles/global.css';

// 按钮长按不弹系统菜单/框选；全页禁止拖拽元素
document.addEventListener('contextmenu', (e) => {
  if ((e.target as HTMLElement | null)?.closest('button')) e.preventDefault();
});
document.addEventListener('dragstart', (e) => e.preventDefault());

// 用真实可视高度驱动布局：微信等内置浏览器底部工具栏会占用视口，
// 但 env(safe-area-inset-bottom) 在微信里多为 0，直接 100dvh 会让底部按钮被工具栏遮住。
// visualViewport.height 是工具栏占用后的实际可见高度，优先用它；不支持时回退 innerHeight。
function syncViewport(): void {
  const doc = document.documentElement;
  const vv = window.visualViewport;
  const h = vv && vv.height > 0 ? vv.height : window.innerHeight;
  doc.style.setProperty('--app-vh', `${h}px`);
  doc.classList.toggle('in-wechat', /MicroMessenger/i.test(navigator.userAgent));
}
syncViewport();
window.addEventListener('resize', syncViewport);
window.addEventListener('orientationchange', syncViewport);
if (window.visualViewport) {
  window.visualViewport.addEventListener('resize', syncViewport);
  window.visualViewport.addEventListener('scroll', syncViewport);
}

createApp(App).mount('#app');

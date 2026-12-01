import { createApp } from 'vue';
import App from './App.vue';
import './styles/global.css';

// 按钮长按不弹系统菜单/框选；全页禁止拖拽元素
document.addEventListener('contextmenu', (e) => {
  if ((e.target as HTMLElement | null)?.closest('button')) e.preventDefault();
});
document.addEventListener('dragstart', (e) => e.preventDefault());

createApp(App).mount('#app');

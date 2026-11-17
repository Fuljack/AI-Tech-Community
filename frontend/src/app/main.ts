import { createApp } from 'vue'
import { createPinia } from 'pinia'
import { MotionPlugin } from '@vueuse/motion'
import App from '@/app/App.vue'
import router from '@/app/router'
import { useThemeStore } from '@/shared/stores/theme'
import '@/app/style.css'

const app = createApp(App)
app.use(createPinia())
app.use(router)
// @vueuse/motion（Day 10 · Hero 动画）：注册 v-motion 指令，支持进场动画 / 滚动驱动变体
app.use(MotionPlugin)
app.mount('#app')

// 主题同步（Task-C014）
// index.html 的内联脚本已在首屏前挂上 .dark，这里做的是：
//  1) 让 store 里的偏好与 DOM 类名保持一致
//  2) 开始监听系统偏好变化（system 模式下自动跟随）
useThemeStore().initTheme()

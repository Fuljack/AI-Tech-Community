import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import { useThemeStore } from './stores/theme'
import './style.css'

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.mount('#app')

// 主题同步（Task-C014）
// index.html 的内联脚本已在首屏前挂上 .dark，这里做的是：
//  1) 让 store 里的偏好与 DOM 类名保持一致
//  2) 开始监听系统偏好变化（system 模式下自动跟随）
useThemeStore().initTheme()

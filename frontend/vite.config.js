import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 通道 4 专用：前端 5173，后端 8083（见 pipeline/RUN_PROMPT.md 通道表）
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    strictPort: true,
    host: '127.0.0.1',
    proxy: {
      '/api': { target: 'http://127.0.0.1:8083', changeOrigin: true },
      '/uploads': { target: 'http://127.0.0.1:8083', changeOrigin: true }
    }
  },
  preview: { port: 5173, strictPort: true },
  build: {
    outDir: 'dist',
    chunkSizeWarningLimit: 1600
  }
})

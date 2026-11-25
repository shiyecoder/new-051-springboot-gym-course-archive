import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import path from 'path'

const API = process.env.API_TARGET || 'http://127.0.0.1:8082'

// 通道 3：后端 8082，前端 5172（端口被别的作业占用时可用 API_TARGET 临时指到别处）
export default defineConfig({
  plugins: [vue()],
  resolve: { alias: { '@': path.resolve(__dirname, 'src') } },
  server: {
    host: '0.0.0.0',
    port: 5172,
    strictPort: true,
    proxy: {
      '/api': { target: API, changeOrigin: true },
      '/uploads': { target: API, changeOrigin: true }
    }
  },
  build: { outDir: 'dist', chunkSizeWarningLimit: 1800 }
})

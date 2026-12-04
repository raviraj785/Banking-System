import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: process.env.BANKING_DEV_API_ORIGIN || 'http://127.0.0.1:8080',
        // Preserve the browser-facing host for local same-origin API requests.
        changeOrigin: false,
      }
    }
  }
})

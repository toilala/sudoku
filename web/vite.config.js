import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

const api = process.env.SUDOKU_API || 'http://localhost:8080'

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/puzzle': api,
      '/solve': api,
      '/hint': api,
    },
  },
})

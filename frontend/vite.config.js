import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: {
    // En développement, /api est renvoyé vers la gateway : pas de CORS à configurer.
    proxy: { '/api': { target: process.env.VITE_PROXY_TARGET ?? 'http://localhost:8889', changeOrigin: true } },
  },
});

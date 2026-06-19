import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  base: '/admin/',
  build: {
    outDir: '../brightgate/src/main/resources/static/admin',
    emptyOutDir: true,
  },
  server: {
    port: 5173,
    proxy: {
      '/portal': 'http://localhost:8080',
      '/oauth2': 'http://localhost:8080',
      '/scim': 'http://localhost:8080',
      '/health': 'http://localhost:8080',
    },
  },
});

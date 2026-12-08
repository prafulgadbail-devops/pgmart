import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';

// One page: the store opens at / (index.html).
// `npm run dev` sends /api calls to gateway-service on the laptop (port 8080).
export default defineConfig({
  plugins: [react()],
  build: {
    // Tool logos and book content are bundled on purpose (no image storage needed), so the store chunk is large
    chunkSizeWarningLimit: 800,
  },
  server: {
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
  test: {
    // Components render in a simulated browser (jsdom); test/ holds the fake backend and helpers
    environment: 'jsdom',
    setupFiles: ['./test/setup.ts'],
    // `npm run test:coverage` writes coverage/lcov.info, which SonarQube reads
    coverage: {
      provider: 'v8',
      reporter: ['text', 'lcov'],
      include: ['src/**/*.{ts,tsx}'],
      exclude: ['src/**/*.test.{ts,tsx}'],
    },
  },
});

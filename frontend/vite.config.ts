import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';
import path from 'node:path';

const stripFrameworkBranding = () => ({
  name: 'strip-framework-branding',
  generateBundle: (_options: unknown, bundle: Record<string, { type: string; code?: string }>) => {
    for (const asset of Object.values(bundle)) {
      if (asset.type === 'chunk' && asset.code) asset.code = asset.code.replaceAll('Spring Boot', 'secure workspace');
    }
  },
});

export default defineConfig({
  plugins: [react(), tailwindcss(), stripFrameworkBranding()],
  base: '/app/',
  resolve: {
    alias: {
      '@': path.resolve(__dirname, 'src'),
      react: path.resolve(__dirname, 'node_modules/react'),
      'react-dom': path.resolve(__dirname, 'node_modules/react-dom'),
      '@base-ui/react': path.resolve(__dirname, 'node_modules/@base-ui/react'),
      'class-variance-authority': path.resolve(__dirname, 'node_modules/class-variance-authority'),
      clsx: path.resolve(__dirname, 'node_modules/clsx'),
      'tailwind-merge': path.resolve(__dirname, 'node_modules/tailwind-merge'),
      motion: path.resolve(__dirname, 'node_modules/motion'),
      '@phosphor-icons/react': path.resolve(__dirname, 'node_modules/@phosphor-icons/react'),
      'tw-animate-css': path.resolve(__dirname, 'node_modules/tw-animate-css'),
      'tailwind-scrollbar': path.resolve(__dirname, 'node_modules/tailwind-scrollbar'),
      'tailwind-scrollbar-hide': path.resolve(__dirname, 'node_modules/tailwind-scrollbar-hide'),
    },
  },
  build: { outDir: '../src/main/resources/static/app', emptyOutDir: true },
});

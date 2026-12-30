/// <reference types="vitest/config" />
import { readFileSync } from 'node:fs'
import path from 'node:path'
import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

/**
 * Conexión de la web publicada: servicios.json, el único lugar donde se escribe. Las variables EXPEDITA_* la reemplazan
 * (pruebas en local) y EXPEDITA_DEMO=si compila la demostración. En `npm run dev` manda .env.local; sin él, modo demo.
 */
function conexion() {
  const s = JSON.parse(readFileSync(path.resolve(import.meta.dirname, 'servicios.json'), 'utf8')) as Record<string, string>
  const demo = process.env.EXPEDITA_DEMO === 'si'
  return {
    'import.meta.env.VITE_SUPABASE_URL': JSON.stringify(demo ? '' : process.env.EXPEDITA_SUPABASE_URL || s.supabaseUrl),
    'import.meta.env.VITE_SUPABASE_ANON_KEY': JSON.stringify(demo ? '' : process.env.EXPEDITA_SUPABASE_ANON_KEY || s.supabaseAnonKey),
  }
}

export default defineConfig(({ command }) => ({
  define: command === 'build' ? conexion() : {},
  plugins: [react(), tailwindcss()],
  resolve: {
    alias: { '@': path.resolve(import.meta.dirname, './src') },
  },
  test: {
    include: ['src/**/*.test.ts'],
  },
}))

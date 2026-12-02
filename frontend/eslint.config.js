// ESLint 10 (flat config). Reglas de corrección, no de estilo:
// el formato lo resuelve Prettier (ver .prettierrc.json).
import js from '@eslint/js'
import globals from 'globals'
import reactHooks from 'eslint-plugin-react-hooks'
import reactRefresh from 'eslint-plugin-react-refresh'

export default [
  { ignores: ['dist', 'node_modules'] },
  js.configs.recommended,
  reactHooks.configs.flat.recommended,
  reactRefresh.configs.vite,
  {
    files: ['**/*.{js,jsx}'],
    languageOptions: {
      ecmaVersion: 'latest',
      sourceType: 'module',
      globals: globals.browser,
      parserOptions: { ecmaFeatures: { jsx: true } },
    },
    rules: {
      // Variables sin usar: error, salvo las que empiezan por mayúscula
      // (componentes importados para JSX) o por _ (ignoradas a propósito).
      'no-unused-vars': ['error', { varsIgnorePattern: '^[A-Z_]', argsIgnorePattern: '^_' }],
      // AuthContext exporta el hook useAuth junto al Provider (patrón habitual).
      'react-refresh/only-export-components': ['error', { allowExportNames: ['useAuth'] }],
      // Deuda conocida: varias páginas cargan datos con useEffect(() => load(), []).
      // Se baja a warning y el script `lint` limita el número de warnings para
      // que no crezca; se elimina al migrar esas cargas (p. ej. a un hook de datos).
      'react-hooks/set-state-in-effect': 'warn',
    },
  },
  {
    // Archivos de configuración que corren en Node.
    files: ['*.config.js'],
    languageOptions: { globals: globals.node },
  },
]

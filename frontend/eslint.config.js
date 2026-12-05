import tseslint from 'typescript-eslint'

/**
 * Reglas de capas de la arquitectura hexagonal del frontend (ver «Estructura hexagonal del frontend» en CLAUDE.md).
 * Solo comprueba fronteras entre capas; no es un linter de estilo. `src/architecture.test.ts` repite las comprobaciones
 * principales como red de seguridad en `npm test`.
 */

const FRAMEWORK = ['react', 'react/*', 'react-dom', 'react-dom/*', 'lucide-react']
const ADAPTERS = '**/adapters/**'
const APPLICATION = '**/application/**'
const BOOTSTRAP = '**/bootstrap/**'

// Navegador y reloj: el núcleo no los toca (el instante lo aporta quien llama).
const PURE_GLOBALS = ['fetch', 'window', 'document', 'localStorage', 'sessionStorage', 'navigator', 'location'].map(
  (name) => ({ name, message: 'El núcleo no usa el navegador: va en un adaptador.' }),
)
const NO_IMPLICIT_CLOCK = [
  { selector: "NewExpression[callee.name='Date'][arguments.length=0]", message: 'No uses new Date() sin argumentos: recibe `now` como parámetro.' },
  { selector: "CallExpression[callee.object.name='Date'][callee.property.name='now']", message: 'No uses Date.now(): recibe `now` como parámetro.' },
]

export default [
  { ignores: ['dist/**', 'node_modules/**', 'e2e/**'] },
  {
    files: ['src/**/*.{ts,tsx}'],
    languageOptions: { parser: tseslint.parser, parserOptions: { ecmaFeatures: { jsx: true } } },
  },
  // domain: núcleo puro. Ni framework, ni adaptadores, ni aplicación, ni composición, ni navegador, ni reloj implícito.
  {
    files: ['src/domain/**/*.ts'],
    ignores: ['**/*.test.ts'],
    rules: {
      'no-restricted-imports': [
        'error',
        {
          patterns: [
            { group: FRAMEWORK, message: 'domain es TypeScript puro: sin React ni librerías de UI.' },
            { group: [ADAPTERS], message: 'domain no depende de los adaptadores: son ellos los que dependen de domain.' },
            { group: [APPLICATION], message: 'domain no depende de application.' },
            { group: [BOOTSTRAP], message: 'domain no conoce la composición.' },
          ],
        },
      ],
      'no-restricted-globals': ['error', ...PURE_GLOBALS],
      'no-restricted-syntax': ['error', ...NO_IMPLICIT_CLOCK],
    },
  },
  // application: casos de uso. Solo domain.
  {
    files: ['src/application/**/*.ts'],
    ignores: ['**/*.test.ts'],
    rules: {
      'no-restricted-imports': [
        'error',
        {
          patterns: [
            { group: FRAMEWORK, message: 'application no usa React.' },
            { group: [ADAPTERS], message: 'application no depende de los adaptadores: usa los puertos de domain.' },
            { group: [BOOTSTRAP], message: 'application no conoce la composición.' },
          ],
        },
      ],
      'no-restricted-globals': ['error', ...PURE_GLOBALS],
      'no-restricted-syntax': ['error', ...NO_IMPLICIT_CLOCK],
    },
  },
  // Adaptadores de salida: implementan puertos de domain; no conocen la UI, los casos de uso ni la composición.
  {
    files: ['src/adapters/out/**/*.ts'],
    ignores: ['**/*.test.ts'],
    rules: {
      'no-restricted-imports': [
        'error',
        {
          patterns: [
            { group: FRAMEWORK, message: 'Un adaptador de salida no usa React.' },
            { group: ['**/adapters/in/**'], message: 'Los adaptadores no se importan entre sí.' },
            { group: [APPLICATION], message: 'Un adaptador de salida implementa puertos de domain; no usa casos de uso.' },
            { group: [BOOTSTRAP], message: 'Un adaptador no conoce la composición.' },
          ],
        },
      ],
    },
  },
  // Adaptador de entrada (UI): usa los casos de uso que le da el contexto; nunca un adaptador de salida ni application.
  {
    files: ['src/adapters/in/**/*.{ts,tsx}'],
    ignores: ['**/*.test.{ts,tsx}'],
    rules: {
      'no-restricted-imports': [
        'error',
        {
          patterns: [
            { group: ['**/adapters/out/**'], message: 'La UI no importa adaptadores de salida: usa los casos de uso de useUseCases().' },
            { group: [APPLICATION], message: 'La UI no importa application: recibe los casos de uso ya construidos por el contexto.' },
            { group: ['**/bootstrap/container'], message: 'Solo main.tsx construye el contenedor; la UI usa useUseCases().' },
          ],
        },
      ],
      'no-restricted-globals': [
        'error',
        { name: 'fetch', message: 'Ningún componente llama a fetch: va en adapters/out/http-api.' },
      ],
    },
  },
]

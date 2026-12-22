/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      fontFamily: {
        sans: ['Inter', 'system-ui', 'sans-serif'],
        mono: ['JetBrains Mono', 'ui-monospace', 'monospace'],
      },
      colors: {
        pitch: {
          950: '#070c17',
          900: '#0b1222',
          850: '#111a2e',
          800: '#17233c',
          700: '#243453',
        },
      },
    },
  },
  plugins: [],
};

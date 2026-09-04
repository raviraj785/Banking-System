/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        sbi: {
          50: '#f0f6ff',
          100: '#e0effe',
          200: '#b9defe',
          300: '#7cc3fd',
          400: '#36a3fa',
          500: '#0c85eb',
          600: '#0168ca',
          700: '#0052a3',
          800: '#003366', // Classic SBI Navy
          900: '#002244',
          950: '#031429',
        },
        gold: {
          50: '#fffbeb',
          100: '#fef3c7',
          200: '#fde68a',
          300: '#fcd34d',
          400: '#fbbf24',
          500: '#f59e0b',
          600: '#d97706',
          700: '#b45309',
        }
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', '-apple-system', 'Segoe UI', 'Roboto', 'sans-serif'],
      },
      boxShadow: {
        'card': '0 2px 10px 0 rgba(0, 34, 68, 0.05), 0 1px 3px 0 rgba(0, 0, 0, 0.03)',
        'card-hover': '0 10px 25px -5px rgba(0, 51, 102, 0.1), 0 8px 10px -6px rgba(0, 0, 0, 0.05)',
        'sbi-glow': '0 0 20px rgba(0, 51, 102, 0.25)',
      }
    },
  },
  plugins: [],
}

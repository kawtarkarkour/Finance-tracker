/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        paper: '#F7F4EE',
        surface: '#FFFFFF',
        border: '#E6E0D4',
        ink: '#1B2A2F',
        muted: '#6B7A7F',
        primary: '#0F766E',
        'primary-hover': '#0B5C56',
        accent: '#E9A23B',
        income: '#2F9E6B',
        expense: '#D9533B',
      },
      borderRadius: {
        card: '14px',
        control: '10px',
      },
      boxShadow: {
        soft: '0 1px 2px rgba(27,42,47,.06)',
      },
      fontFamily: {
        heading: ['Fraunces', 'serif'],
        sans: ['Plus Jakarta Sans', 'sans-serif'],
      },
    },
  },
  plugins: [],
};

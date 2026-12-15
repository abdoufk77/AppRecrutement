import forms from '@tailwindcss/forms';

const inter = ['Inter', 'sans-serif'];
const texte = (taille, lineHeight, letterSpacing, fontWeight) => [
  taille,
  { lineHeight, letterSpacing, fontWeight },
];

/** Tokens repris de recruitai_design_system.md */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        primary: '#2563EB',
        'primary-hover': '#1D4ED8',
        'primary-soft': '#EFF6FF',
        'on-primary': '#FFFFFF',
        'on-primary-soft': '#1E40AF',
        background: '#F8FAFC',
        'on-background': '#0F172A',
        surface: '#FFFFFF',
        'on-surface': '#0F172A',
        'surface-muted': '#F1F5F9',
        'on-surface-muted': '#475569',
        outline: '#E2E8F0',
        'outline-strong': '#CBD5E1',
        'text-secondary': '#475569',
        'text-muted': '#64748B',
        success: '#16A34A',
        'on-success': '#272727',
        'success-soft': '#DCFCE7',
        'on-success-soft': '#166534',
        warning: '#D97706',
        'on-warning': '#2A2A2A',
        'warning-soft': '#FEF3C7',
        'on-warning-soft': '#92400E',
        error: '#DC2626',
        'on-error': '#FFFFFF',
        'error-soft': '#FEE2E2',
        'on-error-soft': '#991B1B',
        'info-soft': '#E0F2FE',
        'on-info-soft': '#075985',
      },
      borderRadius: { sm: '4px', DEFAULT: '8px', md: '8px', lg: '12px', full: '9999px' },
      fontFamily: { sans: inter },
      fontSize: {
        'display-lg': texte('36px', '44px', '-0.75px', '700'),
        'display-lg-mobile': texte('28px', '36px', '-0.5px', '700'),
        'headline-lg': texte('24px', '32px', '-0.35px', '600'),
        'headline-md': texte('20px', '28px', '-0.2px', '600'),
        'title-lg': texte('18px', '26px', '-0.1px', '600'),
        'title-md': texte('16px', '24px', '0px', '600'),
        'body-lg': texte('16px', '24px', '0px', '400'),
        'body-md': texte('14px', '20px', '0px', '400'),
        'body-sm': texte('13px', '18px', '0px', '400'),
        'label-lg': texte('14px', '20px', '0px', '500'),
        'label-md': texte('13px', '18px', '0px', '500'),
        'label-sm': texte('12px', '16px', '0.1px', '500'),
      },
      transitionDuration: { DEFAULT: '120ms' },
      transitionTimingFunction: { DEFAULT: 'ease-out' },
      keyframes: {
        entree: { from: { opacity: 0, transform: 'translateY(4px)' }, to: { opacity: 1, transform: 'none' } },
      },
      animation: { entree: 'entree 200ms cubic-bezier(0.2, 0, 0, 1)' },
    },
  },
  plugins: [forms],
};

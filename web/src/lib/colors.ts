// Alba Sin Gluten — Color palette based on the logo
// Use these tokens everywhere instead of hardcoded colors

export const colors = {
  // Primary brand — brown/copper from logo
  primary: {
    DEFAULT: '#7B4A2A',
    light: '#A0694B',
    dark: '#5C3720',
    bg: '#F5EDE4',       // cream background
    bgDark: '#EDE0D4',   // darker cream for hover/active
    border: '#D4C4B0',
    text: '#3E2723',     // dark brown text
    textLight: '#6D4C41', // medium brown text
    textMuted: '#8D6E63', // muted brown
  },
  // Status colors — adapted to palette
  status: {
    pending: { bg: '#F5EDE4', text: '#7B4A2A', border: '#D4C4B0' },
    inProgress: { bg: '#E8D5C4', text: '#5C3720', border: '#C4A882' },
    ready: { bg: '#E8F5E9', text: '#2E7D32', border: '#A5D6A7' },
    delivered: { bg: '#D7CCC8', text: '#3E2723', border: '#BCAAA4' },
    cancelled: { bg: '#FFEBEE', text: '#C62828', border: '#EF9A9A' },
  },
  // Payment status
  payment: {
    paid: { bg: '#E8F5E9', text: '#2E7D32' },
    depositPaid: { bg: '#FFF3E0', text: '#E65100' },
    unpaid: { bg: '#FFEBEE', text: '#C62828' },
  },
  // UI elements
  ui: {
    white: '#FFFFFF',
    gray: {
      50: '#FAFAFA',
      100: '#F5F5F5',
      200: '#EEEEEE',
      300: '#E0E0E0',
      400: '#BDBDBD',
      500: '#9E9E9E',
      600: '#757575',
      700: '#616161',
      800: '#424242',
      900: '#212121',
    },
    destructive: '#C62828',
    destructiveBg: '#FFEBEE',
  },
} as const

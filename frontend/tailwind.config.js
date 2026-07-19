/** @type {import("tailwindcss").Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{vue,js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        "bg-base": "#f8fafc",
        "bg-surface": "#ffffff",
        "text-primary": "#1e293b",
        "text-muted": "#64748b",
        "accent-primary": "#3b82f6",
        "border-default": "#e2e8f0",
        "state-error": "#ef4444",
        "state-success": "#10b981",
      },
      fontFamily: {
        sans: ["Inter", "system-ui", "-apple-system", "sans-serif"],
        mono: ["JetBrains Mono", "Fira Code", "monospace"],
      },
      borderRadius: {
        "ui-sm": "0.375rem",
        "ui-md": "0.5rem",
        "ui-lg": "0.75rem",
      },
    },
  },
  plugins: [],
}

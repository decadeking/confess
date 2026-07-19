# UI Context

## Theme

- The project adopts a soft neutral light-dark dual mode with low-tech AI sense. Abandons overly cold mechanical cyber styles, uses layered matte surfaces, subtle gradient transitions and low-saturation tone matching. The overall visual is simple and textured, with moderate blank space, delicate shadow layering, and interactive elements with gentle dynamic feedback, presenting a stable, elegant and practical enterprise-level interface temperament. The visual system is compatible with dual technical solutions of Tailwind CSS and Element Plus. Tailwind CSS is used for global unified visual tuning, layout arrangement and fine style customization, while Element Plus serves as a supplementary business component library for complex scenarios. All styles follow unified color tokens, rounded corners and layout specifications to avoid visual style fragmentation and maintain consistent high-level texture of the whole project.

## Colors

[Define your color tokens as CSS custom properties.
All components must use these tokens — no hardcoded
hex values.]

| Role            | CSS Variable       | Value    |
| --------------- | ------------------ | -------- |
| Page background | `--bg-base`        | `#f8fafc` |
| Surface         | `--bg-surface`     | `#ffffff` |
| Primary text    | `--text-primary`   | `#1e293b` |
| Muted text      | `--text-muted`     | `#64748b` |
| Primary accent  | `--accent-primary` | `#3b82f6` |
| Border          | `--border-default` | `#e2e8f0` |
| Error           | `--state-error`    | `#ef4444` |
| Success         | `--state-success`  | `#10b981` |

## Typography

| Role      | Font              | Variable      |
| --------- | ----------------- | ------------- |
| UI text   | Inter | `--font-sans` |
| Code/mono | JetBrains Mono | `--font-mono` |

## Border Radius

| Context           | Class            |
| ----------------- | ---------------- |
| Inline / small UI | `rounded-md` |
| Cards / panels    | `rounded-lg` |
| Modals / overlays | `rounded-xl` |

## Component Library

- shadcn-vue on top of Tailwind CSS. All custom business components are uniformly placed in components/ui/. Use official CLI to add and initialize basic components, avoid manual handwriting of basic UI components, and perform secondary lightweight encapsulation based on business requirements to ensure low AI sense and personalized visual characteristics.

## Layout Patterns

- Pattern — Main business layout adopts full-viewport adaptive layout, supporting left sidebar navigation + main content workspace + right attribute panel triple layout, with flexible split proportion
- Pattern — Fixed width for primary sidebars with adaptive scaling following screen resolution, separated by subtle border and shadow layering to strengthen spatial hierarchy
- Pattern — Global modals adopt centered overlay display, with backdrop blur and translucent background, layered shadow improvement, avoiding rigid full-solid background
- Pattern — Top navigation bar with bottom fine dividing line, built-in lightweight floating shadow on scrolling, integrating breadcrumb navigation and functional operation area

## Icons

- Lucide Vue Next. Uniform stroke-based linear icons, no filled cartoon icons to ensure minimalist and advanced visual consistency. Size specification: h-4 w-4 for inline auxiliary icons, h-5 w-5 for button and functional icons, h-6 w-6 for module header icons.

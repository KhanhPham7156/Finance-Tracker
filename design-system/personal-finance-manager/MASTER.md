# Design System Master File

> **LOGIC:** When building a specific page, first check `design-system/personal-finance-manager/pages/[page-name].md`.
> If that file exists, its rules **override** this Master file.
> If not, strictly follow the rules below.

---

**Project:** Personal Finance Manager
**Generated:** 2026-12-05
**Category:** Banking/Traditional Finance
**Locale:** English (`lang="en"`, USD `$142,850.00` or configurable currency, dates `MMM D, YYYY`) — single-locale UI copy
**Token files:** `tokens.json` (W3C Design Tokens Community Group JSON).
**CSS variables:** `tokens.css` (`:root` custom properties).
Token files are master-level only; `--page` overrides do not emit tokens.
**Design Dials:** Density 7/10 (Standard)

---

## Global Rules

### Color Palette

#### Light Mode (`:root`, Default)

| Role | Hex | CSS Variable |
|------|-----|--------------|
| Primary | `#18181B` | `--color-primary` |
| On Primary | `#FFFFFF` | `--color-on-primary` |
| Secondary | `#1E3A8A` | `--color-secondary` |
| On Secondary | `#FFFFFF` | `--color-on-secondary` |
| Accent/CTA | `#1D4ED8` | `--color-accent` |
| On Accent/CTA | `#FFFFFF` | `--color-on-accent` |
| Background | `#FAFAFA` | `--color-background` |
| Foreground | `#09090B` | `--color-foreground` |
| Card | `#FFFFFF` | `--color-card` |
| Card Foreground | `#09090B` | `--color-card-foreground` |
| Muted | `#F4F4F5` | `--color-muted` |
| Muted Foreground | `#52525B` | `--color-muted-foreground` |
| Border (Dividers/Cards) | `#E4E4E7` | `--color-border` |
| Input Border (≥ 3:1 AA) | `#71717A` | `--color-input-border` |
| Destructive | `#DC2626` | `--color-destructive` |
| On Destructive | `#FFFFFF` | `--color-on-destructive` |
| Ring | `#1D4ED8` | `--color-ring` |
| Selection | `rgba(29, 78, 216, 0.16)` | `--color-selection` |

#### Dark Mode (`[data-theme="dark"]` / `.dark`)

| Role | Hex | CSS Variable |
|------|-----|--------------|
| Primary | `#FAFAFA` | `--color-primary` |
| On Primary | `#18181B` | `--color-on-primary` |
| Secondary | `#60A5FA` | `--color-secondary` |
| On Secondary | `#18181B` | `--color-on-secondary` |
| Accent/CTA | `#2563EB` | `--color-accent` |
| On Accent/CTA | `#FFFFFF` | `--color-on-accent` |
| Background | `#09090B` | `--color-background` |
| Foreground | `#FAFAFA` | `--color-foreground` |
| Card | `#111113` | `--color-card` |
| Card Foreground | `#FAFAFA` | `--color-card-foreground` |
| Muted | `#18181B` | `--color-muted` |
| Muted Foreground | `#A1A1AA` | `--color-muted-foreground` |
| Border (Dividers/Cards) | `#27272A` | `--color-border` |
| Input Border (≥ 3:1 AA) | `#71717A` | `--color-input-border` |
| Destructive | `#DC2626` | `--color-destructive` |
| On Destructive | `#FFFFFF` | `--color-on-destructive` |
| Ring | `#60A5FA` | `--color-ring` |
| Selection | `rgba(96, 165, 250, 0.28)` | `--color-selection` |

#### Semantic Finance Tokens (Light & Dark)

| Role | Light Hex | Dark Hex | CSS Variable | Usage |
|------|-----------|----------|--------------|-------|
| Income | `#047857` | `#34D399` | `--color-income` | Positive cashflow, income amounts (always pair with `+` & directional SVG icon) |
| Income Subtle | `#ECFDF5` | `rgba(16, 185, 129, 0.14)` | `--color-income-subtle` | Income badge / pill background |
| Expense | `#B91C1C` | `#F87171` | `--color-expense` | Negative cashflow, expense amounts (always pair with `-` & directional SVG icon) |
| Expense Subtle | `#FEF2F2` | `rgba(239, 68, 68, 0.14)` | `--color-expense-subtle` | Expense badge / over-budget pill background |
| Warning | `#B45309` | `#FBBF24` | `--color-warning` | Budget 80%–99% threshold warning |
| Warning Subtle | `#FFFBEB` | `rgba(245, 158, 11, 0.14)` | `--color-warning-subtle` | Warning badge / alert background |
| Transfer | `#1D4ED8` | `#60A5FA` | `--color-transfer` | Internal account transfers (pair with transfer arrow SVG icon) |
| Transfer Subtle | `#EFF6FF` | `rgba(59, 130, 246, 0.14)` | `--color-transfer-subtle` | Transfer badge background |

#### Data Visualization Tokens (Recharts)

| Role | Light Hex | Dark Hex | CSS Variable | Usage |
|------|-----------|----------|--------------|-------|
| Series 1 | `#1D4ED8` | `#60A5FA` | `--color-chart-1` | Primary series (Net cashflow / Checking) |
| Series 2 | `#047857` | `#34D399` | `--color-chart-2` | Income / Savings series |
| Series 3 | `#B45309` | `#FBBF24` | `--color-chart-3` | Discretionary / Warning series |
| Series 4 | `#6D28D9` | `#A78BFA` | `--color-chart-4` | Recurring / Bills series |
| Series 5 | `#0F766E` | `#2DD4BF` | `--color-chart-5` | Investments / Other series |
| Chart Grid | `#E4E4E7` | `#27272A` | `--color-chart-grid` | CartesianGrid stroke & axis lines |

**Color Notes:** Neutral obsidian + cobalt blue. All Light and Dark text/surface pairs meet WCAG AA (≥ 4.5:1), and `--color-input-border` (`#71717A`) meets WCAG 2.1 SC 1.4.11 non-text contrast in both Light (`4.83:1` on `--color-card`, `4.61:1` on `--color-background`) and Dark (`4.10:1` on `--color-card`). Dark mode uses layered obsidian surfaces (`#09090B` → `#111113` → `#18181B`) with crisp `1px` `#27272A` borders instead of pure black `#000000`.

### Typography

- **Heading Font:** IBM Plex Sans
- **Body Font:** IBM Plex Sans
- **Monospace / Financial Figures:** IBM Plex Mono (always apply `font-family: var(--font-mono); font-variant-numeric: tabular-nums;` via `.mono-num` on monetary values, balances, percentages, and table numeric columns)
- **Mood:** financial, trustworthy, professional, banking, serious
- **Google Fonts:** [IBM Plex Sans + IBM Plex Mono](https://fonts.googleapis.com/css2?family=IBM+Plex+Mono:wght@400;500;600&family=IBM+Plex+Sans:wght@400;500;600;700&display=swap)

**CSS Import:**
```css
@import url('https://fonts.googleapis.com/css2?family=IBM+Plex+Mono:wght@400;500;600&family=IBM+Plex+Sans:wght@400;500;600;700&display=swap');
```

#### Type Scale

| Token | Value | Usage |
|-------|-------|-------|
| `--text-xs` | `12px` | Table headers, uppercase labels, badge text, inline errors |
| `--text-sm` | `13px` | Category tags, secondary meta, swatch labels |
| `--text-base` | `14px` | Body copy, table cells, buttons, nav items |
| `--text-md` | `15px` | Form inputs |
| `--text-lg` | `18px` | Section headings (`h2`) |
| `--text-xl` | `24px` | Page title (`h1`) |
| `--text-2xl` | `26px` | Primary KPI figures |

### Spacing & Radius Variables

*Density: 7/10 — Standard*

| Token | Value | Usage |
|-------|-------|-------|
| `--space-xs` | `4px` / `0.25rem` | Tight gaps |
| `--space-sm` | `8px` / `0.5rem` | Icon gaps, inline spacing |
| `--space-md` | `16px` / `1rem` | Standard padding |
| `--space-lg` | `24px` / `1.5rem` | Section padding |
| `--space-xl` | `32px` / `2rem` | Large gaps |
| `--space-2xl` | `48px` / `3rem` | Section margins |
| `--space-3xl` | `64px` / `4rem` | Hero padding |

| Token | Value | Usage |
|-------|-------|-------|
| `--radius-sm` | `4px` | Buttons, badges, small controls |
| `--radius-md` | `6px` | Cards, table wrappers, code blocks |
| `--radius-lg` | `8px` | Form inputs, filter selects |
| `--radius-xl` | `16px` | Modals, drawers |
| `--radius-full` | `9999px` | Progress bars, pills |

### Shadow Depths

| Level | Light Value | Dark Value | Usage |
|-------|-------------|------------|-------|
| `--shadow-sm` | `0 1px 2px rgba(2, 6, 23, 0.05)` | `0 1px 2px rgba(0, 0, 0, 0.3)` | Subtle lift |
| `--shadow-md` | `0 4px 6px rgba(2, 6, 23, 0.08)` | `0 4px 8px rgba(0, 0, 0, 0.4)` | Cards, buttons |
| `--shadow-lg` | `0 10px 15px rgba(2, 6, 23, 0.1)` | `0 10px 20px rgba(0, 0, 0, 0.5)` | Dropdowns, toasts |
| `--shadow-xl` | `0 20px 25px rgba(2, 6, 23, 0.15)` | `0 20px 30px rgba(0, 0, 0, 0.6)` | Modals |

---

## Component Specs

> All components reference semantic CSS variables so they automatically adapt between Light (`:root`) and Dark (`.dark`) modes.

### Numeric Utility

```css
.mono-num {
  font-family: var(--font-mono);
  font-variant-numeric: tabular-nums;
}
```

### Buttons

```css
.btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: var(--space-sm);
  padding: 9px 16px;
  border-radius: var(--radius-sm);
  font-family: inherit;
  font-size: var(--text-base);
  font-weight: 600;
  border: 1px solid transparent;
  cursor: pointer;
  transition: opacity 180ms ease, background-color 180ms ease, border-color 180ms ease, transform 180ms ease;
}
.btn:focus-visible { outline: 2px solid var(--color-ring); outline-offset: 2px; }
.btn:active:not(:disabled) { transform: translateY(0); opacity: 0.88; }
.btn:disabled {
  background: var(--color-muted);
  color: var(--color-muted-foreground);
  border-color: var(--color-border);
  cursor: not-allowed;
}

@media (pointer: coarse), (max-width: 767px) {
  .input,
  .select {
    font-size: 16px;
  }
  .btn,
  .nav-item,
  .clear-btn,
  .check-hit,
  .select,
  .sort-btn,
  .toast-undo {
    min-height: 44px;
    min-width: 44px;
  }
}

.btn-primary { background: var(--color-accent); color: var(--color-on-accent); }
.btn-primary:hover:not(:disabled) { opacity: 0.92; transform: translateY(-1px); }

.btn-navy { background: var(--color-primary); color: var(--color-on-primary); }
.btn-navy:hover:not(:disabled) { opacity: 0.9; }

.btn-secondary { background: transparent; color: var(--color-foreground); border-color: var(--color-input-border); }
.btn-secondary:hover:not(:disabled) { background: var(--color-muted); }

.btn-destructive { background: var(--color-destructive); color: var(--color-on-destructive); }
.btn-destructive:hover:not(:disabled) { opacity: 0.9; }
```

### Badges & Category Tags

```css
.badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 3px 10px;
  border-radius: var(--radius-sm);
  border: 1px solid transparent;
  font-size: var(--text-xs);
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}
.badge-income { background: var(--color-income-subtle); color: var(--color-income); }
.badge-expense { background: var(--color-expense-subtle); color: var(--color-expense); }
.badge-warning { background: var(--color-warning-subtle); color: var(--color-warning); }
.badge-transfer { background: var(--color-transfer-subtle); color: var(--color-transfer); }
```
*Always pair semantic badges and category tags with a `14px` inline SVG icon (`arrow-up-right`, `arrow-down-left`, `alert-triangle`, `arrow-left-right`) — never rely on color dots alone.*

### Cards

```css
.card {
  background: var(--color-card);
  color: var(--color-card-foreground);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  padding: 20px;
  transition: border-color 200ms ease, box-shadow 200ms ease;
}

.card-interactive { cursor: pointer; }
.card-interactive:hover { border-color: var(--color-input-border); box-shadow: var(--shadow-md); }
```

### Inputs & Validation

```css
.input {
  width: 100%;
  min-width: 0;
  background: var(--color-card);
  color: var(--color-foreground);
  padding: 10px 14px;
  border: 1px solid var(--color-input-border);
  border-radius: var(--radius-lg);
  font-family: inherit;
  font-size: var(--text-md);
  transition: border-color 180ms ease, box-shadow 180ms ease;
}
.input::placeholder { color: var(--color-muted-foreground); }
.input:focus-visible {
  border-color: var(--color-ring);
  outline: 2px solid var(--color-ring);
  outline-offset: 2px;
}
.input:disabled {
  background: var(--color-muted);
  color: var(--color-muted-foreground);
  cursor: not-allowed;
}
.input[aria-invalid="true"],
.input-error {
  border-color: var(--color-destructive);
}
.field-error {
  margin-top: var(--space-xs);
  font-size: var(--text-xs);
  color: var(--color-expense);
}
.alert-error {
  display: flex;
  align-items: flex-start;
  gap: var(--space-sm);
  padding: 12px 14px;
  border-radius: var(--radius-md);
  background: var(--color-expense-subtle);
  color: var(--color-expense);
  border: 1px solid var(--color-expense);
  font-size: var(--text-sm);
  font-weight: 500;
}
```
*Use `.alert-error` (`role="alert"`) at the top of forms/modals for API or server-side validation failures.*

### Budget Progress Bar

- Track: `role="progressbar"`, `aria-valuenow`, `aria-valuemin="0"`, `aria-valuemax="100"`, `aria-label`. Height `8px`, `background: var(--color-muted)`, `border-radius: var(--radius-full)`.
- Threshold states:
  - Safe (`< 80%`): fill `var(--color-income)`
  - Warning (`80%–99%`): fill `var(--color-warning)` + `.badge-warning` with warning SVG icon
  - Over-budget (`≥ 100%`): fill `var(--color-expense)` + `.badge-expense` with alert SVG icon

### App Shell, Filter Toolbar & Data Table

- **Sidebar Nav Item:** `padding: 8px 12px`, `border-radius: var(--radius-md)`. Default `color: var(--color-muted-foreground)`. Active: `background: var(--color-transfer-subtle)`, `color: var(--color-transfer)` (ensures ≥ 4.5:1 AA contrast in both Light `#1D4ED8` and Dark `#60A5FA`), `font-weight: 600`.
- **Mobile (`375px` / `< 768px`):** Sidebar collapses into a slide-over drawer triggered by a `44×44px` menu button in the topbar; `.table-wrap` retains horizontal scroll with `white-space: nowrap` numeric columns.
- **Filter Toolbar:** Search input with clear (`×`) button + Date Range / Account / Category `<select>` controls. Keep destructive bulk actions (`Delete Selected`) separated from creation CTAs (`+ Add Transaction`) and disabled when 0 rows are selected.
- **Data Table:** Sortable column headers (`aria-sort="ascending" | "descending" | "none"`), row selection checkboxes (`44×44px` touch hit area on mobile), right-aligned `.mono-num` amounts, and `From → To` account clarity on `Transfer` rows.

### Modals, Destructive Confirmation & Undo Toast

```css
.modal-overlay {
  background: rgba(2, 6, 23, 0.6);
  backdrop-filter: blur(4px);
}

.modal {
  background: var(--color-card);
  color: var(--color-card-foreground);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-xl);
  padding: 28px;
  box-shadow: var(--shadow-xl);
  max-width: 480px;
  width: 100%;
}
```
- **Destructive Confirmation:** Never execute permanent deletion (`Delete`) from a toolbar click without a confirmation modal naming the affected record(s) and offering a secondary `Cancel` button alongside `.btn-destructive`.
- **Undo Toast:** After soft-delete or bulk update, show a bottom-right toast (`--shadow-lg`, `role="status"`, `aria-live="polite"`) with an `Undo` action for 5–8 seconds.

### Empty & Loading States

- **Empty State:** Centered inside `.card` or `.table-wrap` with a `24px` SVG icon, concise explanation (e.g., *"No transactions found for this period."*), and primary recovery CTA (`+ Add Transaction` or `Clear Filters`).
- **Skeleton State:** Placeholder bars using `var(--color-muted)` with subtle opacity pulse (disabled when `prefers-reduced-motion: reduce`).

### Keyboard Shortcuts & Help Popover

- `/` — Focus transaction search input
- `N` — Open "Add Transaction" modal (when not typing in an input)
- `?` — Open Keyboard Shortcuts & Accounting Help popover (explains shortcuts and how `Transfer` is excluded from expense totals)
- `Esc` — Close active modal, help popover, detail drawer, or blur search input

### Reduced Motion

```css
@media (prefers-reduced-motion: reduce) {
  .skeleton-bar {
    animation: none;
  }
  body,
  .btn,
  .input,
  .select,
  .card,
  .nav-item {
    transition-property: background-color, border-color, color, opacity;
    transition-duration: 120ms;
  }
  .btn-primary:hover:not(:disabled),
  .btn:active:not(:disabled) {
    transform: none;
  }
}
```

---

## Style Guidelines

**Style:** Minimalism & Swiss Style

**Keywords:** Clean, simple, spacious, functional, white space, high contrast, geometric, sans-serif, grid-based, essential

**Best For:** Enterprise apps, dashboards, documentation sites, SaaS platforms, professional tools

**Key Effects:** Subtle hover (180–250ms), smooth transitions, sharp shadows if any, clear type hierarchy, fast loading

### Page Pattern

**Pattern Name:** App Shell (Sidebar + Filterable Data Table + Detail Panel)

- **Conversion Strategy:** Internal application workflow — optimize for scan speed, keyboard navigation, and data density rather than marketing conversion.
- **CTA Placement:** Toolbar action buttons (no marketing hero or trial CTA)
- **Section Order:** Sidebar / Top Navigation > Filter & Search Bar > KPI / Status Strip > Primary Data Table > Detail Panel

---

## Anti-Patterns (Do NOT Use)

- ❌ Playful design
- ❌ Poor security UX
- ❌ AI purple/pink gradients

### Additional Forbidden Patterns

- ❌ **Emojis as icons** — Use SVG icons (Heroicons, Lucide, Simple Icons)
- ❌ **Missing cursor:pointer** — All clickable elements must have cursor:pointer
- ❌ **Layout-shifting hovers** — Avoid scale transforms that shift layout
- ❌ **Low contrast text** — Maintain 4.5:1 minimum contrast ratio (and 3:1 for input borders)
- ❌ **Instant state changes** — Always use transitions (150-300ms), except under `prefers-reduced-motion: reduce`
- ❌ **Invisible focus states** — Focus states must be visible for a11y

---

## Pre-Delivery Checklist

Before delivering any UI code, verify:

- [ ] No emojis used as icons (use SVG instead)
- [ ] All icons from consistent icon set (Heroicons/Lucide)
- [ ] `cursor-pointer` on all clickable elements
- [ ] Hover, active, disabled, and error states implemented with smooth transitions (150-300ms)
- [ ] Light mode & Dark mode: text contrast 4.5:1 minimum, input borders 3:1 minimum (`--color-input-border`)
- [ ] Dark mode uses layered obsidian surfaces (`#09090B` / `#111113`) with visible `1px` borders
- [ ] Financial numbers use `IBM Plex Mono` (`--font-mono`) + `tabular-nums` and never rely on color alone (`+`/`-` + SVG icon)
- [ ] Focus states visible for keyboard navigation; `aria-live="polite"` for status feedback
- [ ] `prefers-reduced-motion` respected (disable transforms/pulse while preserving state changes)
- [ ] Responsive: 375px, 768px, 1024px, 1440px (no horizontal scroll on mobile)
- [ ] No content hidden behind fixed navbars

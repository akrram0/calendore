# Design System — Google Calendar Client

## Identity & Aesthetic Direction
- Neo-pastel, calm, high-legibility calendar UI with Light and Dark themes (`Light | Dark | Auto`), generous whitespace, and clear visual hierarchy.
- Typography: System sans-serif (`FontFamily.SansSerif`), strictly **2 font weights** per screen: `FontWeight.Medium` (500) and `FontWeight.Bold` (700).
- Never invent ad-hoc hex colors, spacing, or radii outside the tokens below.

## Color Tokens

### Light Theme
- `background`: `#F7F7FA`
- `surface`: `#FFFFFF`
- `surfaceMuted`: `#EFEFF5`
- `surfaceElevated`: `#FFFFFF`
- `border`: `#E6E6EE`
- `textPrimary`: `#18181B`
- `textSecondary`: `#6B6B76`
- `primary`: `#4736D1`
- `onPrimary`: `#FFFFFF`
- `primaryContainer`: `#EAE7FB`
- `onPrimaryContainer`: `#2B1FA3`
- `accentLime`: `#CEEE3A` (Today badge, `+` FAB, `"You're free"`, countdown pills)
- `onAccentLime`: `#18181B`
- `danger`: `#D94632` (Current-time indicator, conflict banner, delete)
- `dangerContainer`: `#FDE6E1`
- `onDangerContainer`: `#8C2314`

### Dark Theme
- `background`: `#0E0E13`
- `surface`: `#181822`
- `surfaceMuted`: `#222230`
- `surfaceElevated`: `#1F1F2C`
- `border`: `#2C2C3C`
- `textPrimary`: `#F4F4F6`
- `textSecondary`: `#A1A1AA`
- `primary`: `#6D5DF6`
- `onPrimary`: `#FFFFFF`
- `primaryContainer`: `#28234A`
- `onPrimaryContainer`: `#D6D0FF`
- `accentLime`: `#CEEE3A`
- `onAccentLime`: `#18181B`
- `danger`: `#EF624E`
- `dangerContainer`: `#3B1B18`
- `onDangerContainer`: `#FFD6D0`

### Calendar Category Palette
Every event dot, tinted event card, and detail hero card MUST derive its colors strictly from its assigned calendar's base color:
- **Work (Indigo)**: base `#4736D1`, lightTint `#EAE7FB`, darkTint `#26214A`, lightOnTint `#2B1FA3`, darkOnTint `#D9D4FF`
- **Personal (Coral)**: base `#E04F33`, lightTint `#FCE0D7`, darkTint `#3E201A`, lightOnTint `#8F2714`, darkOnTint `#FFD3C8`
- **Family (Olive/Sage)**: base `#5E8B00`, lightTint `#E5F2C9`, darkTint `#253314`, lightOnTint `#385400`, darkOnTint `#D5EDA2` *(kept distinct from System Lime `#CEEE3A`)*
- **Birthdays (Magenta)**: base `#D92D7A`, lightTint `#FCE0EE`, darkTint `#3E1A2B`, lightOnTint `#8D134B`, darkOnTint `#FFCFE4`
- **Holidays (Sky Blue)**: base `#2F80ED`, lightTint `#DCEBFB`, darkTint `#192B45`, lightOnTint `#134A94`, darkOnTint `#C6DFFF`

## Spacing Scale (8pt Grid)
- `xs`: `4.dp` — tight inline icon gaps, month event dots
- `sm`: `8.dp` — chip spacing, label-to-value gaps
- `md`: `16.dp` — screen horizontal padding, card inner padding, item gaps
- `lg`: `24.dp` — section breaks, form card gaps, minimum clearance above CTAs
- `xl`: `32.dp` — hero header spacing
- `xxl`: `48.dp` — large visual separation
- `xxxl`: `64.dp` — top illustration margins

## Border-Radius Tiers & Usage Rules
- `sm = 12.dp` — date/time chips, icon badges, compact alert boxes, squircle Today/`+` buttons (`16.dp` for `56.dp` FAB)
- `md = 20.dp` — grouped settings cards, timeline event blocks, month event rows
- `lg = 28.dp` — event detail hero banner, modal sheets
- `full = 999.dp` — floating bottom nav dock, segmented `Day | Week | Month` switcher, filter chips, avatars (`CircleShape`), primary CTA pill buttons

## Surface & Elevation
- Floating bottom dock: `surfaceElevated` at `0.96f` alpha + `1.dp` `border` stroke + `12.dp` shadow elevation.
- Hero decorative shapes: subtle translucent overlays (`0.14f` white/tint alpha), never reducing text contrast below WCAG AA.

## Typography Scale
- `display`: `28.sp` / lineHeight `34.sp` / `FontWeight.Bold` — screen headers (`December`, `Agenda`, `Calendars`), Welcome headline
- `title`: `20.sp` / lineHeight `26.sp` / `FontWeight.Bold` — section dates (`Friday, 4 Dec`), Event Details title
- `bodyBold`: `15.sp` / lineHeight `20.sp` / `FontWeight.Bold` — event card titles, settings labels, primary buttons
- `bodyMedium`: `14.sp` / lineHeight `20.sp` / `FontWeight.Medium` — Welcome subtitle, notes, descriptions
- `caption`: `13.sp` / lineHeight `18.sp` / `FontWeight.Medium` — event subtitles (`Work · Video call`), chip labels
- `micro`: `11.sp` / lineHeight `14.sp` / `FontWeight.Medium` — weekday initials, `DISPLAY` section label, Hijri sub-dates, week numbers

## Layout & Accessibility Guardrails
1. **Welcome Screen**: Flexible vertical layout with `verticalScroll` fallback and `>= 24.dp` clearance between subtitle and primary CTA.
2. **Floating Bottom Dock Clearance**: Every scrollable screen with the floating dock must include `navigationBarsPadding()` + `96.dp` bottom `contentPadding` so final items scroll cleanly above the dock.
3. **Day & Week Timelines**:
   - Keep top/bottom hour labels padded (`16.dp`) so `09:00` / `00:00` never clip.
   - Events `<= 45 min` use compact single-line layout (`Title · HH:mm–HH:mm`) with minimum `44.dp` height.
   - Render the current-time indicator behind event cards (with left-gutter timestamp pill) so card text stays 100% legible.
   - Split concurrent overlapping events into equal-width columns.
4. **Hero Card Contrast**: Compute luminance on the calendar base color to choose crisp `#FFFFFF` or `#18181B` foreground text.
5. **Tap Targets**: All interactive icons, checkboxes, and day cells maintain `>= 48.dp` touch target (visually padded if needed).

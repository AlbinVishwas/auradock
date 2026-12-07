# 0.4.3: decisions

- **Started with the foundation only** (this commit): palette from the icon, `AuraDockUi` tokens, `UI_RULES.md` (with contrast ratios), the template inventory from code, and this log. Reason: the weekly usage limit was 95% used (5-hour window 51%), and applying the look to every screen, plus before/after screenshots and the template capture pass, needs far more than what was left. Resume from `PROGRESS.md`.
- **Frosted fill colour** is #26211D at 62%: a step lighter than the icon's #1C1A17, so a card reads against the #0E0D0C background; with the hairline it stays warm, not grey.
- **Hairline** uses the icon's peach (#F0D0B0, sampled from the symbol) at 16%, not white, so edges are warm.
- **Text tones** reuse the dock's day tones, as asked; they pass AA easily on the frosted fill (11.4 to 15.4).
- **Coral** is limited to one fill per screen (the primary action); toggles, selection and focus rings use it as a stroke or small fill.
- **Aura** is static on list screens and drifts only where nothing scrolls. It is off with "Remove animations", in red night mode and with battery saver on.
- **Template count** is 10, from the registry. The inventory found no hidden, legacy or debug templates.
- Not touched: the dock, any template, any screen (that is the next pass).
- **No blur pass:** the background layer is one smooth, still gradient, so blurring it changes nothing. API 26 to 30 still gets the more opaque fill.
- **The glow is a static radial gradient** of `AuraTint`, not the `AuraGlow` shader, on every screen (no drift on onboarding either).
- **`AuraDockColors` is unchanged** because the dock shares it; app screens point at `AuraDockUi`. Fields, tracks and dividers use `Hairline`, so no new colour was added.
- **Controls the dock also draws** (`QuietPill`, `AuraTextField`) switch on `LocalAppUi`.
- **Coral text removed:** "soon", badges, permission status and today's focus bar are cream.
- Done inline, not one subagent per screen group.
- **Minimal and Productivity removed** (owner). A phone that had either one picked opens on Bold. Their own code (the dimmed look, the Productivity layout, `ClockWidget`) went with them.

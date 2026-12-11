# Paper — E-Ink Reading System

A calm, distraction-free mobile reading system and optical-software platform designed to turn any smartphone into a low-eye-strain, low-energy paper reading & focus device.

---

## Project Structure

```text
Paper display/
├── README.md                              # Project overview & workspace guide
├── docs/
│   └── business_plan.md                   # Strategy, unit economics, GTM, and 30-day validation plan
├── design/
│   ├── paper_design_system.md             # Canonical visual design tokens, typography, and rules
│   ├── stitch_paper_e_ink_reader_app.zip  # Original Stitch export archive
│   ├── setup_wizard/code.html             # Onboarding & Paper Mode calibration flow
│   ├── library/code.html                  # Book & article library view
│   ├── reader/code.html                   # Core paginated paper reading view
│   ├── reader_menu/code.html              # In-reader typography, tone, and refresh menu
│   ├── paper_mode_settings/code.html      # Display tone, refresh cadence, and focus settings
│   └── paper_proof/code.html              # Battery & eye-comfort proof/telemetry screen
└── src/
    └── README.md                          # Application prototype source directory (upcoming MVP)
```

---

## Design Principles

Per [design/paper_design_system.md](./design/paper_design_system.md):
- **Palette:** Strictly warm-paper & ink (`#F4F0E6` Paper Cream, `#E5E2E1` Paper Grey, `#1A1A1A` Night Ink, `#5A5854` Muted Ink). Zero color accents.
- **Typography:** `Literata` for prose & headings, `PT Sans` for UI labels, `PT Mono` for tabular metrics.
- **Motion:** `0ms` instant state changes (e-ink stillness—no transitions, shadows, or gradients).

---

## Next Steps

1. Open `e:\AI-practiseWorkshop\Paper display` as its own workspace folder if you want to continue in an isolated project window.
2. Review [docs/business_plan.md](./docs/business_plan.md) and lock the **Phase 1 target platform** (PWA / Android / iOS).
3. Convert the Stitch HTML screens in `design/` into an interactive MVP inside `src/`.

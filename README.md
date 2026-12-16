# GlassCalc (Native Android)
[![Android CI](https://github.com/eslam-dev1/GlassCalc/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/eslam-dev1/GlassCalc/actions/workflows/android.yml)
[![Platform](https://img.shields.io/badge/Platform-Android%20(Kotlin%20%2B%20Compose)-3DDC84?logo=android&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Design-Material%203%20%2F%20Glass-0284C7)](#feature-highlights)
[![Android CI](https://github.com/actions/workflows/android.yml/badge.svg)](/.github/workflows/android.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-F59E0B.svg)](LICENSE)

A portfolio-grade native Android calculator built with **Kotlin**, **Jetpack Compose**, and **Material Design 3**, featuring a Bento/glassmorphic Obsidian Dark & Frosted Quartz Light theme, a safe recursive-descent `BigDecimal` parser, dedicated **Scientific**, **Graphing**, **Unit Converter**, and **Voice-to-Text** modes, and a collapsible **Pro Drawer**.

## Feature Highlights

- **Unit Converter Mode (`Conv`):** Comprehensive unit conversion supporting Length, Weight, Temperature, and Currency with live exchange rates (and robust offline fallback), unit quick-chips, swap button, and instant copy result.
- **Voice-to-Text Calculation Input:** Tap the microphone button in Basic, Scientific, or Graph mode to speak natural math expressions (e.g., *"twenty five times four"*, *"sine of 30 plus square root of 16"*, or *"two x squared minus one"*), powered by Android `SpeechRecognizer` with live partial transcripts and a natural-language math parser.
- **Real-Time Graphing Mode (`Graph`):** Interactive Jetpack Compose `Canvas` plotter supporting up to 3 color-coded functions (`f(x)`, `g(x)`, `h(x)`), adaptive grid & axis ticks, asymptote discontinuity handling, pinch-to-zoom & pan gestures, touch-trace crosshair inspector, and instant equation editing.
- **Scientific Calculator Mode (`Sci`):** Toggleable scientific keypad with `DEG`/`RAD` angle modes, `INV` mode (`sin`/`sin⁻¹`, `cos`/`cos⁻¹`, `tan`/`tan⁻¹`, `log`/`10ˣ`, `ln`/`eˣ`), right-associative exponents (`xʸ`), `x²`, `√`, `x!`, parentheses `( )`, and constants `π` & `e`.
- **Glassmorphic Material 3 Theme:** Multi-stop translucent glass surfaces, specular edge highlights, and GPU-blurred (`RenderEffect`) aurora backdrop in both Obsidian Dark & Frosted Quartz Light themes.
- **Safe Recursive-Descent Parser:** Full operator precedence (`^` > `×`/`÷` > `+`/`−`), unary sign toggle, exact decimal arithmetic (`0.1 + 0.2 = 0.3`), and graceful division-by-zero, domain error, and overflow handling.
- **Dual-Line Live Display:** Top line shows the formatted expression + live preview badge; bottom line displays the active value or error state with horizontal swipe-left-to-backspace.
- **Collapsible Pro Drawer (`Pro`):** Toggle for live programmer base conversions (`HEX`, `DEC`, `OCT`, `BIN` — tap any chip to copy), `1/x`, and one-click **Copy Result** / **Copy Query**.
- **Persistent History & JSON Export:** Saved locally via Jetpack DataStore Preferences. Tap any item to reload, delete individual entries, clear all with an **Undo** Snackbar, or export history as a formatted `.json` file via Android Storage Access Framework.
- **Adaptive Bento Layout:** Bottom-sheet history on phones and a side-by-side Supporting Pane on tablets and foldables.

## Keyboard Shortcuts

| Key | Action |
| :--- | :--- |
| `0` – `9`, `.` | Input digits and decimal point |
| `+`, `-`, `*`, `/` | Arithmetic operators |
| `(`, `)`, `^`, `!`, `%` | Parentheses, exponent, factorial, percentage |
| `S`, `O`, `T` | `sin(` / `cos(` / `tan(` (or inverse in `INV` mode) |
| `L`, `N`, `R` | `log(`, `ln(`, `sqrt(` |
| `I`, `E` | Constants `π` and `e` |
| `Enter` / `=` | Evaluate expression |
| `Backspace` | Delete last character / function token |
| `Delete` | Clear Entry (`CE`) |
| `Esc` / `C` | All Clear (`AC`) |
| `P` | Toggle Pro Drawer |

## Build & Test Locally

```bash
# Run unit tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```

## License

[MIT](LICENSE)

# APK QO‘RIQCHI — Design System Specification

## 1. Color Tokens

### Dark Mode (Primary — Tactical Security Cockpit)
| Token | Hex | Role |
|---|---|---|
| Background | `#0B1220` | Primary scaffold background |
| Surface | `#111C2E` | Cards, bottom bar, sheets |
| Surface Elevated | `#17243A` | Elevated telemetry tiles, chips |
| Primary | `#3B82F6` | Primary CTAs, active indicators |
| Primary Hover | `#2563EB` | Pressed/accent primary states |
| Info | `#0EA5E9` | Scanner laser, informational badges |
| Success | `#22C55E` | LOW risk / SAFE verdict |
| Warning | `#F59E0B` | MEDIUM / HIGH warning accents |
| Danger | `#EF4444` | CRITICAL / MALICIOUS alerts |
| Text Primary | `#F8FAFC` | Headings and primary values |
| Text Secondary | `#94A3B8` | Metadata and explanations |
| Border | `#26364D` | 1.dp hairline card strokes |

### Light Mode
| Token | Hex | Role |
|---|---|---|
| Background | `#F5F7FB` | Primary scaffold background |
| Surface | `#FFFFFF` | Cards and sheets |
| Surface Elevated | `#EEF2F8` | Secondary containers |
| Primary | `#2563EB` | Primary actions |
| Success | `#16A34A` | SAFE / LOW risk |
| Warning | `#D97706` | MEDIUM / HIGH warnings |
| Danger | `#DC2626` | CRITICAL / MALICIOUS |
| Text Primary | `#0F172A` | Primary ink |
| Text Secondary | `#64748B` | Supporting text |
| Border | `#E2E8F0` | Hairline dividers |

## 2. Risk Semantics (Color-Independent)
Every risk badge pairs **Icon + Text Label + Semantic Color**:
- **LOW / SAFE**: ShieldCheck icon + Green
- **MEDIUM**: WarningAmber icon + Amber
- **HIGH**: ReportProblem icon + Orange (`#F97316` / `#EA580C`)
- **CRITICAL / MALICIOUS**: GppBad icon + Red
- **UNKNOWN**: HelpOutline icon + Neutral Slate/Info

## 3. Typography & Spacing
- **UI Font**: `Inter` (`res/font/inter.ttf`)
- **Monospace Font**: `JetBrains Mono` (`res/font/jetbrains_mono.ttf`) for SHA-256, package IDs, and tabular telemetry numerals (`fontFeatureSettings = "tnum"`).
- **Spacing Scale**: `4.dp`, `8.dp`, `12.dp`, `16.dp`, `20.dp`, `24.dp`, `32.dp`.
- **Shape Radius**: Small `8.dp`, Medium `12.dp`, Large `18.dp`, Extra Large `24.dp`, Pill `999.dp`.
- **Touch Targets**: Minimum `48.dp` on all interactive buttons, rows, and chips.

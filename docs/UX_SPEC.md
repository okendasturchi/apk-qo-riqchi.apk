# APK QO‘RIQCHI — UX Specification & Navigation Map

## 1. Dashboard Design Directions Evaluated
1. **Minimalist List Cards**: Clean but lacks immediate threat posture clarity.
2. **Dense SOC Terminal**: Powerful for desktop analysts, overwhelming on mobile screens.
3. **Tactical Security Cockpit (Selected)**: Balanced hero radial Security Score card (0–100), `2x2` live telemetry grid, 4 quick actions, 4-pillar Security Health breakdown, recent scan feed, and prioritized recommendations.

## 2. Navigation Map
- **First Launch**: Language Selection (UZ/RU/EN) → 4-Page Onboarding → Permission Rationale → Dashboard
- **Primary Tabs (BottomNavigation / NavigationRail on Wide Screens)**:
  1. `Dashboard` (Score, Telemetry, Quick Actions, Health Matrix, Recent Scans, Recommendations)
  2. `Scanner` (Full Device Scan, APK Picker, Folder Tree Scan → APK Scan Report / Device Report)
  3. `Apps` (Installed Launcher Apps list + Search/Filter/Sort → App Details; Permission Analyzer tab)
  4. `History` (Room-persisted Scan History + Search/Filter + Report Inspection)
- **Top-Bar & Secondary Destinations**:
  - `Security Monitor` (New package notifications & activity log)
  - `Device Security` (OS, security patch, verified settings)
  - `Privacy Center` (Storage transparency, local-only policy, clear history/data)
  - `Settings` (Theme Dark/Light/System, Language UZ/RU/EN, Monitoring toggles, Threat DB status, About)

## 3. UI States Matrix
Every primary screen implements explicit **Default**, **Loading**, **Empty**, **Error**, **Offline-Ready**, and **Success** states with clear recovery actions and TalkBack `contentDescription` labels.

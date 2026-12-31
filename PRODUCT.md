# PRODUCT.md — 1Hora Connect

## Platform
Android native app, Kotlin + Jetpack Compose + Material 3. Not a web app and not an iOS app.

## Product
1Hora Connect is a companion app for the 1Hora AUT212 earbuds. Its purpose is to expose verified device state, observe HFP battery reports, estimate autonomy from real local samples, record explicit usage sessions, and provide a local Android audio equalizer where the platform effect is available.

## Audience
People using 1Hora AUT212 with Android phones. They need to understand connection and battery quickly without knowing Bluetooth protocol terminology. The initial physical validation target is Samsung Galaxy S24 FE / One UI.

## Product mode
Operate. The user enters to check status or perform a task, not to browse content.

## Technical truth and limits
- Battery reports were observed in HFP +IPHONEACCEV, with discrete raw values mapped by Android to 10% increments.
- HFP does not identify left versus right; the app must ask the user to select the session mode.
- No verified charging-case telemetry.
- No BLE/GATT service of the AUT212 has been verified in hardware captures yet. An optional read-only GATT inspector may connect only to the AUT212 already identified through HFP, at the user's request; it does not scan or write. No proprietary write protocol for EQ, ANC, gaming mode, gesture remapping, or OTA is verified.
- The Android equalizer is local to the phone audio session and must not be described as an earbud DSP control. Its included tonal presets are generic, not measured AUT212 AutoEQ curves; users may save local presets tied to the current Android band frequencies; optional headroom compensation is static pre-attenuation, not a dynamic limiter.
- Do not invent measurements, protocol support, or capabilities.
- Local data only; no cloud sync and no Internet permission.

## Quality constraints
- Premium, distinctive, calm, precise, tactile, and technically honest.
- Material 3 native Android structure and interaction.
- Dark and light themes, TalkBack, font scaling, 48dp targets, system Back, edge-to-edge insets, and reduced motion.
- Avoid generic gradients, neon, excessive cards, fake real-time effects, decorative glass, and infinite animation.
- Prefer performance and clarity over visual spectacle.

## Source of truth
Read DESIGN.md before changing UI. Follow both installed skills:
- .opencode/skills/apple-design/SKILL.md for design principles, foundations, and cross-platform critique; do not port iOS UI conventions.
- .opencode/skills/impeccable/SKILL.md and reference/android.md for native Android design workflow and audit.

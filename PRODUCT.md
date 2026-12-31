# PRODUCT.md — 1Hora Connect

## Platform
Android native app, Kotlin + Jetpack Compose + Material 3. Not a web app and not an iOS app.

## Product
1Hora Connect is a companion app for the 1Hora AUT212 earbuds. Its purpose is to expose verified device state, observe HFP battery reports, estimate autonomy from real local samples, record explicit usage sessions, provide a local Android audio equalizer where the platform effect is available, and offer an offline Mind Audio experience with selectable colored-noise generators.

## Audience
People using 1Hora AUT212 with Android phones. They need to understand connection and battery quickly without knowing Bluetooth protocol terminology. The initial physical validation target is Samsung Galaxy S24 FE / One UI.

## Product mode
Operate + intentional listening. The user can check device state and perform device tasks, or enter Mind Audio to select a mental activity and a sound spectrum for a timed listening session.

## Technical truth and limits
- Battery reports were observed in HFP +IPHONEACCEV, with discrete raw values mapped by Android to 10% increments.
- HFP does not identify left versus right; the app must ask the user to select the session mode.
- No verified charging-case telemetry.
- No BLE/GATT service of the AUT212 has been verified in hardware captures yet. An optional read-only GATT inspector may connect only to the AUT212 already identified through HFP, at the user's request; it does not scan or write. No proprietary write protocol for EQ, ANC, gaming mode, gesture remapping, or OTA is verified.
- The Android equalizer is local to the phone audio session and must not be described as an earbud DSP control. Its included tonal presets are generic, not measured AUT212 AutoEQ curves; users may save local presets tied to the current Android band frequencies; optional headroom compensation is static pre-attenuation, not a dynamic limiter.
- Mind Audio generates white, pink, brown, blue, violet, approximate grey and app-defined green noise locally. It stores a separate color preference for each objective and fades sleep sessions during their final minute. Its spectral profiles are not clinical treatments; evidence for ADHD attention is limited mainly to small white/pink noise effects in younger samples. The app does not apply 16 Hz modulation to noise because the relevant music-modulation study does not validate that transfer.
- The grey and green profiles are explicitly approximate / app-defined, not universal acoustic standards. The volume control is not an SPL meter. Actual field recordings are not yet bundled; the current player generates noise locally. Candidate CC0 recordings and the required ingestion workflow are documented in docs/MIND-AUDIO-ASSET-LIBRARY.md.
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

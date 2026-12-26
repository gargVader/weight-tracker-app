# Design a minimal, delightful weight-tracking app

Refine the existing **Weight Tracker** Android app designs rather than starting an unnecessary redesign. Preserve the established visual style and layout wherever suitable, applying the changes below consistently across the complete experience.

The app receives measurements from a CM3-HM body-composition scale. The experience should feel **sleek, calm, effortless, and thoughtfully crafted**. Prioritize simplicity over feature density. Design for an ordinary person who wants to step on their scale, see their weight, and move on—not someone interested in Bluetooth protocols or technical diagnostics.

Maintain an original visual identity, not a copy of another app.

## 1. Product context and boundaries

The app:
- Receives live weight and finalized measurements from a nearby scale.
- Stores measurements locally on the phone.
- Calculates body-composition estimates using a small personal profile.
- Optionally writes **only finalized weight** to Android Health Connect.
- Provides measurement history and individual measurement details.
- Requests the necessary Bluetooth-related runtime permission automatically on opening when needed, even before first-run profile setup.
- Starts scanning automatically when a saved profile and permission are ready, Bluetooth is enabled, and the app is foregrounded. No initial Start weighing tap is needed.

Important constraints:
- No account, subscription screen, advertisements, social features, or cloud sync.
- No ChocoZAP login or branding. This is an independent app.
- No reading health records from Health Connect.
- No background scale scanning: scan only while the app is foregrounded.
- Offer **Stop scanning** while searching. After the user stops, show **Start weighing** to let them resume.
- A user's Stop choice persists throughout the current session, including tab switches, rotation, and background/foreground transitions. A fresh launch may start scanning automatically again when ready. Returning to the foreground may resume scanning only if the user has not stopped it and all prerequisites are ready.
- Sometimes only weight is available. That is still a successful measurement.
- Support metric units: kilograms and centimeters.
- Do not invent goals, reminders, workouts, nutrition tracking, or health scores.
- Do not introduce pairing flows or device lists.

**Guiding principle: one clear purpose, one obvious next action.**

## 2. Visual direction

Use:
- Generous whitespace and strong alignment.
- Warm off-white backgrounds, near-black typography, and one restrained accent—preferably deep teal or emerald.
- A matching dark theme with soft charcoal surfaces rather than pure black everywhere.
- Clean, highly legible sans-serif typography.
- Large, beautiful weight numerals with tabular digits so changing values do not jump horizontally.
- Subtle rounded surfaces and comfortable touch targets.
- Simple outlined icons rather than letters, decorative illustrations, or excessive iconography.
- Minimal borders and shadows.

Avoid:
- A dashboard full of cards.
- Gradients everywhere, glassmorphism, neon colors, heavy shadows, and decorative graphs.
- Repeated explanatory paragraphs.
- Large technical status banners.
- Red/green judgments about whether someone’s weight or body composition is “good” or “bad.”

The app should feel premium because of its proportions, typography, transitions, and interaction quality—not visual complexity.

## 3. Navigation

Use three bottom destinations:

1. **Weigh**
2. **History**
3. **Settings**

Profile editing is accessible from Settings. Measurement details open from History.

Keep navigation familiar, compact, and accessible. Preserve each tab’s state when switching between tabs, including the user's decision to stop scanning. Do not introduce a floating action button unless it genuinely simplifies the experience.

## 4. First-run profile setup

Use one short, welcoming screen—not an onboarding carousel.

On opening, request the necessary native Bluetooth-related runtime access if needed, even before the profile is saved. The profile screen must remain usable if access is denied. Once the profile is saved and all scanning prerequisites are ready, scanning begins automatically while foregrounded.

Suggested heading:

**“A little about you”**

Collect:
- Height in centimeters.
- Birth year.
- Optional birth month.
- Sex selection used for body-composition estimates.

Do not request an exact birth day, email address, username, or medical questionnaire.

Use a single primary action:

**“Save and continue”**

Include one quiet reassurance:

**“Your information stays on this phone.”**

Keep explanations behind a small information affordance where necessary. Use clear inline validation, appropriate numeric keyboards, and a simple month picker.

The same form should support editing later, with Save and Cancel actions. Unsaved input should survive screen rotation.

## 5. Weigh screen: the signature experience

Make weight the unmistakable focal point. Clearly distinguish searching, a live reading, waiting for the reading to settle, and a final saved result through short, nontechnical language.

### Ready or stopped

Show the most recent saved weight, if available, with a small measurement date. Scanning starts automatically when the saved profile, permission, and Bluetooth are ready and the app is foregrounded.

After the user has stopped scanning, show one prominent action:

**“Start weighing”**

For a first-time user with no measurements, use a simple empty state and a brief instruction—not a tutorial.

### Searching

While scanning, show:

**“Step onto your scale”**

Offer a clearly accessible **“Stop scanning”** action. Stopping persists across tabs, rotation, and background/foreground transitions for the current session; **Start weighing** resumes scanning when prerequisites are ready. A fresh launch returns to automatic scanning when ready.

Behind the weigh/status region, show 2–3 subdued concentric soft rings with low contrast and opacity, moving at a slow cadence. Keep the effect dark-mode-friendly and subtle, without changing the layout or obstructing readability. It appears only while searching and gently fades when stopped, backgrounded, or transitioning into live weighing or a result. Use a static equivalent for reduced motion.

Do not show “BLE,” “scanning advertisements,” “manufacturer data,” or connection logs.

### Live weight

Display the changing weight prominently.

Use smooth, restrained transitions without making the value difficult to read. The displayed number must remain accurate; do not show invented intermediate values. The searching ripple fades away rather than continuing as a distracting animation while measuring.

### Settling

When a stable weight arrives, show:

**“Hold still for a moment”**

Keep the weight visible while the app briefly waits for additional measurements.

Do not explain impedance or display an artificial percentage-complete indicator.

### Saved

Once the measurement has been saved locally:
- Show a small confirmation animation.
- Display **“Saved”**.
- Trigger one gentle confirmation haptic.
- Optionally reveal one or two secondary estimates, such as BMI and body fat, when available.

A missing body-composition estimate must not look like an error. Weight-only results are valid and useful.

Health Connect export should not block or dominate this success moment. A locally saved measurement remains successful even when health access is unavailable.

### Permission and failure states

Use short, actionable language:
- “Allow access to find your scale.”
- “Turn on Bluetooth to continue.”
- “We couldn’t start. Try again.”

Use actual Android permission dialogs, not custom imitations. Automatically request the necessary runtime permission on opening when needed: Nearby devices on Android 12 and later, or location permission on earlier Android versions. Keep the rest of the UI usable if permission is denied, with a clear retry or settings path; do not repeatedly prompt. When Bluetooth is off, offer a clear way to turn it on.

On older Android versions, provide the necessary location-permission explanation without suggesting that the app tracks the user’s location.

Keep Health Connect authorization separate in Settings. Do not promise that a scale has been found before an actual reading arrives.

## 6. History

Design a quiet, readable history screen.

Use:
- A chronological list grouped by day or another simple date treatment.
- Weight as the primary information.
- A small time label.
- An optional secondary estimate only when useful.

A compact weight-trend line may appear when there are enough saved measurements. Keep it secondary to the actual records. Do not add elaborate dashboards, goal lines, health grades, or invented progress percentages.

Selecting a record opens its details.

For an empty history, use a friendly sentence and a clear route back to weighing. Avoid oversized illustrations or promotional copy.

## 7. Measurement details

Show:
- Weight prominently.
- Measurement date and time.
- Available body-composition estimates in a restrained layout.

Prioritize:
- Body fat.
- Muscle.
- Water.
- BMI.

Keep additional estimates behind **“More estimates”** if necessary. Do not expose raw impedance or protocol information in the normal experience.

Avoid presenting an algorithm’s calculated target weight as a personal goal or recommendation.

For unavailable estimates:
- Never display zero as a substitute.
- Prefer omission or a quiet “Not available.”
- Do not imply that the weight measurement failed.

Include a brief, discoverable note:

**“Body-composition values are estimates, not medical measurements.”**

Do not repeat this warning prominently on every screen.

## 8. Settings

Keep Settings short:

### Profile
A simple **“Edit profile”** row.

### Health Connect
A compact card with these states:
- Not connected: **“Connect Health Connect.”**
- Connected: **“Connected · Weight only.”**
- Unavailable: **“Not available on this phone.”**
- Pending exports: a quiet status with **“Try again”** when appropriate.

Explain the permission in one sentence:

**“Save your weight to Health Connect.”**

Do not expose an “outbox,” technical export statuses, or background-worker terminology.

Do not create a sync toggle that implies functionality the app does not have. Authorization and management should use Android’s native health-access experience and remain separate from Bluetooth-related permission.

### Privacy and estimates
Provide brief information through a small sheet or secondary view. Keep the main Settings screen uncluttered.

## 9. Motion design

Animations should make state changes understandable and satisfying.

Suggested behavior:
- Button feedback: approximately 100–150 ms.
- Screen and sheet transitions: approximately 180–250 ms.
- Measurement confirmation: a brief checkmark or gentle settling transition.
- Searching: 2–3 slow, low-contrast, low-opacity concentric soft rings behind the weigh/status region. Gently fade them out on Stop, backgrounding, or transition to live weighing or a result; do not continue a distracting ripple while measuring.
- New history entry: a subtle fade or position transition.

Avoid:
- Confetti.
- Bouncing every element.
- Large or distracting animated backgrounds; the subdued searching ripple is the sole exception.
- Endless spinners without meaningful context.
- Artificial progress bars.
- Animations that delay interaction.

Animations must be interruptible and must not replay a measurement-success celebration when reopening a screen or rotating the phone.

Respect reduced-motion preferences. Provide equivalent static states, including a static searching treatment.

## 10. Haptics

Use haptics selectively, not on every interaction.

Good moments:
- An explicit tap on **Start weighing**: light tactile feedback.
- Saving a finalized measurement locally: one confirmation haptic.
- A meaningful picker selection: subtle selection feedback.
- Form validation failure: an optional gentle warning.

Do not vibrate:
- For automatic scanning startup or foreground resume.
- Repeatedly for the searching ripples.
- For every changing weight value.
- For incoming scale broadcasts.
- On every animation frame.
- Repeatedly while waiting.
- Again when the same measurement later exports to Health Connect.

Respect system haptic settings and devices without suitable hardware. Haptics should enhance feedback, never be the only way to communicate something.

## 11. Accessibility and language

- Maintain readable contrast and support larger text.
- Use touch targets of at least 48 dp.
- Provide accessible labels for icons and changing measurement states.
- Do not announce every live-weight update to screen readers; prioritize meaningful transitions and the finalized result.
- Never rely solely on color, animation, or vibration.
- Use short, warm, nonjudgmental language.
- Avoid guilt, streak pressure, comparisons, and medical claims.

## 12. Deliverables

Provide:
1. High-fidelity designs for all main screens and their important states, refining the existing designs rather than needlessly redesigning them.
2. Light and dark themes.
3. A connected prototype covering permission and setup → automatic searching → weighing → saved result → history → details, including Stop scanning and manual restart.
4. Permission, unavailable-service, empty, and weight-only states.
5. A small reusable component library and design tokens.
6. A motion-and-haptics specification listing triggers, durations, semantic feedback types, and reduced-motion alternatives.

Keep the designs practical to implement with Compose Multiplatform and native Android interactions.

**Final quality test:** A nontechnical person should understand how to take their first measurement within a few seconds. Remove any element that does not help them act, understand their result, or feel confident that it was saved.

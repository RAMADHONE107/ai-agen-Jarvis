# JARVIS — Permissioned Control Architecture

Status: agreed architecture direction; implementation is incremental.
Distribution: private Android APK installed by sideload.
Development: Acode on the target Android phone, Kotlin, GitHub Actions.
AI providers: Hermes as the current primary connection; OpenCode remains an optional secondary tool/backend.

## Product contract

JARVIS may control only applications the owner explicitly adds to its allowlist. The owner chooses which action categories are granted per application. High-impact actions always require a fresh, visible confirmation, even if the application is allowlisted.

The owner must always be able to pause or stop control. JARVIS must show what it plans to do, what it actually did, and whether the result was verified.

## Runtime architecture

1. **Input layer** — text first; voice input/output added after action safety is in place.
2. **AI planner** — Hermes/OpenCode converts natural language into a proposed sequence of typed actions. The model cannot call Android APIs directly.
3. **Action schema** — each proposed step is normalized to a finite action type, target package, target UI description, and human-readable summary. Unknown action types are rejected.
4. **Permission engine** — checks the app allowlist, per-app action grants, risk class, and fresh approval requirements.
5. **Approval UI** — displays the exact target app and action summary. High-impact actions require one-time confirmation and cannot be pre-approved permanently.
6. **Execution engine** — uses Android intents first; Accessibility node actions next; gestures only as a controlled fallback.
7. **Observation and verification** — checks the expected screen or UI state after each step. A failed verification stops the remaining plan.
8. **Audit log** — records timestamp, target app, action category, approval outcome, execution result, and verification state. Avoid storing message contents, passwords, OTPs, or unrelated screen text.
9. **Emergency stop** — immediately prevents new actions and cancels queued work.

## Risk policy

| Category | Default behavior |
| --- | --- |
| Open an allowlisted app | Allow |
| Tap or scroll in an allowlisted app | Require a per-app action grant or one-time approval |
| Enter text | Require a per-app action grant or one-time approval |
| Send message, publish, delete, payment | Always require fresh approval |
| Change device settings | Always require fresh approval |
| Read passwords/OTPs, bypass security, record call audio, hide/disable STOP | Deny |

An app allowlist is not blanket permission to perform every action in that app. A WhatsApp allowlist entry, for example, permits opening WhatsApp but does not itself authorize sending a message.

## Android control strategy

- Prefer explicit Android intents and supported app APIs over screen automation.
- Use AccessibilityService only after the owner manually enables the service in Android Settings and sees a clear in-app explanation.
- Limit observed UI data to the active task and the minimum needed to identify controls and verify results.
- Use node IDs/text and semantic labels before coordinate gestures.
- Never bypass biometric prompts, PINs, CAPTCHA, secure windows, permission dialogs, or app security boundaries.
- If the app does not expose a usable accessibility tree, stop and ask the owner to take over rather than guessing coordinates.

Android's AccessibilityService supports inspecting accessible UI and dispatching gestures, but it is a powerful permission and must be enabled deliberately by the device owner. See the official [Android service guide](https://developer.android.com/guide/topics/ui/accessibility/service).

## Provider and network design

- Keep Hermes as the current chat/model endpoint.
- Keep OpenCode optional; do not let it bypass the same action schema and permission engine.
- Store provider secrets in Android Keystore-backed storage, never in source code, logs, Notion, or Git.
- Prefer loopback connections for on-device services. Do not expose local AI servers to the public internet.
- Add explicit connection health checks and timeouts; do not silently retry actions with external side effects.

## Implementation milestones

### M0 — Existing foundation
- [x] Kotlin Android app and dark dashboard.
- [x] Hermes chat client and encrypted API key storage.
- [x] Local allowlisted app launcher.
- [x] Accessibility service registered but not yet performing UI actions.
- [x] GitHub Actions debug APK workflow; latest known run #13 succeeded.

### M1 — Permission policy core
- [x] Define finite action types and risk categories.
- [x] Implement pure Kotlin policy evaluation.
- [x] Add unit tests for allowlist, per-app grants, fresh approval, and blocked actions.
- [ ] Persist owner-managed app allowlist and per-app grants.
- [ ] Add approval sheet and emergency STOP control.
- [ ] Add action/audit log.

### M2 — Controlled execution
- [ ] Add typed action queue and cancellation.
- [ ] Implement app launch and one Accessibility node action at a time.
- [ ] Add post-action verification and fail-closed behavior.
- [ ] Test on the owner's device with non-sensitive demo screens first.

### M3 — Voice and task planning
- [ ] Add push-to-talk and speech output.
- [ ] Add planner output validation and multi-step plan preview.
- [ ] Require approval before any high-impact action.
- [ ] Add configurable provider selection without changing the policy engine.

## Explicitly out of scope

- Hidden surveillance or remote call recording.
- Capturing passwords, OTPs, or private data unrelated to the active task.
- Bypassing security controls or manipulating permission prompts.
- Sending, publishing, purchasing, deleting, or changing settings without fresh approval.
- Claiming compatibility with every third-party app; app UI and accessibility support vary.

## Verification checklist

- [ ] Unit tests pass in GitHub Actions.
- [ ] APK builds successfully.
- [ ] Owner installs the APK and manually enables Accessibility only after reviewing the disclosure.
- [ ] An app not in the allowlist cannot be opened or controlled by the action engine.
- [ ] High-impact actions always show a fresh confirmation.
- [ ] STOP prevents subsequent queued actions.
- [ ] A failed UI verification halts the task.
- [ ] No API key or sensitive screen content appears in logs or repository history.

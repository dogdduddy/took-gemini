# Took

Took is a quick-capture to-do app for Android. You type, say, or share one line, such as `groceries tomorrow after work`, and Took turns it into a scheduled task with a reminder that keeps nudging you until it is done. Notes with no time go to a "Later" list.

This branch is the entry for [#BuildHybridAI 2026](https://firebasehybridaihackathon.devpost.com/). It adds hybrid inference with **Firebase AI Logic**: Gemini Nano on the device when the phone has it, Gemini in the cloud when it does not, and the original rule-based parser when neither is reachable.

## Why hybrid fits this app

Took has to feel instant and it handles private text: what you plan to do, where, and with whom. That gives each tier a clear job.

| Tier | When it runs | What it is good for |
| --- | --- | --- |
| Gemini Nano, on device | The phone has an on-device model | Private, free, works offline. The note never leaves the phone |
| Gemini, in the cloud | No on-device model, or the input is audio or an image | Same result on any phone. Handles voice and screenshots |
| Rule-based parser (`took-parser`) | Offline with no on-device model, AI turned off, or the model is slow | Instant. Always available |

The preview under the input box shows which one produced the result ("Gemini Nano · interpreted on device" or "Gemini").

## How it works

The model never computes a date. It only rewrites the note into two fields: a title, and a time phrase in a small fixed grammar that the existing parser already understands. The parser, running on the device, does the date arithmetic.

| Note | Model output | Computed on the device |
| --- | --- | --- |
| `tmrw 3pm dentist` | title `dentist`, time `내일 오후 3시` | Tomorrow 15:00 |
| `내일 퇴근하고 나서 장보기` | title `장보기`, time `내일 퇴근하고` | Tomorrow at the work-end time set in Settings |
| `send the report before the standup` | title `send the report`, time `standup 전에` | 30 minutes before the "standup" event in the device calendar |

Because of this split:

- **The prompt contains no personal context.** It has no current time, no calendar events, and no daily-routine settings. Calendar lookups and routine times are resolved on the device, so even when a note is sent to the cloud, the calendar is not.
- **Dates are deterministic.** The same time phrase always produces the same time, and that logic is covered by unit tests.
- **English works without a second parser.** The rule-based parser is Korean-only; the model maps English notes onto the same grammar.

### Three ways to capture

- **Text.** While you type, the rule-based parser fills the preview at once. When you pause, Firebase AI Logic interprets the note (`PREFER_ON_DEVICE`) and replaces the preview. Sending uses what you saw.
- **Voice.** A "Speak" button in the persistent quick-capture notification, and a microphone button in the app, open a small card over whatever you are doing. The recording goes to cloud Gemini, which transcribes and interprets it in one call. On-device models do not accept audio, so voice is always cloud.
- **Share.** Share a screenshot (a chat message, an invitation, a booking confirmation) or a piece of text to Took from any app. Images are read by cloud Gemini; text takes the same hybrid path as typing.

## Where Firebase AI Logic is used

| File | What it does |
| --- | --- |
| [`data/ai/FirebaseScheduleInterpreter.kt`](app/src/main/java/com/dd/took/data/ai/FirebaseScheduleInterpreter.kt) | Creates the hybrid `GenerativeModel`, picks the on-device model category (Nano 4 Fast, then Nano 4, then the stable model), downloads and warms up the model, and calls `generateObject()` for text, audio and images |
| [`data/ai/ScheduleIntent.kt`](app/src/main/java/com/dd/took/data/ai/ScheduleIntent.kt) | `@Generable` schema shared by on-device and cloud inference |
| [`data/ai/SchedulePrompt.kt`](app/src/main/java/com/dd/took/data/ai/SchedulePrompt.kt) | The prompt and the time-phrase grammar |
| [`domain/ai/AiScheduleResolver.kt`](app/src/main/java/com/dd/took/domain/ai/AiScheduleResolver.kt) | Turns the model output into a scheduled task with the on-device parser |
| [`domain/usecase/CaptureTaskUseCase.kt`](app/src/main/java/com/dd/took/domain/usecase/CaptureTaskUseCase.kt) | Chooses between the AI result and the rule-based result, with timeouts |
| [`debug/.../AppCheckInstaller.kt`](app/src/debug/java/com/dd/took/ai/AppCheckInstaller.kt) | Installs the App Check debug provider |

Other Firebase products in the app: App Check (required by AI Logic), Cloud Firestore and Analytics (both existed before the hackathon and are opt-in).

## Run it

Requirements: Android Studio with JDK 17, Android SDK 36, and a phone or emulator on Android 8.0 (API 26) or later. On-device inference needs a phone supported by the ML Kit Prompt API; every other phone uses the cloud path.

1. Create a Firebase project and add an Android app with the package name `com.dd.took.dev`.
2. In the Firebase console, open **AI Services > AI Logic**, click **Get started**, and choose the **Gemini Developer API**. This also enforces App Check for AI Logic.
3. Download `google-services.json` and put it in `app/`. The file is git-ignored.
4. Build and install the debug variant:

   ```bash
   ./gradlew :app:installDebug
   ```

5. Open the app once, then go to **Settings > AI interpretation > App Check debug token** and tap it to copy the token. In the Firebase console, open **App Check > Apps**, open the overflow menu for the app, choose **Manage debug tokens**, and add the token. Cloud calls are rejected until the token is registered.
   To hand a test build to other people, set one token for every install instead: add `appCheckDebugToken=<a UUID>` to `local.properties` (or set `TOOK_APP_CHECK_DEBUG_TOKEN`), build, and register that token once. Keep the token out of the repository.
6. Restart the app. **Settings > AI interpretation > On-device AI** shows the on-device model the phone is using, or that the phone has none.

The app follows the device language: Korean on Korean devices, English otherwise.

Run the unit tests with:

```bash
./gradlew :app:testDebugUnitTest
```

## What existed before the hackathon

Took was already published on Google Play before the submission period (November 11, 2026). The existing app provides everything the AI features sit on: the capture screen with a live preview, persistent reminders, the "Later" list, the night review, the widget, the quick-capture notification, Google Calendar sync, and the Korean rule-based parser.

The parser is a separate library by the same author, [`took-parser`](https://github.com/dogdduddy/took-parser), pulled in through JitPack. It also existed before the hackathon and was not changed for it.

Built during the submission period, all on this branch:

- Firebase AI Logic hybrid inference for text notes, with on-device model selection, download and warm-up
- The "model rewrites, parser computes" design, including fixes for phrases the parser alone gets wrong (`내일 퇴근 후`, `3일 뒤`, `1시간 30분 뒤`)
- Voice capture from the notification and from the app
- Share-to-Took for screenshots and text
- AI status and a cloud on/off switch in Settings, and the source label in the preview
- English UI and English input
- The Kotlin, KSP, AGP, Hilt and Room upgrades needed by the Firebase AI Logic SDK

The seven commits dated November 20, 2026 are earlier maintenance work (privacy and alarm fixes) and are not part of the hackathon features.

## Privacy note for this build

This is a hackathon build, distributed separately from the Play Store version. With "Use cloud AI" on, which is the default here, notes typed on phones without an on-device model, voice recordings and shared images are sent to Google's Gemini API through Firebase AI Logic. Calendar events and daily-routine settings are never sent. The published privacy policy in `docs/` describes the Play Store version and has not been updated for these features.

## License

[Apache License 2.0](LICENSE)

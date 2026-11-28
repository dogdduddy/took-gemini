# Took

Took is a quick-capture to-do app for Android. You type, say, or share one line, such as `groceries tomorrow after work`, and Took turns it into a scheduled task with a reminder that keeps nudging you until it is done. Notes with no time go to a "Later" list.

This repository is the entry for [#BuildHybridAI 2026](https://firebasehybridaihackathon.devpost.com/). It holds the Took Android app with hybrid inference built on **Firebase AI Logic**: Gemini Nano on the device, Gemini in the cloud, and a rule-based parser underneath both.

## The idea in one paragraph

The model never computes a date. It rewrites a note into a title and a time phrase in a small fixed grammar, and a parser on the device turns that phrase into a time. The same parser also checks the model's answer. Gemini Nano answers first; the note goes to the cloud only when the phone has no on-device model, or when the parser says the on-device answer is wrong.

## Three tiers

| Tier | When it runs | What it gives |
| --- | --- | --- |
| Gemini Nano, on device | The phone has an on-device model and the app is in the foreground | Private, free, works offline. The note never leaves the phone |
| Gemini, in the cloud | No on-device model, the on-device answer failed the check, or the input is audio or an image | The same result on any phone. Handles voice and screenshots |
| Rule-based parser (`took-parser`) | No model reachable, cloud AI turned off, or the model is slow | Instant and always available |

The preview under the input box shows which one produced the result: "Gemini Nano · interpreted on device", "Gemini", or "Gemini Nano → Gemini" when the on-device answer was replaced by the cloud.

## How a note becomes a reminder

| Note | Model output | Computed on the device |
| --- | --- | --- |
| `tmrw 3pm dentist` | title `dentist`, time `내일 오후 3시` | Tomorrow 15:00 |
| `내일 퇴근하고 나서 장보기` | title `장보기`, time `내일 퇴근하고` | Tomorrow at the work-end time set in Settings |
| `send the report before the standup` | title `send the report`, time `standup 전에` | 30 minutes before the "standup" event in the device calendar |

What follows from this split:

- **The prompt carries no personal context.** It has no current time, no calendar events and no daily-routine settings. Those are resolved on the device, so even when a note goes to the cloud, the calendar does not.
- **Dates are deterministic.** The same time phrase always gives the same time, and that logic is covered by unit tests.
- **The on-device answer is verified, not trusted.** The SDK's `PREFER_ON_DEVICE` falls back to the cloud only when there is no on-device model. Took also falls back when the on-device model is wrong: the parser rejects a time phrase outside the grammar, or one that drops a time hint the rule-based parser found in the note.
- **English works without a second parser.** The rule-based parser is Korean-only; the model maps English notes onto the same grammar.

## What you can do with it

- **Type.** The rule-based parser fills the preview at once. When you pause, Firebase AI Logic interprets the note and replaces the preview. Sending uses what you saw.
- **Speak.** A "Speak" button in the persistent quick-capture notification, and a microphone button in the app, open a small card over whatever you are doing. The recording goes to cloud Gemini, which transcribes and interprets it in one call. On-device models do not accept audio, so voice is always cloud.
- **Share.** Share a screenshot (a chat message, an invitation, a booking confirmation) or a piece of text to Took from any app. Images are read by cloud Gemini; text takes the same hybrid path as typing.
- **Dump several things at once.** One note, recording or screenshot can hold several tasks. Took splits it into up to eight, shows the list in the preview, and lets you put it back as one.
- **Get a time suggested for "Later" items.** Shortly before the night review, Took asks the model when each "Later" item would fit, using how similar past tasks went: when they were finished and how often they were snoozed. The similar tasks are picked on the device and only those lines are sent. Each suggestion can be accepted or declined, and a declined one is not offered again.

## Where Firebase AI Logic is used

| File | What it does |
| --- | --- |
| [`data/ai/FirebaseScheduleInterpreter.kt`](app/src/main/java/com/dd/took/data/ai/FirebaseScheduleInterpreter.kt) | Creates the `GenerativeModel` instances, picks the on-device model category (Nano 4 Fast, then Nano 4, then the stable model), downloads and warms up the model, and calls `generateObject()` for text, audio and images |
| [`data/ai/ScheduleIntent.kt`](app/src/main/java/com/dd/took/data/ai/ScheduleIntent.kt) | `@Generable` schema shared by on-device and cloud inference |
| [`data/ai/SchedulePrompt.kt`](app/src/main/java/com/dd/took/data/ai/SchedulePrompt.kt) | The prompt and the time-phrase grammar |
| [`domain/ai/AiCapturePipeline.kt`](app/src/main/java/com/dd/took/domain/ai/AiCapturePipeline.kt) | Runs one interpretation: on-device first, parser check, cloud retry when the check fails |
| [`domain/ai/AiScheduleResolver.kt`](app/src/main/java/com/dd/took/domain/ai/AiScheduleResolver.kt) | Turns the model output into scheduled tasks with the on-device parser, and judges whether the output is usable |
| [`domain/usecase/CaptureTaskUseCase.kt`](app/src/main/java/com/dd/took/domain/usecase/CaptureTaskUseCase.kt) | Chooses between the AI result and the rule-based result, with timeouts |
| [`data/ai/LaterPlanPrompt.kt`](app/src/main/java/com/dd/took/data/ai/LaterPlanPrompt.kt) | The prompt for "Later" suggestions |
| [`debug/.../AppCheckInstaller.kt`](app/src/debug/java/com/dd/took/ai/AppCheckInstaller.kt) | Installs the App Check debug provider |

Other Firebase products in the app: App Check (required by AI Logic), and Cloud Firestore and Analytics, which the app already used.

## Run it

Requirements: Android Studio with JDK 17 or later, Android SDK 36, and a phone or emulator on Android 8.0 (API 26) or later. On-device inference needs a phone supported by the ML Kit Prompt API; every other phone uses the cloud path.

1. Create a Firebase project and add an Android app with the package name `com.dd.took.dev`.
2. In the Firebase console, open **AI Services > AI Logic**, click **Get started**, and choose the **Gemini Developer API**. This also enforces App Check for AI Logic.
3. Download `google-services.json` and put it in `app/`. The file is git-ignored.
4. Build and install the debug variant:

   ```bash
   ./gradlew :app:installDebug
   ```

5. Open the app once. The App Check debug provider prints this install's debug token to Logcat (filter by `DebugAppCheckProvider`). In the Firebase console, open **App Check > Apps**, open the overflow menu for the app, choose **Manage debug tokens**, and add the token. Cloud calls are rejected until the token is registered.
   To hand a test build to other people, set one token for every install instead: add `appCheckDebugToken=<a UUID>` to `local.properties` (or set `TOOK_APP_CHECK_DEBUG_TOKEN`), build, and register that token once. Keep the token out of the repository.
6. Restart the app. **Settings > AI interpretation > On-device AI** shows the on-device model the phone is using, or that the phone has none.

The app follows the device language: Korean on Korean devices, English otherwise.

Run the unit tests with:

```bash
./gradlew :app:testDebugUnitTest
```

## What existed before the hackathon

Took was published on Google Play before the submission period began on November 11, 2026. The published app already had the capture screen with a live preview, persistent reminders, the "Later" list, the night review, the widget, the quick-capture notification, Google Calendar sync, and the Korean rule-based parser.

The parser is a separate library by the same author, [`took-parser`](https://github.com/dogdduddy/took-parser), pulled in through JitPack. It also predates the hackathon and was not changed for it.

Built during the submission period:

- Firebase AI Logic hybrid inference for text notes, with on-device model selection, download and warm-up
- The "model rewrites, parser computes" design, and the parser-based check that sends a note to the cloud only when the on-device answer is wrong
- Splitting one note, recording or screenshot into several tasks
- Voice capture from the notification and from the app
- Share-to-Took for screenshots and text
- Time suggestions for "Later" items
- AI status and a cloud on/off switch in Settings, and the source label in the preview
- English UI and English input
- The Kotlin, KSP, AGP, Hilt and Room upgrades needed by the Firebase AI Logic SDK

The seven commits dated November 20, 2026 are maintenance work on the published app (privacy and alarm fixes) and are not part of the hackathon features.

## About this repository's history

The commits were imported from the author's private development repository so that the work done before and during the submission period stays visible. Commit dates and messages are unchanged. Three things were taken out on the way: build outputs and IDE files that early commits had included by mistake, an old release-signing password that is no longer in use, and the payment links of the Play Store app's donation screen. The donation screen itself is not part of this repository.

## Privacy note for this build

This is a hackathon build, distributed separately from the Play Store version. With "Use cloud AI" on, which is the default here, the following are sent to Google's Gemini API through Firebase AI Logic: notes typed on phones without an on-device model, notes whose on-device answer failed the check, voice recordings, shared images, and the titles of "Later" items and of similar past tasks used for suggestions. Calendar events and daily-routine settings are never sent. The privacy policy in `docs/` describes the Play Store version and has not been updated for these features.

## License

[Apache License 2.0](LICENSE)

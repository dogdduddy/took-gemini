# #BuildHybridAI 2026 submission draft

Draft text for the Devpost form. Items marked **TODO** need a value or a decision before submitting. Deadline: November 30, 2026, 2:00 PM PT (December 1, 07:00 KST).

## Project name

Took: one line in, a reminder out

## Tagline

Type, say, or share one line. Gemini Nano on your phone turns it into a reminder, and Gemini in the cloud covers the phones and inputs Nano can't.

## Platform

Android

## What it does

Took is a quick-capture to-do app. You throw one line at it, such as "groceries tomorrow after work", and it becomes a scheduled task with a reminder that keeps nudging you until you mark it done. Lines with no time go to a "Later" list.

For this hackathon we added three ways to capture, all through Firebase AI Logic:

- **Text.** As you type, the preview fills in at once from a rule-based parser. When you pause, the note is interpreted by Gemini Nano on the device if the phone has it, or by Gemini in the cloud if it does not. The preview shows which one answered.
- **Voice.** A "Speak" button sits in the persistent notification and in the app. It opens a small card over whatever you are doing, records up to 30 seconds, and registers the task.
- **Share.** Share a screenshot of a chat, an invitation or a booking confirmation to Took and it finds the event and schedules it.

## The problem

Capture has to be faster than forgetting. The existing app does this with a Korean rule-based parser, which has two limits.

It reads one grammar in one language. A note such as "tmrw 3pm dentist" gets no time, and some everyday Korean phrases, such as a day stacked on a routine ("내일 퇴근 후 장보기"), are read wrong.

And it can only read a time the user wrote. In the published app's opt-in logs from June 3 to November 11, 2026, 225 of 569 notes, about 40%, got no time and went to "Later". A keyword check found a time word in only 4 of those 225: people wrote down what to do, not when. That is what the time suggestions for "Later" items are for.

A cloud LLM alone would fix the language problem but it sends every private note off the phone, costs money per note, and stops working in the subway. That is the gap hybrid inference fills.

## How we used Firebase AI Logic

**One model instance, two places to run.** Text notes go through a `GenerativeModel` created with `OnDeviceConfig(mode = PREFER_ON_DEVICE)`. On a phone with Gemini Nano the note is interpreted on the device and never leaves it. On other phones the same call falls back to cloud Gemini. The response's `inferenceSource` drives the label in the preview, so the user can see where their note was read.

**Structured output on both sides.** We call `generateObject()` with a `@Generable` Kotlin data class, so Nano and cloud Gemini return the same typed object from the same schema.

**The model rewrites; the device computes.** We do not ask the model for a date. It returns a title and a time phrase in a small fixed grammar, and the existing parser on the device turns that phrase into a time, using the user's daily-routine settings and device calendar. Three things follow:

- The prompt carries no personal context: no current time, no calendar, no routine. Even on the cloud path, the calendar stays on the phone.
- Dates are deterministic and unit-tested instead of being left to a small model's arithmetic.
- English input works through the same grammar, without writing a second parser.

**The on-device answer is checked, not trusted.** `PREFER_ON_DEVICE` falls back to the cloud only when the phone has no on-device model. We added a second trigger: the parser on the device validates what Nano returned, and the note goes to cloud Gemini only when that check fails. The preview then reads "Gemini Nano → Gemini".

**A division of labour that the platform dictates.** On-device models take text and a single image but not audio. So text is Nano's job, and voice goes to cloud Gemini, which transcribes and interprets the recording in one call. Screenshots also go to the cloud in this build.

**Three tiers, not two.** If there is no on-device model and no network, or the model is slow, the rule-based parser's result is used. Capture never blocks on AI: with a parsed result in hand the app waits at most 1.5 seconds for the model. A note the Korean parser cannot read at all, such as one written in English, waits up to 10 seconds, because the model is its only reader.

**Model management.** At startup the app checks which on-device model category the phone supports (Nano 4 Fast, Nano 4, then the stable model), starts the download if one is available, and warms the model up.

**Also used:** App Check with the debug provider (required by AI Logic), Cloud Firestore and Analytics.

## What the existing app provides

Took was published on Google Play before the submission period. The AI features sit on what was already there: the capture screen with a live preview, persistent reminders, the "Later" list, a night review, a home-screen widget, the quick-capture notification, Google Calendar sync, and the Korean rule-based parser (`took-parser`, a separate library by the same author that also predates the hackathon).

**TODO (optional):** usage numbers, such as installs or weekly active users.

## What we built during the submission period

- Firebase AI Logic hybrid inference for text notes, including on-device model selection, download and warm-up
- The "model rewrites, parser computes" pipeline, with fixes for phrases the parser alone gets wrong, and the parser-based check that escalates to the cloud only when the on-device answer is wrong
- Splitting one note, recording or screenshot into several tasks
- Time suggestions for "Later" items, based on how similar past tasks went
- Voice capture from the notification and from the app
- Share-to-Took for screenshots and text
- AI status and a cloud on/off switch in Settings, and the source label in the preview
- English UI and English input
- The build toolchain upgrades the Firebase AI Logic SDK needs

Commits dated November 20, 2026 are maintenance work on the published app and are not part of these features.

The repository's history was imported from the author's private development repository. Commit dates and messages are unchanged; build outputs committed by mistake, an old signing password that is no longer in use, and the donation screen's payment links were removed.

## Value

- **Private by default where the hardware allows it.** On a phone with Gemini Nano, what you plan to do stays on the phone.
- **The same app on every phone.** A phone without Nano gets the same results from the cloud.
- **Free to run.** On-device inference costs nothing per note, and the rule-based tier costs nothing at all.
- **Works offline.** With Nano, the full experience; without it, the rule-based parser.

## Challenges

- The Firebase AI Logic SDK is built with a newer Kotlin than the app used, which meant upgrading Kotlin, KSP, AGP, Hilt and Room together.
- The live preview runs on every keystroke, which a model cannot. We kept the instant rule-based preview and let the model replace it when typing pauses.
- Testing which phrases the parser really accepts exposed inputs the published app gets wrong, which became the test set for the AI path.

## Testing instructions

Test APK: https://github.com/dogdduddy/took-gemini/releases/latest. The test build carries a pre-registered App Check debug token, as the rules allow, so cloud calls work on any device without setup.

1. Install the APK. It installs next to the Play Store version.
2. Set the phone's language to English to see the English UI.
3. Type `dentist tomorrow 3pm` and pause. The preview changes to tomorrow 3:00 PM with the source label.
4. Tap the microphone button and say "call mom after work".
5. From any app, share a screenshot that contains a date to "Add to Took".

On-device inference needs a phone supported by the ML Kit Prompt API. Gemini Nano 4 is a preview model: turn on **Developer options > AICore Settings > Enable AICore Developer Preview**, then download a Nano 4 model in the AICore app. **Settings > AI interpretation > On-device AI** shows the model the phone is using, or that it has none. On every other phone, and on emulators, the app uses cloud Gemini and the preview label says so.

To build from source, see "Run it" in the README.

## Privacy note

This is a hackathon build, separate from the Play Store version. With "Use cloud AI" on (the default in this build), notes typed on phones without an on-device model, voice recordings and shared images are sent to Google's Gemini API through Firebase AI Logic. Calendar events and daily-routine settings are never sent. The app's published privacy policy describes the Play Store version and has not been updated for these features.

## Video

Storyline: the same note on two devices. The film is built in a separate HyperFrames project and is not part of this repository.

1. The same note, `dentist tomorrow 3pm`, typed on a phone with Gemini Nano and on a device without it. The preview shows which model answered
2. Airplane mode on the Nano phone: the note is still interpreted
3. Diagram: the model rewrites, the parser on the phone computes and checks, and a failed check goes to the cloud
4. Voice from the notification, a shared screenshot, one note split into several tasks
5. 225 of 569 logged notes had no time, so Took suggests a time for "Later" items
6. What was built in the submission period, and the line that this is a hackathon build whose privacy policy is not updated

Requirements: 3 minutes or less, public on YouTube, English on screen.

**TODO:** the YouTube link.

### YouTube title and description (draft)

Title: Took: one line in, a reminder out | #BuildHybridAI 2026

Description:

Took is a quick-capture to-do app for Android. Type, say or share one line and it becomes a reminder.

This build adds hybrid inference with Firebase AI Logic. Gemini Nano reads the note on the phone. Gemini in the cloud covers phones without an on-device model, voice and screenshots. The model never computes a date: it rewrites the note into a time phrase, and a parser on the phone turns that phrase into a time and checks the answer.

Source code and test APK: https://github.com/dogdduddy/took-gemini

This is a hackathon build. The published app's privacy policy does not cover these features yet.
The app screens are screen recordings of the test build. Music was generated with MusicGen.

## GitHub Release notes (draft)

Title: Hackathon test build (1.0.10-dev)

Test build for the #BuildHybridAI 2026 judges. It is the debug variant (`com.dd.took.dev`, shown as "Took.dev") and installs next to the Play Store version.

Cloud calls work without setup: the build carries an App Check debug token that is registered for this test project, as the hackathon rules allow.

Install

1. Download the APK below and open it. Allow installs from your browser or file manager if Android asks.
2. Open Took.dev, agree to the privacy policy and allow notifications.

Try

1. Type `dentist tomorrow 3pm` and pause. The preview changes to tomorrow 3:00 PM and names the model that read it.
2. Tap the microphone and say "call mom after work".
3. From any app, share a screenshot that shows a date to "Add to Took".
4. Type `pick up the cake tomorrow 6pm, call the bank monday 10am, buy candles`. The preview splits it into three tasks.

On-device inference needs a phone supported by the ML Kit Prompt API. Gemini Nano 4 is a preview model: turn on Developer options > AICore Settings > Enable AICore Developer Preview, then download a Nano 4 model in the AICore app. Every other phone uses cloud Gemini, and the preview label says so. Set the phone's language to English to see the English UI.

The APK's SHA-256 is listed in the release notes on GitHub.

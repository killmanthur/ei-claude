<div align="center">

[Português](README.md) · **English** · [Español](README.es.md)

<img src="docs/icone.svg" width="112" alt="Ei Claude icon: a light microphone with rays around it on a terracotta background">

# Ei Claude

**Say “Hey Claude” and start talking. No need to touch your phone.**

![Android 12+](https://img.shields.io/badge/Android-12%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack_Compose-7F52FF?logo=kotlin&logoColor=white)
![Offline listening](https://img.shields.io/badge/listening-100%25_offline-3B4CB8)
[![MIT license](https://img.shields.io/badge/license-MIT-green)](LICENSE)

[Install](#-install) · [Use](#-use) · [How it works](#-how-it-works) · [Contribute](#-contribute)

<img src="docs/telas.en.webp" width="820" alt="Three app screens: listening for the phrase, training the voice, and with the voice already trained">

<sub>Screens generated from the app's code, with sample data.</sub>

</div>

**Ei Claude** (Portuguese for “Hey Claude”) is an Android app that listens for its wake phrase and opens
**Claude Duet**, straight into the voice conversation if you like. Without Duet installed, it opens the Claude app.
The phrase can be **“Hey Claude”** (English), **“Ei Claude”** (Portuguese) or **“Oye Claude”** (Spanish).

> [!NOTE]
> Personal, unofficial prototype, not affiliated with Anthropic. “Claude” is a trademark of Anthropic, PBC.

## ✨ What it does

- 🌎 **Speaks three languages.** Screens and wake phrase in English, Portuguese and Spanish, with a detector for each.
- 🔒 **Uses no internet.** The app doesn't even ask for that permission: the audio it listens to never leaves the phone.
- 🗣️ **Learns your voice.** Train it with 8 repetitions and it blocks most other voices.
- 💬 **Goes straight to voice.** With accessibility turned on, it taps Duet's voice button for you.
- 🤝 **Shares the microphone.** It pauses while another app is recording and resumes by itself.

## 📲 Install

You need a phone with **Android 12 or newer** and an **arm64** processor. There is no ready-made APK yet, so build
your own with JDK 17+ and Android SDK 37:

```bash
git clone https://github.com/killmanthur/ei-claude.git
cd ei-claude
./gradlew assembleDebug
```

Copy `app/build/outputs/apk/debug/app-debug.apk` to the phone and open the file. If Android blocks it, allow
installs from that app.

<details>
<summary>Is it a Samsung phone and the install is still blocked?</summary>

Turn off *Auto Blocker* in Settings → Security and privacy.

</details>

## 🚀 Use

1. Sort out the items under **Setup** and tap **Start listening**.
2. Tap **Test opening now** to check that Duet opens.
3. Pause, say **“Hey Claude”** and wait. The phrase has to come on its own, not in the middle of a conversation.

The app follows the phone's language; on Android 13 or newer you can change just this app's in Settings → App
languages. Under **Wake phrase** you choose the phrase, whatever language the screens are in.

### Go straight to the voice conversation

Duet has no documented link for this, so the screen offers two ways:

- **Tap the voice button (accessibility).** If the button isn't found automatically, use **List Duet's buttons**
  and pick its name.
- **Public entry points.** Try the ones Duet exposes and select the one that opens voice, if there is one.

<details>
<summary>Android says the setting is restricted?</summary>

Open the Ei Claude app info → ⋮ → *Allow restricted settings*.

</details>

### Only with your voice

Under **Your voice**, tap **Train my voice** and say “Hey Claude” 8 times. The app stores only a numeric vector, on
the device; the audio is not saved. Each phrase has its own training. Then adjust **Strictness** while watching
“Last voice”.

> [!WARNING]
> This is not a password. On synthetic audio from 40 speakers, the app rejected the owner 7.5% of the time and
> accepted someone else 7.8% of the time. A recording of your voice may also get through.

## 🧠 How it works

```mermaid
flowchart LR
    A["🎙️ MicLoop<br>microphone"] --> B["SpeechGate<br>skips silence"]
    B --> C["Vosk<br>recognizes"]
    C --> D["PhraseMatcher<br>is it the phrase?"]
    D --> E["VoiceId<br>is it the owner?"]
    E --> F["WakeActivity"]
    F --> G["💬 Claude Duet"]
```

`VoiceId` only takes part once a voice has been trained. The accepted forms of each phrase are in `Phrase.kt`.

### How accurate it is

Measured with synthetic voices, which don't replace real people speaking:

| Phrase | Calls recognized | Wrong openings on other speech |
|---|---|---|
| Ei Claude | 47 of 64 | 9 of 64, only with “Cláudio” and “Cláudia” |
| Hey Claude | 49 of 56 | 9 of 946 |
| Oye Claude | 64 of 90 | 15 of 556 |

Much of the other speech was chosen because it sounds like the phrase, and some of it was also used to tune Spanish.

<details>
<summary>Swapping the detector (for Porcupine, for example)</summary>

The detector sits behind the `WakeEngine` interface, created in `Engines.kt`. Porcupine isn't used because it needs
a valid AccessKey, and there are reports that its free plan ended on June 30, 2026. To use it, implement
`WakeEngine` with `ai.picovoice:porcupine-android` and restore the `INTERNET` permission in the manifest
(it validates the key over the network).

</details>

## 🚧 Android limits

- After the phone restarts, listening only resumes with a tap (there is a notification for it).
- With the phone locked, the app turns the screen on and asks you to unlock before opening Duet.
- While another app uses the microphone, listening is paused; it resumes 4 s later.

## 🤝 Contribute

Found a problem or have an idea? Open an [issue](https://github.com/killmanthur/ei-claude/issues) or send a pull
request. Before sending, run the tests:

```bash
./gradlew testDebugUnitTest
```

## 📄 License

The code is [MIT](LICENSE): use, change and share it freely. Third-party components keep their own licenses:

| Component | License |
|---|---|
| [Vosk](https://github.com/alphacep/vosk-api) and the [`small-pt-0.3`, `small-en-us-0.15` and `small-es-0.42`](https://alphacephei.com/vosk/models) models (`assets/model-*`), by Alpha Cephei | Apache 2.0 |
| `voxceleb_CAM++` (`assets/voice-id.onnx`), by [WeSpeaker](https://github.com/wenet-e2e/wespeaker), trained on VoxCeleb and used unmodified | CC BY 4.0 |
| [ONNX Runtime](https://github.com/microsoft/onnxruntime), by Microsoft | MIT |

<div align="center">

[Português](README.md) · **English** · [Español](README.es.md)

<img src="docs/icone.svg" width="112" alt="Ei Claude icon: a white microphone on a blue background">

# Ei Claude

**Say “Ei Claude” and start talking. No need to touch your phone.**

![Android 12+](https://img.shields.io/badge/Android-12%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack_Compose-7F52FF?logo=kotlin&logoColor=white)
![Offline listening](https://img.shields.io/badge/listening-100%25_offline-3B4CB8)
[![MIT license](https://img.shields.io/badge/license-MIT-green)](LICENSE)

[Install](#-install) · [Use](#-use) · [How it works](#-how-it-works) · [Contribute](#-contribute)

<img src="docs/telas.webp" width="820" alt="Three app screens: listening for the phrase, training the voice, and with the voice already trained">

<sub>Screens generated from the app's code, with sample data.</sub>

</div>

**Ei Claude** (Portuguese for “Hey Claude”) is an Android app that listens for its wake phrase and opens
**Claude Duet**, straight into the voice conversation if you like. Without Duet installed, it opens the Claude app.

> [!NOTE]
> Personal, unofficial prototype, not affiliated with Anthropic. “Claude” is a trademark of Anthropic, PBC.

> [!IMPORTANT]
> The app's screens are in Portuguese only, and the detector was tuned for Brazilian pronunciation. Button names
> below appear as they do in the app, with a translation.

## ✨ What it does

- 🎙️ **Understands Brazilian Portuguese.** Detection was tuned for the way Brazilians say “Claude”.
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

1. Sort out the items under **Preparação** (setup) and tap **Começar a ouvir** (start listening).
2. Tap **Testar abertura agora** (test opening now) to check that Duet opens.
3. Pause, say **“Ei Claude”** and wait. The phrase has to come on its own, not in the middle of a conversation.

### Go straight to the voice conversation

Duet has no documented link for this, so the screen offers two ways:

- **Tap the voice button (accessibility).** If the button isn't found automatically, use **Listar botões do Duet**
  (list Duet's buttons) and pick its name.
- **Public entry points.** Try the ones Duet exposes and select the one that opens voice, if there is one.

<details>
<summary>Android says the setting is restricted?</summary>

Open the Ei Claude app info → ⋮ → *Allow restricted settings*.

</details>

### Only with your voice

Under **Sua voz** (your voice), tap **Treinar minha voz** (train my voice) and say “Ei Claude” 8 times. The app
stores only a numeric vector, on the device; the audio is not saved. Then adjust **Rigor** (strictness) while
watching “Última voz” (last voice).

> [!WARNING]
> This is not a password. On synthetic audio from 40 speakers, the app rejected the owner 7.5% of the time and
> accepted someone else 7.8% of the time. A recording of your voice may also get through.

## 🧠 How it works

```mermaid
flowchart LR
    A["🎙️ MicLoop<br>microphone"] --> B["SpeechGate<br>skips silence"]
    B --> C["Vosk pt-BR<br>recognizes"]
    C --> D["PhraseMatcher<br>is it the phrase?"]
    D --> E["VoiceId<br>is it the owner?"]
    E --> F["WakeActivity"]
    F --> G["💬 Claude Duet"]
```

`VoiceId` only takes part once a voice has been trained.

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
| [Vosk](https://github.com/alphacep/vosk-api) and the [`vosk-model-small-pt-0.3`](https://alphacephei.com/vosk/models) (`assets/model-pt`) model, by Alpha Cephei | Apache 2.0 |
| `voxceleb_CAM++` (`assets/voice-id.onnx`), by [WeSpeaker](https://github.com/wenet-e2e/wespeaker), trained on VoxCeleb and used unmodified | CC BY 4.0 |
| [ONNX Runtime](https://github.com/microsoft/onnxruntime), by Microsoft | MIT |

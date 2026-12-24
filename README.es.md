<div align="center">

[Português](README.md) · [English](README.en.md) · **Español**

<img src="docs/icone.svg" width="112" alt="Icono de Ei Claude: un micrófono claro con rayos alrededor, sobre fondo terracota">

# Ei Claude

**Di “Oye Claude” y empieza a conversar. Sin tocar el móvil.**

![Android 12+](https://img.shields.io/badge/Android-12%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack_Compose-7F52FF?logo=kotlin&logoColor=white)
![Escucha sin conexión](https://img.shields.io/badge/escucha-100%25_offline-3B4CB8)
[![Licencia MIT](https://img.shields.io/badge/licencia-MIT-green)](LICENSE)

[Instalar](#-instalar) · [Usar](#-usar) · [Cómo funciona](#-cómo-funciona) · [Contribuir](#-contribuir)

<img src="docs/telas.es.webp" width="820" alt="Tres pantallas de la app: escuchando la frase, entrenando la voz y con la voz ya entrenada">

<sub>Pantallas generadas a partir del código de la app, con datos de ejemplo.</sub>

</div>

**Ei Claude** (“Oye, Claude” en portugués) es una app para Android que espera la frase de activación y abre
**Claude Duet**, directamente en la conversación de voz si quieres. Si Duet no está instalado, abre la app Claude.
La frase puede ser **“Oye Claude”** (español), **“Ei Claude”** (portugués) o **“Hey Claude”** (inglés).

> [!NOTE]
> Prototipo personal y no oficial, sin vínculo con Anthropic. “Claude” es una marca de Anthropic, PBC.

## ✨ Qué hace

- 🌎 **Habla tres idiomas.** Pantallas y frase de activación en español, portugués e inglés, con un detector para cada uno.
- 🔒 **No usa internet.** La app ni siquiera pide ese permiso: el audio que escucha no sale del móvil.
- 🗣️ **Aprende tu voz.** Entrénala con 8 repeticiones y bloquea la mayoría de las demás voces.
- 💬 **Va directo a la voz.** Con la accesibilidad activada, toca el botón de voz de Duet por ti.
- 🤝 **Comparte el micrófono.** Se pausa cuando otra app está grabando y vuelve sola después.

## 📲 Instalar

Necesitas un móvil con **Android 12 o posterior** y procesador **arm64**. Todavía no hay un APK listo, así que
compila el tuyo con JDK 17+ y Android SDK 37:

```bash
git clone https://github.com/killmanthur/ei-claude.git
cd ei-claude
./gradlew assembleDebug
```

Copia `app/build/outputs/apk/debug/app-debug.apk` al móvil y abre el archivo. Si Android lo bloquea, permite la
instalación desde esa app.

<details>
<summary>¿El móvil es Samsung y la instalación sigue bloqueada?</summary>

Desactiva el *Bloqueador automático* en Ajustes → Seguridad y privacidad.

</details>

## 🚀 Usar

1. Completa los puntos de **Preparación** y toca **Empezar a escuchar**.
2. Toca **Probar la apertura ahora** para comprobar que Duet se abre.
3. Haz una pausa, di **“Oye Claude”** y espera. La frase tiene que ir sola, fuera de una conversación.

La app sigue el idioma del móvil; en Android 13 o posterior puedes cambiar solo el suyo en Ajustes → Idiomas de las
aplicaciones. En **Frase de activación** eliges la frase, sin depender del idioma de las pantallas.

### Ir directo a la conversación de voz

Duet no tiene un enlace documentado para esto, así que la pantalla ofrece dos opciones:

- **Tocar el botón de voz (accesibilidad).** Si no encuentra el botón por sí sola, usa **Listar los botones de
  Duet** y elige el nombre.
- **Entradas públicas.** Prueba las que Duet expone y marca la que abra la voz, si existe.

<details>
<summary>¿Android dice que el ajuste está restringido?</summary>

Abre la información de la app Ei Claude → ⋮ → *Permitir ajustes restringidos*.

</details>

### Solo con tu voz

En **Tu voz**, toca **Entrenar mi voz** y di “Oye Claude” 8 veces. La app guarda solo un vector numérico, dentro del
dispositivo; el audio no se guarda. Cada frase tiene su propio entrenamiento. Después ajusta la **Exigencia** mirando
“Última voz”.

> [!WARNING]
> Esto no es una contraseña. En audios sintéticos de 40 hablantes, la app rechazó al dueño el 7,5 % de las veces y
> aceptó a otra persona el 7,8 %. Una grabación de tu voz también puede pasar.

## 🧠 Cómo funciona

```mermaid
flowchart LR
    A["🎙️ MicLoop<br>micrófono"] --> B["SpeechGate<br>ignora el silencio"]
    B --> C["Vosk<br>reconoce"]
    C --> D["PhraseMatcher<br>¿es la frase?"]
    D --> E["VoiceId<br>¿es el dueño?"]
    E --> F["WakeActivity"]
    F --> G["💬 Claude Duet"]
```

`VoiceId` solo interviene cuando ya se ha entrenado una voz. Las formas aceptadas de cada frase están en `Phrase.kt`.

### Cuánto acierta

Medido con voces sintéticas, que no sustituyen a personas reales hablando:

| Frase | Llamadas reconocidas | Aperturas indebidas con otras frases |
|---|---|---|
| Ei Claude | 47 de 64 | 9 de 64, solo con “Cláudio” y “Cláudia” |
| Hey Claude | 49 de 56 | 9 de 946 |
| Oye Claude | 64 de 90 | 15 de 556 |

Muchas de las otras frases se eligieron porque se parecen a la de activación, y algunas también sirvieron para ajustar el español.

<details>
<summary>Cambiar el detector (por Porcupine, por ejemplo)</summary>

El detector está detrás de la interfaz `WakeEngine`, creada en `Engines.kt`. No se usa Porcupine porque exige una
AccessKey válida, y hay informes de que el plan gratuito terminó el 30/06/2026. Para usarlo, implementa
`WakeEngine` con `ai.picovoice:porcupine-android` y devuelve el permiso `INTERNET` al manifiesto
(valida la clave por la red).

</details>

## 🚧 Límites de Android

- Después de reiniciar el móvil, la escucha solo vuelve con un toque (hay una notificación para ello).
- Con el móvil bloqueado, la app enciende la pantalla y pide desbloquearlo antes de abrir Duet.
- Mientras otra app usa el micrófono, la escucha queda en pausa; vuelve 4 s después.

## 🤝 Contribuir

¿Encontraste un problema o tienes una idea? Abre una [issue](https://github.com/killmanthur/ei-claude/issues) o
envía un pull request. Antes de enviarlo, ejecuta las pruebas:

```bash
./gradlew testDebugUnitTest
```

## 📄 Licencia

El código es [MIT](LICENSE): úsalo, cámbialo y compártelo libremente. Los componentes de terceros conservan las suyas:

| Componente | Licencia |
|---|---|
| [Vosk](https://github.com/alphacep/vosk-api) y los modelos [`small-pt-0.3`, `small-en-us-0.15` y `small-es-0.42`](https://alphacephei.com/vosk/models) (`assets/model-*`), de Alpha Cephei | Apache 2.0 |
| `voxceleb_CAM++` (`assets/voice-id.onnx`), de [WeSpeaker](https://github.com/wenet-e2e/wespeaker), entrenado con VoxCeleb y usado sin cambios | CC BY 4.0 |
| [ONNX Runtime](https://github.com/microsoft/onnxruntime), de Microsoft | MIT |

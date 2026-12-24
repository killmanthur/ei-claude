<div align="center">

**Português** · [English](README.en.md) · [Español](README.es.md)

<img src="docs/icone.svg" width="112" alt="Ícone do Ei Claude: um microfone claro com raios em volta, em fundo terracota">

# Ei Claude

**Diga “Ei Claude” e comece a conversar. Sem tocar no celular.**

![Android 12+](https://img.shields.io/badge/Android-12%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack_Compose-7F52FF?logo=kotlin&logoColor=white)
![Escuta offline](https://img.shields.io/badge/escuta-100%25_offline-3B4CB8)
[![Licença MIT](https://img.shields.io/badge/licen%C3%A7a-MIT-green)](LICENSE)

[Instalar](#-instalar) · [Usar](#-usar) · [Como funciona](#-como-funciona) · [Contribuir](#-contribuir)

<img src="docs/telas.webp" width="820" alt="Três telas do app: ouvindo a frase, treinando a voz e com a voz já treinada">

<sub>Telas geradas a partir do código do app, com dados de exemplo.</sub>

</div>

O **Ei Claude** é um app Android que fica ouvindo a frase de ativação e abre o **Claude Duet**, se você quiser
já na conversa de voz. Sem o Duet instalado, ele abre o app Claude. A frase pode ser **“Ei Claude”** (português),
**“Hey Claude”** (inglês) ou **“Oye Claude”** (espanhol).

> [!NOTE]
> Protótipo pessoal e não oficial, sem vínculo com a Anthropic. “Claude” é marca da Anthropic, PBC.

## ✨ O que ele faz

- 🌎 **Fala três idiomas.** Telas e frase de ativação em português, inglês e espanhol, com um detector para cada um.
- 🔒 **Não usa internet.** O app nem pede essa permissão: o áudio da escuta não sai do celular.
- 🗣️ **Aprende a sua voz.** Treine com 8 repetições e ele barra a maioria das outras vozes.
- 💬 **Vai direto para a voz.** Com a acessibilidade ligada, toca no botão de voz do Duet por você.
- 🤝 **Divide o microfone.** Pausa quando outro app está gravando e volta sozinho depois.

## 📲 Instalar

Você precisa de um celular com **Android 12 ou mais novo** e processador **arm64**. Ainda não há APK pronto, então
compile o seu, com JDK 17+ e Android SDK 37:

```bash
git clone https://github.com/killmanthur/ei-claude.git
cd ei-claude
./gradlew assembleDebug
```

Copie `app/build/outputs/apk/debug/app-debug.apk` para o celular e abra o arquivo. Se o Android bloquear,
permita a instalação por esse app.

<details>
<summary>O celular é Samsung e a instalação continua bloqueada?</summary>

Desligue o *Bloqueador automático* em Configurações → Segurança e privacidade.

</details>

## 🚀 Usar

1. Resolva os itens de **Preparação** e toque em **Começar a ouvir**.
2. Toque em **Testar abertura agora** para conferir que o Duet abre.
3. Faça uma pausa, diga **“Ei Claude”** e espere. A frase precisa vir sozinha, fora de uma conversa.

O app segue o idioma do celular; no Android 13 ou mais novo, dá para mudar só o dele em Configurações → Idioma do
app. Em **Frase de ativação** você escolhe a frase, sem depender do idioma das telas.

### Ir direto para a conversa de voz

O Duet não tem um link documentado para isso, então a tela oferece dois caminhos:

- **Tocar no botão de voz (acessibilidade).** Se o botão não for achado sozinho, use **Listar botões do Duet**
  e escolha o nome.
- **Entradas públicas.** Teste as que o Duet expõe e marque a que abrir a voz, se houver.

<details>
<summary>O Android diz que a configuração é restrita?</summary>

Abra as informações do app Ei Claude → ⋮ → *Permitir configurações restritas*.

</details>

### Só com a sua voz

Em **Sua voz**, toque em **Treinar minha voz** e diga “Ei Claude” 8 vezes. O app guarda só um vetor numérico,
dentro do aparelho; o áudio não é salvo. Cada frase tem o próprio treino. Depois, ajuste o **Rigor** olhando a “Última voz”.

> [!WARNING]
> Isso não é uma senha. Em áudios sintéticos de 40 locutores, o app recusou o dono em 7,5% das vezes e aceitou
> outra pessoa em 7,8%. Uma gravação da sua voz também pode passar.

## 🧠 Como funciona

```mermaid
flowchart LR
    A["🎙️ MicLoop<br>microfone"] --> B["SpeechGate<br>ignora silêncio"]
    B --> C["Vosk<br>reconhece"]
    C --> D["PhraseMatcher<br>é a frase?"]
    D --> E["VoiceId<br>é o dono?"]
    E --> F["WakeActivity"]
    F --> G["💬 Claude Duet"]
```

O `VoiceId` só entra depois que a voz é treinada. As formas aceitas de cada frase ficam em `Phrase.kt`.

### Quanto ele acerta

Medido com vozes sintéticas, que não substituem gente de verdade falando:

| Frase | Chamados reconhecidos | Aberturas indevidas em outras falas |
|---|---|---|
| Ei Claude | 47 de 64 | 9 de 64, só com “Cláudio” e “Cláudia” |
| Hey Claude | 49 de 56 | 9 de 946 |
| Oye Claude | 64 de 90 | 15 de 556 |

As falas usadas contra o engano são, em boa parte, parecidas com a frase de propósito, e parte delas também serviu para ajustar o espanhol.

<details>
<summary>Trocar o detector (Porcupine, por exemplo)</summary>

O detector fica atrás da interface `WakeEngine`, criada em `Engines.kt`. O Porcupine não é usado porque exige
uma AccessKey válida, e há relatos de que o plano gratuito terminou em 30/06/2026. Para usá-lo, implemente
`WakeEngine` com `ai.picovoice:porcupine-android` e devolva a permissão `INTERNET` no manifesto
(ele valida a chave pela rede).

</details>

## 🚧 Limites do Android

- Depois de reiniciar o celular, a escuta só volta com um toque (há uma notificação para isso).
- Com o celular bloqueado, o app acende a tela e pede o desbloqueio antes de abrir o Duet.
- Enquanto outro app usa o microfone, a escuta fica em pausa; volta 4 s depois.

## 🤝 Contribuir

Achou um problema ou teve uma ideia? Abra uma [issue](https://github.com/killmanthur/ei-claude/issues) ou mande um
pull request. Antes de enviar, rode os testes:

```bash
./gradlew testDebugUnitTest
```

## 📄 Licença

O código é [MIT](LICENSE): use, mude e distribua à vontade. Os componentes de terceiros mantêm as deles:

| Componente | Licença |
|---|---|
| [Vosk](https://github.com/alphacep/vosk-api) e os modelos [`small-pt-0.3`, `small-en-us-0.15` e `small-es-0.42`](https://alphacephei.com/vosk/models) (`assets/model-*`), da Alpha Cephei | Apache 2.0 |
| `voxceleb_CAM++` (`assets/voice-id.onnx`), do [WeSpeaker](https://github.com/wenet-e2e/wespeaker), treinado com o VoxCeleb e usado sem alterações | CC BY 4.0 |
| [ONNX Runtime](https://github.com/microsoft/onnxruntime), da Microsoft | MIT |

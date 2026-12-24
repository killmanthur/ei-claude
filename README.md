# Ei Claude (protótipo)

App Android que fica ouvindo **“Ei Claude”**, sem internet, e abre o **Claude Duet**
(`com.anthropic.aibo`). Se o Duet não estiver instalado, abre o app Claude.
Projeto pessoal, não oficial: sem vínculo com a Anthropic. “Claude” é marca da Anthropic, PBC.

O app não tem permissão de internet: o áudio nunca sai do celular. Foi testado em um Galaxy S25 FE;
pede Android 12 ou mais novo e processador arm64.

## Instalar no Galaxy S25 FE

1. Compile o APK (veja [Compilar](#compilar)), copie `app-debug.apk` para o celular e abra pelo app **Meus Arquivos**. Se o Android
   bloquear, permita instalar por esse app. Se for o *Bloqueador automático* da Samsung,
   desligue-o em Configurações → Segurança e privacidade.
2. No app, resolva os itens de **Preparação** e toque em **Começar a ouvir**.
3. Toque em **Testar abertura agora** para conferir que o Duet abre.
4. Faça uma pausa, diga “Ei Claude” e espere: a frase precisa vir sozinha.

## Ir direto para a conversa de voz

O Duet não tem link documentado para isso. Na tela há duas opções:

- **Tocar no botão de voz (acessibilidade).** Se o Android disser que a configuração é restrita,
  abra as informações do app Ei Claude → ⋮ → *Permitir configurações restritas*. Se o botão não for
  achado sozinho, use **Listar botões do Duet** e escolha o nome.
- **Entradas públicas.** Teste as que o Duet expõe e marque a que abrir a voz, se houver.

## Só com a sua voz

Em **Sua voz**, toque em **Treinar minha voz** e diga “Ei Claude” 8 vezes. O app guarda só um vetor
numérico, dentro do aparelho; o áudio não é salvo. Ajuste o **Rigor** olhando a “Última voz”.
Não é uma senha: em áudios sintéticos de 40 locutores, recusou o dono em 7,5% das vezes e
aceitou outra pessoa em 7,8%. Uma gravação da sua voz também pode passar.

## Limites do Android

- Depois de reiniciar, a escuta só volta com um toque (há uma notificação para isso).
- Com o celular bloqueado, ele acende a tela e pede o desbloqueio antes de abrir o Duet.
- Enquanto outro app usa o microfone, a escuta fica em pausa; volta 4 s depois.

## Como funciona

`MicLoop` → `SpeechGate` (ignora silêncio) → Vosk pt-BR → `PhraseMatcher` → `VoiceId` (se treinado) → `WakeActivity` → Duet.

O detector fica atrás de `WakeEngine`, criado em `Engines.kt`. O Porcupine não é usado porque exige
uma AccessKey válida, e há relatos de que o plano gratuito terminou em 30/06/2026.
Para usá-lo, implemente `WakeEngine` com `ai.picovoice:porcupine-android` e devolva a permissão
`INTERNET` no manifesto (ele valida a chave pela rede).

## Compilar

JDK 17+ e Android SDK 37: `./gradlew testDebugUnitTest assembleDebug`

O APK sai em `app/build/outputs/apk/debug/app-debug.apk`.

## Licença

O código é [MIT](LICENSE): use, mude e distribua à vontade. Os componentes de terceiros mantêm as deles:

| Componente | Licença |
|---|---|
| [Vosk](https://github.com/alphacep/vosk-api) e o modelo [`vosk-model-small-pt-0.3`](https://alphacephei.com/vosk/models) (`assets/model-pt`), da Alpha Cephei | Apache 2.0 |
| `voxceleb_CAM++` (`assets/voice-id.onnx`), do [WeSpeaker](https://github.com/wenet-e2e/wespeaker), treinado com o VoxCeleb e usado sem alterações | CC BY 4.0 |
| [ONNX Runtime](https://github.com/microsoft/onnxruntime), da Microsoft | MIT |

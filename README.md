# FrigateTV4Xiaomi — câmera em janela flutuante (overlay) no Android TV

App Android leve que exibe câmeras do [Frigate NVR](https://github.com/blakeblackshear/frigate) numa **janela flutuante (overlay)** por cima de qualquer app — em aparelhos **Android TV / Google TV que não têm Picture-in-Picture** (Xiaomi TV Stick, Onn, Chromecast com Google TV, etc.).

É o app irmão do [FrigateTV (PIP)](https://github.com/duarte-gui/Frigate-on-Firestick): aquele usa Picture-in-Picture nativo (funciona em Fire TV / Fire OS); **este** usa overlay (`SYSTEM_ALERT_WINDOW`) para aparelhos onde o Google bloqueou o PIP.

## Por que existe

A partir do **Android TV 14**, o Google restringiu o Picture-in-Picture a poucas categorias de app e só a aparelhos "qualificados". Dongles como o **Xiaomi TV Stick 4K** simplesmente recusam `enterPictureInPictureMode()`. Este app contorna isso desenhando a câmera como uma **janela sempre-no-topo** via `WindowManager` + `TYPE_APPLICATION_OVERLAY` — técnica de "chat head", que não depende da feature de PIP.

Vantagens sobre o PIP: sem o "flash" de tela cheia antes de abrir, e o app de conteúdo por baixo **não perde o foco** (continua tocando intacto). Testado convivendo inclusive com vídeo protegido por DRM (Widevine).

## Como funciona

- **WebRTC**: aponta para `/live/webrtc/webrtc.html?src=<stream>` do go2rtc embutido no Frigate (WebRTC funciona no WebView do Android TV; MSE não).
- **OverlayService** (foreground): cria o WebView numa janela flutuante (~34% da largura, 16:9, canto inferior direito).
- **ControlActivity** (sem UI): recebe os intents e garante a permissão de overlay.

## Acionar (Home Assistant / ADB)

```bash
# mostrar a câmera (stream go2rtc)
adb shell "am start -n com.frigate.tvx/.ControlActivity --es action show --es cam garagem_sub"

# trocar de câmera: basta repetir o show com outro stream
adb shell "am start -n com.frigate.tvx/.ControlActivity --es action show --es cam porta_frente_2"

# esconder
adb shell "am start -n com.frigate.tvx/.ControlActivity --es action hide"
```

## Permissão necessária (1x)

O overlay exige "sobrepor outros apps". Conceda pela UI (Configurações → Apps → acesso especial → sobrepor) ou via ADB:

```bash
adb shell appops set com.frigate.tvx SYSTEM_ALERT_WINDOW allow
```

> A permissão se perde ao reinstalar o app — reconceda após atualizar.

## Configurar

Edite o IP/porta do Frigate em `app/src/main/res/values/strings.xml`:

```xml
<string name="frigate_host">http://192.168.1.110:5000</string>
```

## Build

Requer JDK 17 e Android SDK 34.

```bash
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

## Licença

MIT

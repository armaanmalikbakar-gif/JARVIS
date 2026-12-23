# JARVIS Android — Foundation v0.1

Native Android starter project for JARVIS.

## Included
- Dark blue/silver JARVIS app interface
- Microphone permission request
- Hindi speech recognition via the device speech service
- Spoken responses using Android TextToSpeech
- Starter actions: launch YouTube, launch camera, report battery level, greetings
- GitHub Actions workflow that builds a debug APK and uploads it as an artifact

## Build APK
Open the repository's Actions tab, select **Build JARVIS APK**, and run the workflow. Download **JARVIS-debug-APK** from the completed run's Artifacts section.

## Not yet implemented
This is an initial foundation, not a finished assistant. It does not yet include the always-listening "JARVIS" wake word, screen-off listening, a connected AI brain, personal memory, or broad system controls. Those require further implementation, permissions, service design, and real-device testing. Android/Oppo background and battery restrictions may limit continuous wake-word operation.

Wi-Fi, Bluetooth, mobile data, secure settings, and other protected controls cannot all be changed freely by an ordinary Android app. Some actions require Android user confirmation or special system privileges.

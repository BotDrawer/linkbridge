![Made with ChatGPT](https://img.shields.io/badge/Made%20with-ChatGPT-74AA9C?logo=openai&logoColor=white)

# LinkBridge

Application Android unique à installer sur le smartphone **et** sur le Google TV.

## Fonctionnement
- Sur Google TV : ouvrir LinkBridge et le laisser au premier plan. Il annonce le service `_linkbridge._tcp.` sur le réseau local.
- Sur Android : depuis Chrome ou une autre application, utiliser Partager > LinkBridge.
- Le téléphone découvre le récepteur par mDNS et lui transmet l'URL.
- Le Google TV lance le sélecteur Android « Ouvrir avec… » pour que l'utilisateur choisisse une application installée qui accepte cette URL.

## Limites de cette première version
- Le récepteur TV doit rester ouvert au premier plan pour être découvert et recevoir les liens.
- Le téléphone et le téléviseur doivent être sur le même réseau local, sans isolation des clients Wi-Fi.
- Le sélecteur Android ne propose que les applications déclarant accepter les liens web. Une application sans filtre d'intent compatible n'apparaîtra pas.
- Cette version n'a pas encore été compilée ni testée sur un appareil physique. L'environnement de génération utilisé ne contient pas Android SDK/Gradle ; le ZIP contient donc le projet source Android Studio, pas un APK déjà compilé.

## Languages

The app uses Android's native resource localization. English is the default language (`res/values/strings.xml`); French is selected automatically when the device language is French (`res/values-fr/strings.xml`). The phone and Google TV each use their own system language. Other languages fall back to English.

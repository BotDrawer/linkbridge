# LinkBridge

Application Android unique à installer sur le smartphone **et** sur le Google TV.

## Fonctionnement
- Sur Google TV : ouvrir LinkBridge et le laisser au premier plan. Il annonce le service `_linkbridge._tcp.` sur le réseau local.
- Sur Android : depuis Chrome ou une autre application, utiliser Partager > LinkBridge.
- Le téléphone découvre le récepteur par mDNS et lui transmet l'URL.
- Le Google TV lance le sélecteur Android « Ouvrir avec… » pour que l'utilisateur choisisse une application installée qui accepte cette URL.

## Compilation
Prérequis : Android Studio récent, JDK 17 et Android SDK 35.
1. Ouvrir le dossier `LinkBridge` dans Android Studio.
2. Laisser Gradle synchroniser le projet.
3. Build > Build Bundle(s) / APK(s) > Build APK(s).
4. L'APK se trouve dans `app/build/outputs/apk/debug/app-debug.apk`.

## Limites de cette première version
- Le récepteur TV doit rester ouvert au premier plan pour être découvert et recevoir les liens.
- Le téléphone et le téléviseur doivent être sur le même réseau local, sans isolation des clients Wi-Fi.
- Le sélecteur Android ne propose que les applications déclarant accepter les liens web. Une application sans filtre d'intent compatible n'apparaîtra pas.
- Cette version n'a pas encore été compilée ni testée sur un appareil physique. L'environnement de génération utilisé ne contient pas Android SDK/Gradle ; le ZIP contient donc le projet source Android Studio, pas un APK déjà compilé.


## Icône de l’application

L’icône LinkBridge représente un smartphone transmettant un lien vers un téléviseur. Les ressources Android incluent une icône classique et une icône adaptative avec un fond uni bleu nuit (#050237), afin de conserver une couleur homogène sur les lanceurs Android et Google TV. Le visuel source est fourni à la racine du projet (`LinkBridge-logo-source.png`).

## Languages

The app uses Android's native resource localization. English is the default language (`res/values/strings.xml`); French is selected automatically when the device language is French (`res/values-fr/strings.xml`). The phone and Google TV each use their own system language. Other languages fall back to English.

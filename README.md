![Made with ChatGPT](https://img.shields.io/badge/Made%20with-ChatGPT-74AA9C?logo=openai&logoColor=white)

# LinkBridge

A single Android application to install on both your **smartphone** and your **Google TV**.

## How it works
- On Google TV: Open LinkBridge and keep it running in the foreground. It advertises the `_linkbridge._tcp.` service on the local network.
- On Android: From Chrome or another application, use Share > LinkBridge.
- The phone discovers the receiver via mDNS and sends it the URL.
- Google TV launches the Android "Open with..." chooser, allowing the user to select an installed application that can handle the URL.
  
## How to use
- Open the app on your Google TV.
- Open a video from YouTube app or web browser on your smartphone.
- Select the **Share** option and choose **LinkBridge** from the list.
- The video link will automatically be sent to your Google TV.
- You can now choose whether to open the link with **YouTube** or **NewPipe**.

## Limitations of this first version
- The TV receiver must remain open in the foreground to be discoverable and receive links.
- The phone and TV must be connected to the same local network, with no Wi-Fi client isolation enabled.
- The Android chooser only displays applications that declare support for web links. Applications without a compatible intent filter will not appear.

## Languages

The app uses Android's native resource localization. English is the default language (`res/values/strings.xml`); French is selected automatically when the device language is French (`res/values-fr/strings.xml`). The phone and Google TV each use their own system language. Other languages fall back to English.

## Releases
https://github.com/BotDrawer/linkbridge/releases/tag/v1.0

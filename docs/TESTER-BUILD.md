**This is Jolpai Dev, a test build.** Unless you are helping to test, download Jolpai from the
[latest release](https://github.com/Yeamin-Talukder/jolpai-keyboard/releases/latest) instead.

Jolpai Dev installs beside the normal Jolpai, with an amber icon and its own settings and words.
It records how fast the keyboard is, the memory and processor time it uses, and where it crashed.
It never records what you type, and nothing is sent unless you share it.

**Install**
1. Download the APK for your phone: most phones need `arm64-v8a`, older ones `armeabi-v7a`.
2. Open it and allow the install if Android asks.
3. Open **Jolpai Dev**, turn it on and choose it as your keyboard.

**Send your results**
1. Use it as your everyday keyboard.
2. After 2–3 days, and again when asked, open **Performance** and tap **Share performance report**.
3. Send the file with a screenshot of Jolpai Dev's battery use (**Performance → Open app info**).

**Optional: its exact battery use.** With a computer and USB debugging, run both once, then
reopen Jolpai Dev. This lets it read Android's battery report, which also lists your other apps;
it keeps only its own figures.

```
adb shell pm grant com.yeamin.jolpai.dev android.permission.DUMP
adb shell pm grant com.yeamin.jolpai.dev android.permission.PACKAGE_USAGE_STATS
```

Jolpai Dev doesn't update itself: install a newer test build over this one to keep your results.

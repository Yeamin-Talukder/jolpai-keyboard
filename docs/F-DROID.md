# The F-Droid version

F-Droid accepts only open-source code, so Jolpai has two versions, made from the same source:

| | `full` (GitHub) | `fdroid` |
|---|---|---|
| Offline translation, Gemini Nano proofreading (Google ML Kit) | Yes | No |
| In-app updater, "install apps" permission | Yes | No (F-Droid updates it) |
| GIF search | Built in (KLIPY) | With the user's own GIPHY key |
| Everything else | Same | Same |

What differs is in `src/full` and `src/fdroid` of `keyboard-ui` and `app-shell`. New code that
needs a closed-source library belongs in `src/full`, with a stand-in in `src/fdroid`; CI fails if
ML Kit, Play Services or Firebase gets into the F-Droid version.

## Build it
An unsigned APK for all phones, as F-Droid builds it:

```bash
./gradlew :app-shell:assembleFdroidRelease
```

A debug build to try on a phone, beside the real Jolpai:

```bash
./gradlew :app-shell:assembleFdroidDebug -PsideBySide
```

## Submit it
1. Release a version that contains the `fdroid` flavor (0.17.2 and older don't have it).
2. Fork [fdroiddata](https://gitlab.com/fdroid/fdroiddata) on GitLab and copy
   [`fdroid/com.yeamin.jolpai.yml`](fdroid/com.yeamin.jolpai.yml) to its `metadata/` folder.
3. Fill in the version, version code and the release's full commit hash, and open a merge request.

F-Droid takes the name, description and screenshots from `fastlane/metadata/android`, and finds
new versions from the `v*` tags.

F-Droid signs with its own key, so its version can't be installed over the GitHub one: back up in
Jolpai, uninstall, then install and restore.

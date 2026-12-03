# libinfinibug

Shared debug actions for InfiniForge Android apps, extracted from InfiniFolder’s
screenshot/log offload workflow. Version 0.1.0; Android 7.0/API 24 or newer.
This is a library, not a companion app. Each host keeps its own reports and grants.

A debug button captures the host window, collects bounded diagnostics, and opens
a composer with an extra-text field. Logs and screenshots are included by default
and can be excluded individually. **Choose or change debug dump folder** uses
libinfiniselect; **Offload debug information** saves separate JSON, log and PNG
files. **Share debug information** offers the selected artifacts as a ZIP through
Android’s share sheet. No GitHub account, OAuth application, paid account, server,
or automatic submission is required. No upload or external write occurs on startup.

The release variant is a no-op: no report Activity, provider, capture code,
selector dependency, or added network permission. Debug initialization adds a
small button to Activities unless an explicit library toolbar button is present.
Service/IME windows need an explicit Activity-based integration; the initializer
does not inspect other applications or request screen-recording permission.

## Standalone build

Install JDK 17+, Python 3 and Android SDK platform 36/build tools 35.0.0; set
ANDROID_HOME. This checkout pins its own selector dependency and Gradle wrapper.

```sh
python3 scripts/fetch-dependencies.py
./gradlew :bug-core:test :bug-android:assembleDebug :bug-android:assembleRelease :sample:assembleDebug :sample:assembleRelease
```

On Termux add `-Pandroid.aapt2FromMavenOverride=$(command -v aapt2)`.
The sample is a standalone test host; applications do not include its source.

- [Integration and public API](docs/integration.md)
- [Architecture and data handling](docs/architecture.md)
- [Validation and limits](docs/validation.md)
- [Agent guidance](AGENTS.md)
- [MIT license](LICENSE.md)

Tap the supplied bug button to prepare debug information. With no configured
directory the directory chooser opens directly. Long-press the button to set or
change the directory without creating a report. The composer retains optional
notes and attachment choices before saving. No login prompt is involved.

# Architecture

bug-core owns text redaction, UTF-8 tail budgeting and project identifiers.
bug-android exposes one source-compatible API with separate debug and release
backends. Only debug links bug-core, AndroidX sharing and libinfiniselect.
The optional sample module is a test host, never a dependency of another app.

The debug-only initializer installs Activity buttons and records uncaught Java
crashes privately while chaining the previous handler. Screenshots are only taken
after a user action. FLAG_SECURE windows are respected. PixelCopy includes visible
SurfaceViews where supported; Android 7 uses the View canvas fallback. Captures
are limited to one million pixels and 5 MiB, and failure does not block logs.

A worker gathers registered sources (up to twelve bounded sections), recent own
UID logcat, private diagnostic tails and Android process-exit reasons when
available. Reports stay in the host’s cache/infinibug directory, at most ten drafts.
Each report has a UUID. There is no shared account or cross-app private storage.
Sources should finish promptly; a blocked host callback can delay its report.

The composer shows notes and attachment choices before directory export or ZIP
sharing. Folder export uses InfiniSelect DocumentAccess and StorageAccess only.
The release manifest adds no components or permissions and its backend does not
collect, capture, save, share, or install lifecycle callbacks. There is no OAuth,
credential store, GitHub API client or automatic network submission.

InfiniFolder’s existing private stall/startup-recovery evidence and configured
log-only crash export remain host logging responsibilities. libinfiniui’s DebugTools
compatibility entry points delegate interactive debug actions to this library.

An unset destination opens the chooser before collecting diagnostics. A framework
ResultReceiver returns selection to the originating process, including emulator
Activities running in a secondary process. The receiver holds weak window/activity
references; canceled selections and destroyed callers do not capture or export.

The selected destination is an atomically replaced app-private text file, read
fresh by each host process. This avoids stale SharedPreferences caches when a
secondary emulator process opens the chooser hosted in the main process.
Document-backed legacy debug preferences remain a read-only migration fallback.

Directory results are validated by InfiniSelect rather than raw Intent flag checks
in the reporter. The selector preserves writable requests, verifies actual held
access and directory creation capabilities, and handles grant retention.
Directory/provider checks run on the reporter worker so remote storage cannot block the UI thread.

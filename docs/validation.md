# Validation

Run the standalone command in README.md. Portable tests check redaction, project
validation and that newest events survive the former 64 KiB truncation boundary,
including UTF-8 characters. Build both library and sample variants. Inspect the
release APK manifest and DEX for absence of ReportActivity, BugInitializer,
Capture, Draft, FileProvider and INTERNET; the common no-op API remains.

Device checks remain required: open the supplied debug button, preview the
screenshot (including emulator surface), add notes, exclude each attachment,
choose a directory through InfiniSelect, save JSON/log/PNG, restart and reuse a
persistent grant, revoke access, retry, share the ZIP, and verify release has no
button. Test with Folder installed and absent. Never infer on-device behavior
or successful export from compilation alone. No real GitHub reports are posted.

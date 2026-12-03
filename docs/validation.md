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

2026-12-03: bug-core tests, both Android AAR variants and both sample APK variants
passed. scripts/check-variants.py confirmed reporter components/collectors are
present in debug and absent in release, including no selector class or added
INTERNET permission in the sample release. These are build/package checks;
interactive screenshots, grants and saved files await device verification.

The sample debug manifest also declares an ordinary host FileProvider. Its
manifest/package check guards against the provider-name merger collision found
in the IME integration. The library uses its own ReportFileProvider subclass
and authority instead of overriding host authorities or path metadata.

Include a secondary-process Activity in first-directory-selection device checks
(e.g. Play’s emulator process); selection must return to the original caller.

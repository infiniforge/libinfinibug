# Host integration

Pin this repository under the app’s own libraries directory and in its dependency
lock. Declare `includeBuild("libraries/libinfinibug")` in settings.gradle.kts and
`implementation("org.infiniforge.libinfinibug:bug-android:0.1.0")` in the app.
Set `android.useAndroidX=true` in the host’s gradle.properties; debug sharing
uses AndroidX Core. No Jetifier/support-library migration is required.
Also declare the selector source in the flattened dependency closure. Before
including builds, set `infini.dependencies` to that checkout’s libraries path.
A compatible descendant of the library’s pinned selector revision may be used.
The directory-result API requires the pinned InfiniSelect 0.2.7 sources or newer.
No sibling app or workspace output is required.

Debug Activities receive the supplied button automatically. For explicit toolbar
placement, add `InfiniBug.button(activity)` instead. Its tag prevents a duplicate
automatic button. `InfiniBug.report(activity)` opens the same workflow from an
existing menu. A dialog/overlay host can pass its own Window and extra state:

```kotlin
InfiniBug.report(activity, dialog.window ?: activity.window, "Current operation: copy")
InfiniBug.register("Disc layout") { context -> collectDiscMetadata(context) }
```

Register callbacks once from app initialization. Callbacks run off the UI thread;
do not access Views or retain Activities. Return text only, never media/firmware
contents. Library collectors redact common credential and storage-location text.
The user should preview reports before sharing: screenshots, filenames and notes
can still contain personal information. The library cannot universally identify
all secrets in arbitrary application data.

`InfiniBug.enabled(context)` is false in release builds. Guard custom menu entries
with it. `button` is hidden and other calls become no-ops in release variants.
Do not add an unconditional report button yourself. Nonstandard build types must
explicitly fall back to the matching debug/release variant in Gradle.

Standard suite packages map to their originating project automatically. A new
package declares application manifest metadata `org.infiniforge.bug.repository`
with value `owner/repository`. This is report metadata, not a network destination.
Unknown hosts otherwise fall back to a sanitized package-name identifier.

The chosen dump directory is stored per host UID. Directory result validation and grant retention belong to
`StorageAccess.readDirectoryResult`, including actual held access, directory
creation capabilities and same-UID provider ownership. Initial setup and the
long-press chooser require durable write access; owning the provider is sufficient
without an extra persistable URI grant. A prepared report can also change its destination to a one-time grant
for that export.
Folder absence uses InfiniSelect’s existing SAF fallback, never a picker written
in this library or in the app. Files use unique names and never overwrite existing
reports. JSON includes notes and metadata even when both attachments are excluded.
Partial exports report their completed-file count; already saved files remain.
Sharing grants temporary read access only to the selected ZIP in app-private cache.

Tap the supplied bug button to prepare debug information. With no configured
directory the directory chooser opens directly. Long-press the button to set or
change the directory without creating a report. The composer retains optional
notes and attachment choices before saving. No login prompt is involved.

Document-backed destinations from the former Folder debug actions are reused
when present. Backend-specific legacy IDs remain with their owning logger;
InfiniSelect obtains a document grant for the new exporter. Hosts implementing
DebugExportObserver receive onDebugExportFinished after directory writes,
including partial failures, so they can refresh an affected listing. This callback
is best-effort while the originating Activity remains alive.

A host with an already selected writable document directory can call
InfiniBug.setDirectory(context, directoryUri), for example from a folder context
menu. It records the same destination as the chooser, without another prompt.
The caller must own or retain the appropriate grants; the method does not acquire
permissions. Storage owners may supply their own stable document-provider URI.
Canonical filesystem/network addresses must first be resolved to a document URI
through their owning public provider/selector API. Release calls are no-ops.

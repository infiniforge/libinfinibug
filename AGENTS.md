# libinfinibug agent guidance

Read README.md and docs/integration.md before changing the public contract.
This library owns debug buttons, window screenshots, the report composer,
attachment choices, folder export and sharing. Apps contribute domain diagnostics
through InfiniBug.register; do not duplicate these actions or add app-specific
GitHub authorization. All public storage selection and writes go through the
pinned libinfiniselect API. Release builds must remain no-ops with no reporter
components or permissions. Never upload reports automatically, read another app’s
private files, capture protected windows, or post real test issues. Keep the
standalone dependency lock, build command and validation limits documented.

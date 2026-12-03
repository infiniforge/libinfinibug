package org.infiniforge.bug

/** A distinct manifest component avoids merging with the host's own FileProvider. */
class ReportFileProvider : androidx.core.content.FileProvider()

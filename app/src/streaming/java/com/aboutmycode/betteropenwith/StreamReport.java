package com.aboutmycode.betteropenwith;

import java.util.concurrent.atomic.AtomicLong;

/** In-memory counters only. Never store URIs, filenames, headers or exception messages here. */
final class StreamReport {
    static volatile StreamReport latest;
    private final String kind;
    volatile boolean launched, queried, requested, opened;
    volatile String failure;
    volatile boolean download, removed, reused;
    final AtomicLong ranges = new AtomicLong();
    final AtomicLong reads = new AtomicLong();
    final AtomicLong bytes = new AtomicLong();

    StreamReport(String kind) {
        this.kind = kind;
    }

    String summary() {
        return (download ? "Temporary file" + (removed ? " · File removed" : "") : kind)
                + "\nPreview launch accepted: "
                + (launched ? "yes" : "no")
                + "\nMetadata queried: "
                + (queried ? "yes" : "no")
                + "\nFile requested: "
                + (requested ? "yes" : "no")
                + "\nDescriptor opened: "
                + (opened ? "yes" : "no")
                + (download
                        ? (reused
                                        ? "\nCached copy · No network\nFile bytes: "
                                        : "\nBytes downloaded: ")
                                + bytes
                        : "\nRead calls: "
                                + reads
                                + "\nBytes returned: "
                                + bytes
                                + "\nHTTP ranges received: "
                                + ranges)
                + "\nError: "
                + (failure == null ? "none recorded" : failure);
    }
}

package ats.service;

import java.nio.file.Path;

/** What an export returns: where the file was saved and how many appointments it has. */
public class ExportResult {

    private final Path file;
    private final int count;

    public ExportResult(Path file, int count) {
        this.file = file;
        this.count = count;
    }

    public Path getFile() {
        return file;
    }

    public int getCount() {
        return count;
    }
}
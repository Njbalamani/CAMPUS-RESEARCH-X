package com.campusresearchx.crx.common;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;
import java.util.List;

public final class CsvWriter {

    private static final MediaType CSV_MEDIA_TYPE = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private CsvWriter() {
    }

    public static String write(List<String> header, List<? extends List<String>> rows) {
        return write(header, rows, false);
    }

    public static String write(List<String> header, List<? extends List<String>> rows, boolean includeBom) {
        StringBuilder builder = new StringBuilder();
        if (includeBom) {
            builder.append('\uFEFF');
        }
        appendRow(builder, header);
        for (List<String> row : rows) {
            appendRow(builder, row);
        }
        return builder.toString();
    }

    public static ResponseEntity<byte[]> response(String filename, String csv) {
        return ResponseEntity.ok()
                .contentType(CSV_MEDIA_TYPE)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + sanitizeFilename(filename) + "\"")
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    private static void appendRow(StringBuilder builder, List<String> fields) {
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(escape(fields.get(i)));
        }
        builder.append("\r\n");
    }

    static String escape(String value) {
        if (value == null) {
            return "\"\"";
        }
        String safe = value;
        if (!safe.isEmpty()) {
            char first = safe.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                safe = "'" + safe;
            }
        }
        return '"' + safe.replace("\"", "\"\"") + '"';
    }

    private static String sanitizeFilename(String filename) {
        return filename == null ? "export.csv" : filename.replaceAll("[\"\\r\\n]", "_");
    }
}

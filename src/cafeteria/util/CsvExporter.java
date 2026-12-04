package cafeteria.util;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/** Writes rows to a CSV file that opens correctly in Excel. */
public final class CsvExporter {

    private CsvExporter() {
    }

    public static void write(File file, List<String[]> rows) throws IOException {
        try (BufferedWriter out = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            out.write('﻿'); // byte order mark so Excel reads UTF-8 properly
            for (String[] row : rows) {
                StringBuilder line = new StringBuilder();
                for (int i = 0; i < row.length; i++) {
                    if (i > 0) {
                        line.append(',');
                    }
                    line.append(quote(row[i]));
                }
                out.write(line.toString());
                out.write("\r\n");
            }
        }
    }

    static String quote(String value) {
        String v = value == null ? "" : value;
        if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}

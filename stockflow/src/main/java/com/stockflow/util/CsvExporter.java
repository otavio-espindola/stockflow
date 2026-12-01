package com.stockflow.util;

import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletResponse;

@Component
public class CsvExporter {

    private static final char BOM = '\uFEFF';

    public void write(HttpServletResponse response, String filename, List<String> headers,
            List<? extends List<?>> rows) throws IOException {
        response.setCharacterEncoding("UTF-8");
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"");

        PrintWriter writer = response.getWriter();
        writer.write(BOM);
        writeRow(writer, headers);
        for (List<?> row : rows) {
            writeRow(writer, row);
        }
        writer.flush();
    }

    private void writeRow(PrintWriter writer, List<?> values) {
        writer.println(values.stream()
                .map(this::escape)
                .collect(Collectors.joining(";")));
    }

    public String escape(Object value) {
        if (value == null) {
            return "";
        }
        String text;
        if (value instanceof BigDecimal decimal) {
            text = decimal.toPlainString();
        } else {
            text = String.valueOf(value);
            if (!text.isEmpty()) {
                char first = text.charAt(0);
                if (first == '=' || first == '+' || first == '-' || first == '@') {
                    text = "'" + text;
                }
            }
        }
        if (text.contains(";") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}

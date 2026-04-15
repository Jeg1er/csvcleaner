package com.example.leafiocsvredactor;

import org.apache.poi.ss.usermodel.*;
import java.io.*;
import java.nio.charset.Charset;
import java.nio.file.*;
import java.util.regex.Pattern;

public class CsvCleaner {


    private static final Pattern INVISIBLE = Pattern.compile(
            "[\\x00-\\x1F<>:\\\"/\\\\|?*%#&+;\\u00A0\\u00AD\\u1680\\u180E\\u2000-\\u200D\\u202F\\u205F\\u2060\\u3000\\uFEFF]"

    );


    public static String cleanString(String s) {
        if (s == null || s.isEmpty()) return s;
        return INVISIBLE.matcher(s).replaceAll("");
    }


    public static Path cleanCsvFromPath(String filePath, Charset charset) throws IOException {
        Path inPath = Paths.get(filePath.trim());
        String cleanName = inPath.getFileName().toString().replaceFirst("(\\.csv)?$", "_clean.csv");
        Path outPath = inPath.resolveSibling(cleanName);

        try (BufferedReader br = Files.newBufferedReader(inPath, charset);
             BufferedWriter bw = Files.newBufferedWriter(outPath, charset,
                     StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            String line;
            while ((line = br.readLine()) != null) {
                bw.write(cleanString(line));
                bw.newLine();
            }
        }
        return outPath;
    }


    public static Path cleanExcelFromPath(String filePath, int startRowInclusive) throws IOException {
        if (startRowInclusive < 1) startRowInclusive = 1; // защита от некорректных значений

        Path inPath = Paths.get(filePath.trim());
        String cleanName = inPath.getFileName().toString()
                .replaceFirst("\\.(xlsx|xls)$", "") + "_clean.xlsx";
        Path outPath = inPath.resolveSibling(cleanName);

        final int startRowZeroBased = startRowInclusive - 1;

        try (InputStream in = Files.newInputStream(inPath);
             Workbook wb = WorkbookFactory.create(in)) {

            for (Sheet sheet : wb) {
                for (Row row : sheet) {
                    if (row == null) continue;
                    if (row.getRowNum() < startRowZeroBased) continue;

                    for (Cell cell : row) {
                        if (cell == null) continue;

                        if (cell.getCellType() == CellType.STRING) {
                            String oldVal = cell.getStringCellValue();
                            String newVal = cleanString(oldVal);

                            if (newVal.matches("\\d+,\\d+")) {
                                newVal = newVal.replace(',', '.');
                            }

                            if (!oldVal.equals(newVal)) {
                                cell.setCellValue(newVal);
                            }
                        }
                    }
                }
            }

            try (OutputStream out = Files.newOutputStream(outPath,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
                wb.write(out);
            }
        }
        return outPath;
    }


    /** Роутер */

    public static Path cleanAuto( String filePath, Charset csvCharset) throws IOException {
        String lower = filePath.toLowerCase();
        if (lower.endsWith(".csv"))
            return cleanCsvFromPath(filePath, csvCharset);

        if (lower.endsWith(".xlsx") || lower.endsWith(".xls"))
            return cleanExcelFromPath(filePath, 10);

        throw new IOException("file format is not recognized .csv / .xlsx / .xls");
    }

}




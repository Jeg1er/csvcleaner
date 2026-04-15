package com.example.leafiocsvredactor;

import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.eventusermodel.ReadOnlySharedStringsTable;
import org.apache.poi.xssf.eventusermodel.XSSFReader;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler;
import org.apache.poi.xssf.model.StylesTable;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFComment;
import org.xml.sax.InputSource;
import org.xml.sax.XMLReader;

import javax.xml.parsers.SAXParser;
import javax.xml.parsers.SAXParserFactory;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public class LargeExcelCleaner {

    private static final Pattern INVISIBLE = Pattern.compile(
            "[\\x00-\\x1F<>:\\\"/\\\\|?*%#&+;\\u00A0\\u00AD\\u1680\\u180E\\u2000-\\u200D\\u202F\\u205F\\u2060\\u3000\\uFEFF]"
    );
    private static String clean(String s) {
        return (s == null || s.isEmpty()) ? s : INVISIBLE.matcher(s).replaceAll("");
    }

    public static Path cleanLargeExcel(String filePath) throws Exception {
        Path inPath = Path.of(filePath);
        String base = inPath.getFileName().toString().replaceFirst("\\.xlsx$", "");
        Path outPath = inPath.resolveSibling(base + "_clean.xlsx");


        System.setProperty("jdk.xml.entityExpansionLimit", "0");
        System.setProperty("jdk.xml.totalEntitySizeLimit", "0");
        System.setProperty("jdk.xml.maxGeneralEntitySizeLimit", "0");
        System.setProperty("jdk.xml.maxParameterEntitySizeLimit", "0");
        System.setProperty("jdk.xml.elementAttributeLimit", "0");
        System.setProperty("jdk.xml.maxElementDepth", "0");
        System.setProperty("jdk.xml.maxXMLNameLimit", "0");

        try (OPCPackage pkg = OPCPackage.open(inPath.toFile());
             SXSSFWorkbook outWb = new SXSSFWorkbook(100)) {

            outWb.setCompressTempFiles(true);

            XSSFReader reader = new XSSFReader(pkg);
            StylesTable styles = reader.getStylesTable();
            ReadOnlySharedStringsTable sst = new ReadOnlySharedStringsTable(pkg);
            XSSFReader.SheetIterator it = (XSSFReader.SheetIterator) reader.getSheetsData();

            while (it.hasNext()) {
                try (InputStream sheetStream = it.next()) {
                    String sheetName = it.getSheetName();
                    if (sheetName == null || sheetName.isBlank()) sheetName = "Sheet";
                    Sheet outSheet = outWb.createSheet(sheetName);

                    List<String> rowBuf = new ArrayList<>();

                    XSSFSheetXMLHandler.SheetContentsHandler handler = new XSSFSheetXMLHandler.SheetContentsHandler() {
                        @Override
                        public void startRow(int rowNum) { rowBuf.clear(); }

                        @Override
                        public void endRow(int rowNum) {
                            Row r = outSheet.createRow(rowNum);
                            for (int c = 0; c < rowBuf.size(); c++) {
                                String v = rowBuf.get(c);
                                if (v != null) {
                                    r.createCell(c, CellType.STRING).setCellValue(clean(v));
                                }
                            }
                        }

                        @Override
                        public void cell(String cellRef, String formattedValue, XSSFComment comment) {
                            int col = columnIndex(cellRef);
                            while (rowBuf.size() <= col) rowBuf.add(null);
                            rowBuf.set(col, formattedValue);
                        }

                        @Override
                        public void headerFooter(String text, boolean isHeader, String tagName) {}

                        private int columnIndex(String ref) {
                            int col = 0;
                            for (int i = 0; i < ref.length(); i++) {
                                char ch = ref.charAt(i);
                                if (ch >= 'A' && ch <= 'Z') col = col * 26 + (ch - 'A' + 1);
                                else if (ch >= 'a' && ch <= 'z') col = col * 26 + (ch - 'a' + 1);
                                else break;
                            }
                            return col - 1;
                        }
                    };

                    SAXParserFactory f = SAXParserFactory.newInstance();
                    f.setNamespaceAware(true);
                    SAXParser sp = f.newSAXParser();
                    XMLReader xr = sp.getXMLReader();

                    DataFormatter fmt = new DataFormatter(Locale.US);
                    XSSFSheetXMLHandler xh = new XSSFSheetXMLHandler(styles, null, sst, handler, fmt, false);
                    xr.setContentHandler(xh);
                    xr.parse(new InputSource(sheetStream));
                }
            }

            try (OutputStream out = Files.newOutputStream(outPath,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
                outWb.write(out);
            }
            outWb.dispose();
        }

        return outPath;
    }
}


package com.logitrack.engine;

import com.logitrack.model.Parcel;
import com.logitrack.model.PriorityLevel;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Dependency-free Excel (.xlsx) and CSV parcel importer/exporter using built-in
 * Java SE ZIP and XML parsers (zero external JAR dependencies or {@code java.util} collections).
 */
public final class ExcelParcelImporter {

    private ExcelParcelImporter() {
    }

    /**
     * Parsed preview row produced when loading an Excel or CSV sheet.
     */
    public static class ImportedRow {
        private final int rowNumber;
        private final Parcel parcel;
        private final boolean valid;
        private final String note;

        public ImportedRow(int rowNumber, Parcel parcel, boolean valid, String note) {
            this.rowNumber = rowNumber;
            this.parcel = parcel;
            this.valid = valid;
            this.note = note;
        }

        public int getRowNumber() {
            return rowNumber;
        }

        public Parcel getParcel() {
            return parcel;
        }

        public boolean isValid() {
            return valid;
        }

        public String getNote() {
            return note;
        }
    }

    /**
     * Complete parsed workbook preview containing valid and skipped rows.
     */
    public static class ImportPreview {
        private final ImportedRow[] rows;
        private final int validCount;
        private final int invalidCount;
        private final String sourceDescription;

        public ImportPreview(ImportedRow[] rows, int validCount, int invalidCount, String sourceDescription) {
            this.rows = rows;
            this.validCount = validCount;
            this.invalidCount = invalidCount;
            this.sourceDescription = sourceDescription;
        }

        public ImportedRow[] getRows() {
            return rows;
        }

        public int getValidCount() {
            return validCount;
        }

        public int getInvalidCount() {
            return invalidCount;
        }

        public String getSourceDescription() {
            return sourceDescription;
        }

        public Parcel[] extractValidParcels() {
            Parcel[] validParcels = new Parcel[validCount];
            int idx = 0;
            for (int i = 0; i < rows.length; i++) {
                if (rows[i].isValid() && rows[i].getParcel() != null) {
                    validParcels[idx++] = rows[i].getParcel();
                }
            }
            return validParcels;
        }
    }

    /**
     * Reads an {@code .xlsx} or {@code .csv} spreadsheet into an {@link ImportPreview}.
     */
    public static ImportPreview parseFile(File file) throws Exception {
        if (file == null || !file.exists() || !file.isFile()) {
            throw new IOException("Selected spreadsheet file does not exist.");
        }
        String lower = file.getName().toLowerCase();
        String[][] rawGrid;
        if (lower.endsWith(".xlsx")) {
            rawGrid = readXlsxGrid(file);
        } else if (lower.endsWith(".csv")) {
            rawGrid = readCsvGrid(file);
        } else {
            throw new IllegalArgumentException("Unsupported format. Please choose an .xlsx or .csv file.");
        }
        return mapGridToPreview(rawGrid, file.getName());
    }

    /**
     * Writes a standards-compliant sample {@code .xlsx} workbook populated with demo shipments
     * that opens cleanly in Excel and imports directly into LogiTrack.
     */
    public static void writeSampleWorkbook(File targetFile) throws IOException {
        String[][] rows = {
                {"Tracking ID", "Cargo Item", "Recipient", "Zone", "Weight (kg)", "Priority"},
                {"5000", "Apparel", "Amina Rahman", "Zone-B", "4.20", "STANDARD"},
                {"3000", "Medical Supplies", "Dr. Tariq Hasan", "Zone-A", "1.80", "CRITICAL"},
                {"7000", "Electronics", "Nadia Islam", "Zone-C", "6.50", "EXPRESS"},
                {"2000", "Documents", "Kamrul Chowdhury", "Zone-A", "2.40", "STANDARD"},
                {"4000", "Cold-Chain Serum", "Square Hospital", "Zone-A", "0.95", "CRITICAL"},
                {"6000", "Hardware Kit", "Rafiul Karim", "Zone-D", "8.10", "STANDARD"},
                {"8000", "Server Blade", "Farhana Ahmed", "Zone-B", "3.15", "EXPRESS"},
                {"1500", "Lab Diagnostics", "City Lab Diagnostics", "Zone-C", "1.25", "CRITICAL"},
                {"6500", "Courier Pouch", "Zayed Mahmud", "Zone-B", "5.00", "EXPRESS"},
                {"4412", "Surgical Instruments", "Apollo Diagnostics", "Zone-A", "2.10", "URGENT"}
        };

        File parent = targetFile.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(targetFile))) {
            writeZipEntry(zos, "[Content_Types].xml",
                    "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                            + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                            + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                            + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                            + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                            + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                            + "</Types>");

            writeZipEntry(zos, "_rels/.rels",
                    "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                            + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                            + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                            + "</Relationships>");

            writeZipEntry(zos, "xl/workbook.xml",
                    "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                            + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                            + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                            + "<sheets><sheet name=\"LogiTrack Parcels\" sheetId=\"1\" r:id=\"rId1\"/></sheets>"
                            + "</workbook>");

            writeZipEntry(zos, "xl/_rels/workbook.xml.rels",
                    "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                            + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                            + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                            + "</Relationships>");

            StringBuilder sheetXml = new StringBuilder();
            sheetXml.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
            sheetXml.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>");
            for (int r = 0; r < rows.length; r++) {
                int rowNum = r + 1;
                sheetXml.append("<row r=\"").append(rowNum).append("\">");
                for (int c = 0; c < rows[r].length; c++) {
                    String ref = toCellRef(c, rowNum);
                    String val = rows[r][c];
                    boolean numeric = r > 0 && (c == 0 || c == 4);
                    if (numeric) {
                        sheetXml.append("<c r=\"").append(ref).append("\"><v>")
                                .append(escapeXml(val)).append("</v></c>");
                    } else {
                        sheetXml.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"><is><t>")
                                .append(escapeXml(val)).append("</t></is></c>");
                    }
                }
                sheetXml.append("</row>");
            }
            sheetXml.append("</sheetData></worksheet>");
            writeZipEntry(zos, "xl/worksheets/sheet1.xml", sheetXml.toString());
        }
    }

    private static void writeZipEntry(ZipOutputStream zos, String name, String content) throws IOException {
        zos.putNextEntry(new ZipEntry(name));
        zos.write(content.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }

    private static String toCellRef(int colIndex, int rowNum) {
        StringBuilder col = new StringBuilder();
        int n = colIndex + 1;
        while (n > 0) {
            int rem = (n - 1) % 26;
            col.insert(0, (char) ('A' + rem));
            n = (n - 1) / 26;
        }
        return col.toString() + rowNum;
    }

    private static String escapeXml(String s) {
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    private static String[][] readXlsxGrid(File file) throws Exception {
        try (ZipFile zip = new ZipFile(file)) {
            String[] sharedStrings = readSharedStrings(zip);
            String sheetPath = resolveFirstSheetPath(zip);
            ZipEntry sheetEntry = zip.getEntry(sheetPath);
            if (sheetEntry == null) {
                sheetEntry = zip.getEntry("xl/worksheets/sheet1.xml");
            }
            if (sheetEntry == null) {
                throw new IOException("No worksheet found inside Excel workbook.");
            }

            Document doc = parseXmlSecure(zip.getInputStream(sheetEntry));
            NodeList rowNodes = doc.getElementsByTagName("row");
            String[][] grid = new String[rowNodes.getLength()][];
            int nonEmptyCount = 0;

            for (int i = 0; i < rowNodes.getLength(); i++) {
                Element rowEl = (Element) rowNodes.item(i);
                NodeList cellNodes = rowEl.getElementsByTagName("c");
                String[] rowCells = new String[16];
                int maxCol = -1;
                boolean rowHasContent = false;

                for (int j = 0; j < cellNodes.getLength(); j++) {
                    Element cellEl = (Element) cellNodes.item(j);
                    String ref = cellEl.getAttribute("r");
                    int colIdx = parseColumnIndex(ref, j);
                    if (colIdx >= rowCells.length) {
                        rowCells = growStringArray(rowCells, colIdx + 4);
                    }

                    String cellVal = extractCellValue(cellEl, sharedStrings);
                    rowCells[colIdx] = cellVal;
                    if (colIdx > maxCol) {
                        maxCol = colIdx;
                    }
                    if (!cellVal.isEmpty()) {
                        rowHasContent = true;
                    }
                }

                if (rowHasContent && maxCol >= 0) {
                    String[] trimmed = new String[maxCol + 1];
                    for (int k = 0; k <= maxCol; k++) {
                        trimmed[k] = rowCells[k] == null ? "" : rowCells[k].trim();
                    }
                    grid[nonEmptyCount++] = trimmed;
                }
            }

            String[][] result = new String[nonEmptyCount][];
            for (int i = 0; i < nonEmptyCount; i++) {
                result[i] = grid[i];
            }
            return result;
        }
    }

    private static String[] readSharedStrings(ZipFile zip) throws Exception {
        ZipEntry sstEntry = zip.getEntry("xl/sharedStrings.xml");
        if (sstEntry == null) {
            return new String[0];
        }
        Document doc = parseXmlSecure(zip.getInputStream(sstEntry));
        NodeList siNodes = doc.getElementsByTagName("si");
        String[] strings = new String[siNodes.getLength()];
        for (int i = 0; i < siNodes.getLength(); i++) {
            Element si = (Element) siNodes.item(i);
            NodeList tNodes = si.getElementsByTagName("t");
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < tNodes.getLength(); j++) {
                sb.append(tNodes.item(j).getTextContent());
            }
            strings[i] = sb.toString();
        }
        return strings;
    }

    private static String resolveFirstSheetPath(ZipFile zip) {
        try {
            ZipEntry wbEntry = zip.getEntry("xl/workbook.xml");
            ZipEntry relsEntry = zip.getEntry("xl/_rels/workbook.xml.rels");
            if (wbEntry == null || relsEntry == null) {
                return "xl/worksheets/sheet1.xml";
            }
            Document wbDoc = parseXmlSecure(zip.getInputStream(wbEntry));
            NodeList sheets = wbDoc.getElementsByTagName("sheet");
            if (sheets.getLength() == 0) {
                return "xl/worksheets/sheet1.xml";
            }
            Element firstSheet = (Element) sheets.item(0);
            String targetRelId = firstSheet.getAttribute("r:id");
            if (targetRelId == null || targetRelId.isEmpty()) {
                return "xl/worksheets/sheet1.xml";
            }

            Document relsDoc = parseXmlSecure(zip.getInputStream(relsEntry));
            NodeList rels = relsDoc.getElementsByTagName("Relationship");
            for (int i = 0; i < rels.getLength(); i++) {
                Element rel = (Element) rels.item(i);
                if (targetRelId.equals(rel.getAttribute("Id"))) {
                    String target = rel.getAttribute("Target").replace('\\', '/');
                    if (target.startsWith("/")) {
                        target = target.substring(1);
                    }
                    if (!target.startsWith("xl/")) {
                        target = "xl/" + target;
                    }
                    return target;
                }
            }
        } catch (Exception ignored) {
        }
        return "xl/worksheets/sheet1.xml";
    }

    private static String extractCellValue(Element cellEl, String[] sharedStrings) {
        String type = cellEl.getAttribute("t");
        if ("inlineStr".equals(type)) {
            NodeList tNodes = cellEl.getElementsByTagName("t");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < tNodes.getLength(); i++) {
                sb.append(tNodes.item(i).getTextContent());
            }
            return sb.toString().trim();
        }

        NodeList vNodes = cellEl.getElementsByTagName("v");
        if (vNodes.getLength() == 0) {
            return "";
        }
        String raw = vNodes.item(0).getTextContent();
        if (raw == null) {
            return "";
        }
        raw = raw.trim();

        if ("s".equals(type)) {
            try {
                int idx = Integer.parseInt(raw);
                if (idx >= 0 && idx < sharedStrings.length) {
                    return sharedStrings[idx].trim();
                }
            } catch (NumberFormatException ignored) {
            }
            return "";
        }
        if ("b".equals(type)) {
            return "1".equals(raw) ? "TRUE" : "FALSE";
        }
        return raw;
    }

    private static int parseColumnIndex(String cellRef, int fallback) {
        if (cellRef == null || cellRef.isEmpty()) {
            return fallback;
        }
        int col = 0;
        boolean foundLetter = false;
        for (int i = 0; i < cellRef.length(); i++) {
            char ch = cellRef.charAt(i);
            if (ch >= 'A' && ch <= 'Z') {
                col = col * 26 + (ch - 'A' + 1);
                foundLetter = true;
            } else if (ch >= 'a' && ch <= 'z') {
                col = col * 26 + (ch - 'a' + 1);
                foundLetter = true;
            } else {
                break;
            }
        }
        return foundLetter ? (col - 1) : fallback;
    }

    private static Document parseXmlSecure(InputStream is) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setExpandEntityReferences(false);
        DocumentBuilder builder = factory.newDocumentBuilder();
        return builder.parse(is);
    }

    private static String[][] readCsvGrid(File file) throws IOException {
        String[][] grid = new String[64][];
        int count = 0;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (count == 0 && !line.isEmpty() && line.charAt(0) == '\uFEFF') {
                    line = line.substring(1);
                }
                if (line.trim().isEmpty()) {
                    continue;
                }
                if (count == grid.length) {
                    String[][] grown = new String[grid.length * 2][];
                    for (int i = 0; i < count; i++) {
                        grown[i] = grid[i];
                    }
                    grid = grown;
                }
                grid[count++] = parseCsvLine(line);
            }
        }
        String[][] trimmed = new String[count][];
        for (int i = 0; i < count; i++) {
            trimmed[i] = grid[i];
        }
        return trimmed;
    }

    private static String[] parseCsvLine(String line) {
        String[] fields = new String[16];
        int count = 0;
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == ',' && !inQuotes) {
                if (count == fields.length) {
                    fields = growStringArray(fields, fields.length * 2);
                }
                fields[count++] = current.toString().trim();
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        if (count == fields.length) {
            fields = growStringArray(fields, fields.length * 2);
        }
        fields[count++] = current.toString().trim();

        String[] result = new String[count];
        for (int i = 0; i < count; i++) {
            result[i] = fields[i];
        }
        return result;
    }

    private static ImportPreview mapGridToPreview(String[][] grid, String sourceName) {
        if (grid.length == 0) {
            return new ImportPreview(new ImportedRow[0], 0, 0, sourceName);
        }

        int idCol = -1;
        int cargoCol = -1;
        int recipientCol = -1;
        int zoneCol = -1;
        int weightCol = -1;
        int priorityCol = -1;

        String[] firstRow = grid[0];
        for (int c = 0; c < firstRow.length; c++) {
            String norm = normalizeHeader(firstRow[c]);
            if (norm.contains("tracking") || norm.equals("id") || norm.equals("packageid") || norm.equals("parcelid") || norm.equals("pkg")) {
                idCol = c;
            } else if (norm.contains("cargo") || norm.contains("item") || norm.contains("description") || norm.contains("product")) {
                cargoCol = c;
            } else if (norm.contains("recipient") || norm.contains("customer") || norm.equals("name")) {
                recipientCol = c;
            } else if (norm.contains("zone") || norm.contains("area") || norm.contains("destination")) {
                zoneCol = c;
            } else if (norm.contains("weight") || norm.equals("kg")) {
                weightCol = c;
            } else if (norm.contains("priority") || norm.contains("urgency") || norm.contains("speed")) {
                priorityCol = c;
            }
        }

        int startRow = 1;
        boolean headerMatched = idCol >= 0 || recipientCol >= 0 || weightCol >= 0;
        if (!headerMatched) {
            // Support headerless sheets arranged in standard 6-column order
            startRow = 0;
            idCol = 0;
            cargoCol = 1;
            recipientCol = 2;
            zoneCol = 3;
            weightCol = 4;
            priorityCol = 5;
        }

        ImportedRow[] parsedRows = new ImportedRow[Math.max(0, grid.length - startRow)];
        int validCount = 0;
        int invalidCount = 0;

        for (int r = startRow; r < grid.length; r++) {
            String[] row = grid[r];
            int excelRowNum = r + 1;
            try {
                String rawId = getCell(row, idCol);
                int trackingId = parseTrackingId(rawId);
                if (trackingId <= 0) {
                    throw new IllegalArgumentException("Invalid tracking ID \"" + rawId + "\"");
                }

                String cargo = getCell(row, cargoCol);
                if (cargo.isEmpty()) {
                    cargo = Parcel.DEFAULT_CARGO_ITEM;
                }
                String recipient = getCell(row, recipientCol);
                if (recipient.isEmpty()) {
                    throw new IllegalArgumentException("Recipient name missing");
                }
                String zone = getCell(row, zoneCol);
                if (zone.isEmpty()) {
                    zone = "Zone-A";
                }
                String rawWeight = getCell(row, weightCol).toLowerCase().replace("kg", "").trim();
                double weight = Double.parseDouble(rawWeight);

                PriorityLevel priority = parsePriority(getCell(row, priorityCol));
                Parcel parcel = new Parcel(trackingId, recipient, cargo, zone, weight, priority);
                parsedRows[r - startRow] = new ImportedRow(excelRowNum, parcel, true, "Ready to import");
                validCount++;
            } catch (Exception ex) {
                parsedRows[r - startRow] = new ImportedRow(excelRowNum, null, false, ex.getMessage());
                invalidCount++;
            }
        }

        return new ImportPreview(parsedRows, validCount, invalidCount, sourceName);
    }

    private static String normalizeHeader(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char ch = Character.toLowerCase(raw.charAt(i));
            if (Character.isLetterOrDigit(ch)) {
                sb.append(ch);
            }
        }
        return sb.toString();
    }

    private static String getCell(String[] row, int col) {
        if (row == null || col < 0 || col >= row.length || row[col] == null) {
            return "";
        }
        return row[col].trim();
    }

    private static int parseTrackingId(String raw) {
        if (raw == null) {
            return -1;
        }
        String cleaned = raw.trim().toUpperCase();
        if (cleaned.startsWith("PKG-")) {
            cleaned = cleaned.substring(4).trim();
        } else if (cleaned.startsWith("#")) {
            cleaned = cleaned.substring(1).trim();
        }
        if (cleaned.isEmpty()) {
            return -1;
        }
        try {
            // Handle Excel numeric formatting like "3000.0"
            double numeric = Double.parseDouble(cleaned);
            int id = (int) Math.round(numeric);
            return (Math.abs(numeric - id) < 0.0001 && id > 0) ? id : -1;
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    private static PriorityLevel parsePriority(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return PriorityLevel.STANDARD;
        }
        String upper = raw.trim().toUpperCase();
        if (upper.contains("CRIT") || upper.contains("URGENT") || upper.contains("HIGH") || "1".equals(upper)) {
            return PriorityLevel.CRITICAL;
        }
        if (upper.contains("EXP") || upper.contains("FAST") || upper.contains("MED") || "2".equals(upper)) {
            return PriorityLevel.EXPRESS;
        }
        return PriorityLevel.STANDARD;
    }

    private static String[] growStringArray(String[] arr, int newLen) {
        String[] grown = new String[newLen];
        for (int i = 0; i < arr.length; i++) {
            grown[i] = arr[i];
        }
        return grown;
    }
}

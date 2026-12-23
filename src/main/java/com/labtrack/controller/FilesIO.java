package com.labtrack.controller;

import com.google.zxing.*;
import com.google.zxing.client.j2se.*;
import com.google.zxing.common.HybridBinarizer;
import com.labtrack.dto.Row;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import javax.imageio.ImageIO;
import org.apache.commons.csv.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public class FilesIO {
  static byte[] qr(String code) throws Exception {
    var buffer = new ByteArrayOutputStream();
    MatrixToImageWriter.writeToStream(
        new MultiFormatWriter().encode(code, BarcodeFormat.QR_CODE, 300, 300), "PNG", buffer);
    return buffer.toByteArray();
  }

  static String decode(File f) throws Exception {
    var img = ImageIO.read(f);
    return new MultiFormatReader()
        .decode(new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(img))))
        .getText();
  }

  public static void export(File f, String title, List<Row> rows) throws Exception {
    var keys = new ArrayList<>(rows.getFirst().keySet());
    try (var out = Files.newOutputStream(f.toPath())) {
      if (f.getName().endsWith(".csv")) {
        try (var csv =
            new CSVPrinter(
                new OutputStreamWriter(out, java.nio.charset.StandardCharsets.UTF_8),
                CSVFormat.DEFAULT)) {
          csv.printRecord(keys);
          for (Row row : rows) csv.printRecord(keys.stream().map(row::s).toList());
        }
      } else if (f.getName().endsWith(".xlsx")) {
        try (var book = new XSSFWorkbook()) {
          var sheet = book.createSheet("LabTrack");
          var head = sheet.createRow(0);
          for (int j = 0; j < keys.size(); j++) {
            head.createCell(j).setCellValue(keys.get(j));
            sheet.setColumnWidth(j, 5500);
          }
          sheet.createFreezePane(0, 1);
          int i = 1;
          for (Row row : rows) {
            var x = sheet.createRow(i++);
            for (int j = 0; j < keys.size(); j++) x.createCell(j).setCellValue(row.s(keys.get(j)));
          }
          book.write(out);
        }
      } else
        try (var doc = new PDDocument()) {
          List<String> lines = new ArrayList<>();
          int index = 0;
          for (Row row : rows) {
            String text =
                (++index)
                    + "    "
                    + String.join(
                        "   |   ",
                        keys.stream()
                            .filter(k -> !row.s(k).isBlank())
                            .map(k -> k + " : " + row.s(k))
                            .toList());
            text = text.replaceAll("[^ -~À-ÿ·]", " ");
            for (int i = 0; i < text.length(); i += 89)
              lines.add(text.substring(i, Math.min(i + 89, text.length())));
            lines.add("");
          }
          for (int i = 0; i < lines.size(); i += 48) {
            var page = new PDPage();
            doc.addPage(page);
            try (var p = new PDPageContentStream(doc, page)) {
              p.beginText();
              p.setFont(PDType1Font.HELVETICA_BOLD, 15);
              p.newLineAtOffset(38, 748);
              p.showText(
                  "LabTrack Pro   /   "
                      + title
                      + "    "
                      + LocalDate.now()
                      + "    p. "
                      + doc.getNumberOfPages());
              p.setFont(PDType1Font.COURIER, 10);
              p.setLeading(14);
              p.newLine();
              for (String s : lines.subList(i, Math.min(i + 48, lines.size()))) {
                p.newLine();
                p.showText(s);
              }
              p.endText();
            }
          }
          doc.save(out);
        }
    }
  }
}

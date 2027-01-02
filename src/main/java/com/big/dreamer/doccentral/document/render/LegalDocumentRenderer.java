package com.big.dreamer.doccentral.document.render;

import com.big.dreamer.doccentral.document.DocumentGenerationException;
import com.big.dreamer.doccentral.document.render.LegalDocument.Section;
import com.big.dreamer.doccentral.document.render.LegalDocument.Signature;
import com.big.dreamer.doccentral.document.render.LegalDocument.Table;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xwpf.usermodel.BreakType;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
public class LegalDocumentRenderer {
    private static final String WORD_LANGUAGE = "es-SV";
    private static final float FONT_SIZE = 11;
    private static final float LINE_HEIGHT = 15;
    private static final float MARGIN = 54;

    public byte[] word(LegalDocument documentModel) {
        List<Section> sections = documentModel.sections();
        try (XWPFDocument document = new XWPFDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            document.createStyles().setSpellingLanguage(WORD_LANGUAGE);
            for (int index = 0; index < sections.size(); index++) {
                Section section = sections.get(index);
                if (index > 0 && section.newPage()) document.createParagraph().createRun().addBreak(BreakType.PAGE);
                for (String text : section.text().split("\\R", -1)) {
                    XWPFParagraph paragraph = document.createParagraph();
                    paragraph.setAlignment(ParagraphAlignment.BOTH);
                    var run = paragraph.createRun();
                    run.setLang(WORD_LANGUAGE);
                    run.setText(text);
                }
                if (section.table() != null) addWordTable(document, section.table());
                addWordSignatures(document, section.signatures());
            }
            document.write(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new DocumentGenerationException("No se pudo generar el documento Word.", exception);
        }
    }

    public byte[] pdf(LegalDocument documentModel) {
        List<Section> sections = documentModel.sections();
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PdfWriter writer = new PdfWriter(document);
            for (int index = 0; index < sections.size(); index++) {
                Section section = sections.get(index);
                if (index > 0 && section.newPage()) writer.newPage();
                for (String text : section.text().split("\\R", -1)) {
                    writer.paragraph(text);
                }
                if (section.table() != null) writer.table(section.table());
                writer.signatures(section.signatures());
            }
            writer.close();
            document.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new DocumentGenerationException("No se pudo generar el documento PDF.", exception);
        }
    }

    private void addWordTable(XWPFDocument document, Table model) {
        XWPFTable table = document.createTable(1, model.headings().size());
        table.setWidth("100%");
        table.getRow(0).setRepeatHeader(true);
        List<List<String>> rows = new ArrayList<>();
        rows.add(model.headings());
        rows.addAll(model.rows());
        for (int index = 0; index < rows.size(); index++) {
            var row = index == 0 ? table.getRow(0) : table.createRow();
            row.setCantSplitRow(true);
            for (int column = 0; column < model.headings().size(); column++) {
                var run = row.getCell(column).getParagraphs().getFirst().createRun();
                run.setLang(WORD_LANGUAGE);
                run.setBold(index == 0);
                run.setText(rows.get(index).get(column));
            }
        }
    }

    private void addWordSignatures(XWPFDocument document, List<Signature> signatures) {
        for (int offset = 0; offset < signatures.size(); offset += 2) {
            int columns = Math.min(2, signatures.size() - offset);
            XWPFTable table = document.createTable(1, columns);
            table.removeBorders();
            table.setWidth("100%");
            for (int column = 0; column < columns; column++) {
                Signature signature = signatures.get(offset + column);
                XWPFParagraph paragraph = table.getRow(0).getCell(column).getParagraphs().getFirst();
                paragraph.setAlignment(ParagraphAlignment.CENTER);
                var run = paragraph.createRun();
                run.setLang(WORD_LANGUAGE);
                run.addBreak(); run.addBreak(); run.addBreak();
                run.setText(signature.name());
                run.addBreak();
                run.setText(signature.title());
            }
        }
    }

    private static final class PdfWriter {
        private final PDDocument document;
        private final PDType1Font font = new PDType1Font(Standard14Fonts.FontName.TIMES_ROMAN);
        private final PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.TIMES_BOLD);
        private PDPageContentStream content;
        private float y;

        private PdfWriter(PDDocument document) throws IOException {
            this.document = document;
            newPage();
        }

        private void newPage() throws IOException {
            if (content != null) content.close();
            PDPage page = new PDPage(PDRectangle.LETTER);
            document.addPage(page);
            content = new PDPageContentStream(document, page);
            y = page.getMediaBox().getHeight() - MARGIN;
        }

        private void paragraph(String text) throws IOException {
            float width = PDRectangle.LETTER.getWidth() - MARGIN * 2;
            List<String> lines = wrap(text, width);
            if (lines.isEmpty()) {
                ensure(LINE_HEIGHT);
                y -= LINE_HEIGHT;
            }
            for (int index = 0; index < lines.size(); index++) {
                ensure(LINE_HEIGHT);
                String line = lines.get(index);
                int spaces = Math.max(0, line.split(" ").length - 1);
                float lineWidth = font.getStringWidth(line) / 1000 * FONT_SIZE;
                float spacing = index < lines.size() - 1 && spaces > 0 ? (width - lineWidth) / spaces : 0;
                content.beginText();
                content.setFont(font, FONT_SIZE);
                content.setWordSpacing(spacing);
                content.newLineAtOffset(MARGIN, y);
                content.showText(line);
                content.endText();
                y -= LINE_HEIGHT;
            }
        }

        private void table(Table table) throws IOException {
            float columnWidth = (PDRectangle.LETTER.getWidth() - MARGIN * 2) / table.headings().size();
            List<List<String>> header = tableLines(table.headings(), columnWidth);
            ensure(rowHeight(header) + LINE_HEIGHT);
            tableRow(header, columnWidth, bold);
            for (List<String> row : table.rows()) {
                List<List<String>> lines = tableLines(row, columnWidth);
                if (y - rowHeight(lines) < MARGIN) {
                    newPage();
                    tableRow(header, columnWidth, bold);
                }
                tableRow(lines, columnWidth, font);
            }
        }

        private List<List<String>> tableLines(List<String> cells, float columnWidth) throws IOException {
            List<List<String>> result = new ArrayList<>();
            for (String cell : cells) {
                result.add(wrap(cell, columnWidth - 10));
            }
            return result;
        }

        private float rowHeight(List<List<String>> row) {
            return row.stream().mapToInt(List::size).max().orElse(1) * LINE_HEIGHT;
        }

        private void tableRow(List<List<String>> row, float width, PDType1Font selectedFont) throws IOException {
            for (int column = 0; column < row.size(); column++) {
                float lineY = y;
                for (String line : row.get(column)) {
                    content.beginText();
                    content.setFont(selectedFont, FONT_SIZE);
                    content.setWordSpacing(0);
                    content.newLineAtOffset(MARGIN + width * column + 5, lineY);
                    content.showText(line);
                    content.endText();
                    lineY -= LINE_HEIGHT;
                }
            }
            y -= rowHeight(row);
        }

        private void signatures(List<Signature> signatures) throws IOException {
            float width = (PDRectangle.LETTER.getWidth() - MARGIN * 2) / 2;
            for (int offset = 0; offset < signatures.size(); offset += 2) {
                ensure(LINE_HEIGHT * 6);
                y -= LINE_HEIGHT * 3;
                for (int column = 0; column < Math.min(2, signatures.size() - offset); column++) {
                    Signature signature = signatures.get(offset + column);
                    centered(signature.name(), MARGIN + width * column, width, bold);
                    float nameY = y;
                    y -= LINE_HEIGHT;
                    centered(signature.title(), MARGIN + width * column, width, font);
                    y = nameY;
                }
                y -= LINE_HEIGHT * 3;
            }
        }

        private void centered(String text, float x, float width, PDType1Font selectedFont) throws IOException {
            float textWidth = selectedFont.getStringWidth(text) / 1000 * FONT_SIZE;
            content.beginText();
            content.setFont(selectedFont, FONT_SIZE);
            content.setWordSpacing(0);
            content.newLineAtOffset(x + Math.max(0, (width - textWidth) / 2), y);
            content.showText(text);
            content.endText();
        }

        private List<String> wrap(String text, float width) throws IOException {
            List<String> lines = new ArrayList<>();
            StringBuilder line = new StringBuilder();
            for (String word : text.replace('\n', ' ').split("\\s+")) {
                if (word.isBlank()) continue;
                String next = line.isEmpty() ? word : line + " " + word;
                if (font.getStringWidth(next) / 1000 * FONT_SIZE <= width) {
                    line.setLength(0); line.append(next);
                } else {
                    if (!line.isEmpty()) lines.add(line.toString());
                    line.setLength(0); line.append(word);
                }
            }
            if (!line.isEmpty()) lines.add(line.toString());
            return lines;
        }

        private void ensure(float required) throws IOException {
            if (y - required < MARGIN) newPage();
        }

        private void close() throws IOException {
            if (content != null) content.close();
        }
    }
}

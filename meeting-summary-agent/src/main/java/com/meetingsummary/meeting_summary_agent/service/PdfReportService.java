package com.meetingsummary.meeting_summary_agent.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.meetingsummary.meeting_summary_agent.model.Meeting;
import com.meetingsummary.meeting_summary_agent.model.MeetingSummary;
import com.meetingsummary.meeting_summary_agent.model.SummaryStatus;

@Service
public class PdfReportService {

    private static final float MARGIN = 50f;
    private static final float BOTTOM_MARGIN = 55f;
    private static final float BODY_FONT_SIZE = 11f;
    private static final float HEADING_FONT_SIZE = 14f;
    private static final float MAX_LINE_WIDTH = PDRectangle.A4.getWidth() - (2 * MARGIN);
    private static final String NOT_MENTIONED = "Not mentioned";

    public byte[] generateMeetingReport(Meeting meeting, MeetingSummary summary) {
        List<PdfLine> lines = new ArrayList<>();
        lines.add(PdfLine.heading("MEETING REPORT"));
        lines.add(PdfLine.blank());
        lines.add(PdfLine.body("Meeting ID: " + meeting.getId()));
        lines.add(PdfLine.body("Title: " + safeText(meeting.getTitle())));
        lines.add(PdfLine.body("Type: " + safeText(meeting.getType())));
        lines.add(PdfLine.body("Created: " + meeting.getCreatedAt()));
        lines.add(PdfLine.blank());

        if (summary != null && summary.getStatus() == SummaryStatus.COMPLETED) {
            appendSummarySections(lines, summary);
            lines.add(PdfLine.blank());
        }

        lines.add(PdfLine.heading("MEETING TRANSCRIPT"));
        addWrappedLines(lines, meeting.getContent());

        return renderPdf(lines);
    }

    public byte[] generateSummaryReport(Meeting meeting, MeetingSummary summary) {
        List<PdfLine> lines = new ArrayList<>();
        lines.add(PdfLine.heading("MEETING SUMMARY"));
        lines.add(PdfLine.blank());
        lines.add(PdfLine.body("Meeting: " + safeText(meeting.getTitle())));
        lines.add(PdfLine.body("Summary ID: " + summary.getId()));
        lines.add(PdfLine.body("Updated: " + summary.getUpdatedAt()));
        lines.add(PdfLine.blank());

        appendSummarySections(lines, summary);

        return renderPdf(lines);
    }

    private void appendSummarySections(List<PdfLine> lines, MeetingSummary summary) {
        lines.add(PdfLine.heading("SUMMARY"));
        addWrappedLines(lines, summary.getSummary());
        lines.add(PdfLine.blank());

        lines.add(PdfLine.heading("DISCUSSION POINTS"));
        addWrappedLines(lines, summary.getDiscussionPoints());
        lines.add(PdfLine.blank());

        lines.add(PdfLine.heading("DECISIONS"));
        addWrappedLines(lines, summary.getDecisions());
        lines.add(PdfLine.blank());

        lines.add(PdfLine.heading("ACTION ITEMS"));
        addWrappedLines(lines, summary.getActionItems());
    }

    private byte[] renderPdf(List<PdfLine> lines) {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            PDType1Font regularFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDType1Font boldFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDPageContentStream stream = new PDPageContentStream(document, page);
            try {
                float y = page.getMediaBox().getHeight() - MARGIN;

                for (PdfLine line : lines) {
                    if (line.text().isEmpty()) {
                        y -= 10f;
                        continue;
                    }

                    if (y < BOTTOM_MARGIN) {
                        stream.close();
                        page = new PDPage(PDRectangle.A4);
                        document.addPage(page);
                        stream = new PDPageContentStream(document, page);
                        y = page.getMediaBox().getHeight() - MARGIN;
                    }

                    stream.beginText();
                    stream.setFont(
                            line.heading() ? boldFont : regularFont,
                            line.heading() ? HEADING_FONT_SIZE : BODY_FONT_SIZE
                    );
                    stream.newLineAtOffset(MARGIN, y);
                    stream.showText(line.text());
                    stream.endText();

                    y -= line.heading() ? 22f : 16f;
                }
            } finally {
                stream.close();
            }

            document.save(output);
            return output.toByteArray();

        } catch (IOException ex) {
            throw new IllegalStateException("Unable to generate PDF document", ex);
        }
    }

    private void addWrappedLines(List<PdfLine> target, String text) {
        if (!StringUtils.hasText(text)) {
            target.add(PdfLine.body(NOT_MENTIONED));
            return;
        }

        PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        String cleaned = safeText(text);

        for (String paragraph : cleaned.split("\\R")) {
            if (paragraph.isBlank()) {
                target.add(PdfLine.blank());
                continue;
            }

            String remaining = paragraph.trim();
            while (!remaining.isEmpty()) {
                int splitIndex = findLineBreak(remaining, font);
                target.add(PdfLine.body(remaining.substring(0, splitIndex).trim()));
                remaining = remaining.substring(splitIndex).stripLeading();
            }
        }
    }

    private int findLineBreak(String text, PDType1Font font) {
        int lastSpace = -1;
        for (int i = 1; i <= text.length(); i++) {
            try {
                float width = font.getStringWidth(text.substring(0, i)) / 1000f * BODY_FONT_SIZE;
                if (width > MAX_LINE_WIDTH) {
                    return lastSpace > 0 ? lastSpace : Math.max(1, i - 1);
                }
                if (Character.isWhitespace(text.charAt(i - 1))) {
                    lastSpace = i;
                }
            } catch (IOException ex) {
                return Math.min(text.length(), 80);
            }
        }
        return text.length();
    }

    private String safeText(String value) {
        if (value == null) {
            return NOT_MENTIONED;
        }
        return value
                .replace('\u2018', '\'')
           .replace('\u2019', '\'')
                .replace('\u201C', '"')
               .replace('\u201D', '"')
                .replace('\u2013', '-')
                .replace('\u2014', '-')
                .replace('\u2022', '-')
                .replace('\t', ' ')
                .replaceAll("[^\\x20-\\x7E\\r\\n]", " ");
    }

    private record PdfLine(String text, boolean heading) {
        static PdfLine heading(String text) { return new PdfLine(text, true); }
        static PdfLine body(String text) { return new PdfLine(text, false); }
        static PdfLine blank() { return new PdfLine("", false); }
    }
}
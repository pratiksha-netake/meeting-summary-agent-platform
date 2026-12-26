package com.meetingsummary.meeting_summary_agent.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import com.meetingsummary.meeting_summary_agent.dao.MeetingRepository;
import com.meetingsummary.meeting_summary_agent.dao.MeetingSummaryRepository;
import com.meetingsummary.meeting_summary_agent.dto.MeetingDetailResponse;
import com.meetingsummary.meeting_summary_agent.dto.MeetingRequest;
import com.meetingsummary.meeting_summary_agent.dto.MeetingResponse;
import com.meetingsummary.meeting_summary_agent.exception.InvalidFileException;
import com.meetingsummary.meeting_summary_agent.exception.ResourceNotFoundException;
import com.meetingsummary.meeting_summary_agent.model.Meeting;
import com.meetingsummary.meeting_summary_agent.model.MeetingSummary;
import com.meetingsummary.meeting_summary_agent.security.CurrentUserService;

@Service
@Transactional
public class MeetingService {

    private static final Logger log = LoggerFactory.getLogger(MeetingService.class);
    private static final long MAX_FILE_SIZE = 10L * 1024L * 1024L;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("txt", "pdf", "docx");

    private final MeetingRepository meetingRepository;
    private final MeetingSummaryRepository meetingSummaryRepository;
    private final CurrentUserService currentUserService;
    private final PdfReportService pdfReportService;

    public MeetingService(
            MeetingRepository meetingRepository,
            MeetingSummaryRepository meetingSummaryRepository,
            CurrentUserService currentUserService,
            PdfReportService pdfReportService) {

        this.meetingRepository = meetingRepository;
        this.meetingSummaryRepository = meetingSummaryRepository;
        this.currentUserService = currentUserService;
        this.pdfReportService = pdfReportService;
    }

    public MeetingResponse saveMeeting(MeetingRequest request) {
        Long userId = currentUserService.getCurrentUserId();

        Meeting meeting = new Meeting(
                request.title().trim(),
                request.content().trim(),
                "MANUAL",
                userId
        );

        Meeting saved = meetingRepository.save(meeting);
        log.info("Meeting created: meetingId={}, userId={}", saved.getId(), userId);
        return toSummaryDto(saved);
    }

    @Transactional(readOnly = true)
    public MeetingDetailResponse getMeetingDetail(Long id) {
        return toDetailDto(getMeetingEntity(id));
    }

    @Transactional(readOnly = true)
    public Meeting getMeetingEntity(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Invalid meeting ID");
        }
        Long userId = currentUserService.getCurrentUserId();
        return meetingRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Meeting not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<MeetingResponse> getMeetings(String keyword) {
        Long userId = currentUserService.getCurrentUserId();

        List<Meeting> meetings = StringUtils.hasText(keyword)
                ? meetingRepository.findByUserIdAndTitleContainingIgnoreCaseOrderByCreatedAtDesc(
                        userId, keyword.trim())
                : meetingRepository.findByUserIdOrderByCreatedAtDesc(userId);

        return meetings.stream().map(this::toSummaryDto).toList();
    }

    public MeetingDetailResponse uploadTranscript(MultipartFile file) throws IOException {
        Long userId = currentUserService.getCurrentUserId();
        validateUploadedFile(file);

        String fileName = sanitizeFileName(file.getOriginalFilename());
        String extension = getExtension(fileName);
        byte[] bytes = file.getBytes();

        validateFileSignature(bytes, extension);
        String content = extractTranscript(bytes, extension);

        if (!StringUtils.hasText(content)) {
            throw new InvalidFileException("The uploaded file does not contain readable text");
        }

        Meeting meeting = new Meeting();
        meeting.setTitle(stripExtension(fileName));
        meeting.setContent(content.trim());
        meeting.setType("TRANSCRIPT");
        meeting.setFileName(fileName);
        meeting.setFileType(extension.toUpperCase(Locale.ROOT));
        meeting.setUserId(userId);

        Meeting saved = meetingRepository.save(meeting);
        log.info("Transcript uploaded: meetingId={}, userId={}, type={}", saved.getId(), userId, extension);
        return toDetailDto(saved);
    }

    public void deleteMeeting(Long id) {
        Meeting meeting = getMeetingEntity(id);
        meetingRepository.delete(meeting);
        log.info("Meeting deleted: meetingId={}", id);
    }

    @Transactional(readOnly = true)
    public byte[] generatePdf(Long id) {
        Meeting meeting = getMeetingEntity(id);
        MeetingSummary summary = meetingSummaryRepository.findByMeeting_Id(meeting.getId()).orElse(null);
        return pdfReportService.generateMeetingReport(meeting, summary);
    }

    private void validateUploadedFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Please select a non-empty file");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new InvalidFileException("File size must not exceed 10 MB");
        }
        String originalName = file.getOriginalFilename();
        if (!StringUtils.hasText(originalName)) {
            throw new InvalidFileException("Invalid file name");
        }
        String extension = getExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new InvalidFileException("Supported formats are TXT, PDF, and DOCX");
        }
    }

    private void validateFileSignature(byte[] bytes, String extension) {
        if (bytes.length == 0) {
            throw new InvalidFileException("Uploaded file is empty");
        }
        if ("pdf".equals(extension)) {
            String header = new String(bytes, 0, Math.min(bytes.length, 5), StandardCharsets.US_ASCII);
            if (!header.startsWith("%PDF-")) {
                throw new InvalidFileException("Uploaded file is not a valid PDF");
            }
        } else if ("docx".equals(extension)) {
            if (bytes.length < 4 || bytes[0] != 'P' || bytes[1] != 'K') {
                throw new InvalidFileException("Uploaded file is not a valid DOCX document");
            }
        } else if ("txt".equals(extension)) {
            for (byte b : bytes) {
                if (b == 0) {
                    throw new InvalidFileException("Invalid text file content");
                }
            }
        }
    }

    private String extractTranscript(byte[] bytes, String extension) throws IOException {
        return switch (extension) {
            case "txt" -> new String(bytes, StandardCharsets.UTF_8);
            case "pdf" -> {
                try (PDDocument document = Loader.loadPDF(bytes)) {
                    yield new PDFTextStripper().getText(document);
                }
            }
            case "docx" -> {
                try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(bytes));
                     XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
                    yield extractor.getText();
                }
            }
            default -> throw new InvalidFileException("Unsupported transcript format");
        };
    }

    private String sanitizeFileName(String originalFileName) {
        String normalized = originalFileName.replace('\\', '/');
        String baseName = normalized.substring(normalized.lastIndexOf('/') + 1);
        String sanitized = baseName.replaceAll("[^a-zA-Z0-9._ -]", "_");
        if (sanitized.isBlank() || sanitized.startsWith(".")) {
            throw new InvalidFileException("Invalid file name");
        }
        return sanitized;
    }

    private String getExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot <= 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String stripExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        String title = dot > 0 ? fileName.substring(0, dot) : fileName;
        return title.length() > 200 ? title.substring(0, 200) : title;
    }

    private MeetingResponse toSummaryDto(Meeting m) {
        return new MeetingResponse(
                m.getId(), m.getTitle(), m.getType(), m.getFileName(), m.getFileType(), m.getCreatedAt()
        );
    }

    private MeetingDetailResponse toDetailDto(Meeting m) {
        return new MeetingDetailResponse(
                m.getId(), m.getTitle(), m.getContent(), m.getType(), m.getFileName(), m.getFileType(), m.getCreatedAt()
        );
    }
}
package com.mbevents._mb_events.service.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.mbevents._mb_events.entity.AuditLogEntry;
import com.mbevents._mb_events.entity.Event;
import com.mbevents._mb_events.entity.RefundRequest;
import com.mbevents._mb_events.entity.User;
import com.mbevents._mb_events.exception.ValidationException;
import com.mbevents._mb_events.repository.AuditLogRepository;
import com.mbevents._mb_events.repository.EventRepository;
import com.mbevents._mb_events.repository.RefundRequestRepository;
import com.mbevents._mb_events.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReportExportService {

    public static final String CONTENT_TYPE_PDF = MediaType.APPLICATION_PDF_VALUE;
    public static final String CONTENT_TYPE_EXCEL =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_INSTANT;
    private static final DateTimeFormatter FILENAME_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().findAndRegisterModules();

    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final RefundRequestRepository refundRequestRepository;
    private final AuditLogRepository auditLogRepository;

    public record ExportFile(byte[] content, String contentType, String filename) {
    }

    @Transactional(readOnly = true)
    public ExportFile export(String type, String format) {
        ReportType reportType = parseType(type);
        ReportFormat reportFormat = parseFormat(format);

        String date = LocalDate.now(ZoneOffset.UTC).format(FILENAME_DATE);
        String ext = reportFormat == ReportFormat.PDF ? "pdf" : "xlsx";
        String filename = "3mb-" + reportType.name().toLowerCase(Locale.ROOT) + "-" + date + "." + ext;

        byte[] content = switch (reportFormat) {
            case PDF -> buildPdf(reportType);
            case EXCEL -> buildExcel(reportType);
        };

        String contentType = reportFormat == ReportFormat.PDF ? CONTENT_TYPE_PDF : CONTENT_TYPE_EXCEL;
        return new ExportFile(content, contentType, filename);
    }

    private byte[] buildPdf(ReportType type) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate(), 24, 24, 24, 24);
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14);
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8);
            Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 7);

            document.add(new Paragraph("3MB Events — " + type.title + " export", titleFont));
            document.add(new Paragraph("Generated at " + Instant.now(), cellFont));
            document.add(new Paragraph(" "));

            String[] headers = type.headers;
            PdfPTable table = new PdfPTable(headers.length);
            table.setWidthPercentage(100);
            for (String header : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(header, headerFont));
                cell.setBackgroundColor(new Color(230, 230, 230));
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
            }

            List<String[]> rows = loadRows(type);
            for (String[] row : rows) {
                for (String value : row) {
                    table.addCell(new Phrase(nullToEmpty(value), cellFont));
                }
            }

            document.add(table);
            document.close();
            return out.toByteArray();
        } catch (DocumentException | IOException e) {
            throw new IllegalStateException("Failed to generate PDF report", e);
        }
    }

    private byte[] buildExcel(ReportType type) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(type.title);
            CellStyle headerStyle = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < type.headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(type.headers[i]);
                cell.setCellStyle(headerStyle);
            }

            List<String[]> rows = loadRows(type);
            for (int r = 0; r < rows.size(); r++) {
                Row row = sheet.createRow(r + 1);
                String[] values = rows.get(r);
                for (int c = 0; c < values.length; c++) {
                    row.createCell(c).setCellValue(nullToEmpty(values[c]));
                }
            }

            for (int i = 0; i < type.headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to generate Excel report", e);
        }
    }

    private List<String[]> loadRows(ReportType type) {
        return switch (type) {
            case USERS -> userRepository.findAll().stream().map(this::userRow).toList();
            case EVENTS -> eventRepository.findAll().stream().map(this::eventRow).toList();
            case REFUNDS -> refundRequestRepository.findAll().stream().map(this::refundRow).toList();
            case AUDIT -> auditLogRepository.findAll().stream().map(this::auditRow).toList();
        };
    }

    private String[] userRow(User u) {
        return new String[]{
                str(u.getId()),
                u.getEmail(),
                u.getFirstName(),
                u.getLastName(),
                enumName(u.getRole()),
                enumName(u.getStatus()),
                u.getOrganization(),
                u.getPhone(),
                formatInstant(u.getCreatedAt()),
                formatInstant(u.getLastLoginAt())
        };
    }

    private String[] eventRow(Event e) {
        return new String[]{
                str(e.getId()),
                e.getSlug(),
                e.getTitle(),
                enumName(e.getStatus()),
                e.getCity(),
                e.getCapacity() == null ? "" : e.getCapacity().toString(),
                enumName(e.getVisibility()),
                e.getPriceFrom() == null ? "" : e.getPriceFrom().toPlainString(),
                String.valueOf(e.isFree()),
                organizerName(e.getOrganizer()),
                formatInstant(e.getStartAt()),
                formatInstant(e.getEndAt()),
                formatInstant(e.getCreatedAt())
        };
    }

    private String[] refundRow(RefundRequest r) {
        return new String[]{
                str(r.getId()),
                r.getEvent() == null ? "" : str(r.getEvent().getId()),
                r.getRegistration() == null ? "" : r.getRegistration().getParticipantEmail(),
                r.getAmount() == null ? "" : r.getAmount().toPlainString(),
                r.getCurrency(),
                r.getReason(),
                enumName(r.getStatus()),
                formatInstant(r.getRequestedAt()),
                formatInstant(r.getProcessedAt()),
                r.getAdminNote()
        };
    }

    private String[] auditRow(AuditLogEntry a) {
        return new String[]{
                str(a.getId()),
                a.getActorName(),
                a.getAction(),
                a.getTargetType(),
                a.getTargetId(),
                formatInstant(a.getCreatedAt()),
                metadataJson(a.getMetadata())
        };
    }

    private String organizerName(User organizer) {
        if (organizer == null) {
            return "";
        }
        if (organizer.getOrganization() != null && !organizer.getOrganization().isBlank()) {
            return organizer.getOrganization();
        }
        String first = organizer.getFirstName() == null ? "" : organizer.getFirstName();
        String last = organizer.getLastName() == null ? "" : organizer.getLastName();
        return (first + " " + last).trim();
    }

    private String metadataJson(Map<String, Object> metadata) {
        if (metadata == null || metadata.isEmpty()) {
            return "";
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(metadata);
        } catch (IOException e) {
            return metadata.toString();
        }
    }

    private ReportType parseType(String type) {
        if (type == null) {
            throw new ValidationException("Invalid report type", "INVALID_REPORT_TYPE");
        }
        try {
            return ReportType.valueOf(type.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ValidationException(
                    "Invalid report type. Expected: users, events, refunds, audit",
                    "INVALID_REPORT_TYPE");
        }
    }

    private ReportFormat parseFormat(String format) {
        if (format == null) {
            throw new ValidationException("Invalid report format", "INVALID_REPORT_FORMAT");
        }
        String normalized = format.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "pdf" -> ReportFormat.PDF;
            case "excel", "xlsx" -> ReportFormat.EXCEL;
            default -> throw new ValidationException(
                    "Invalid report format. Expected: pdf or excel",
                    "INVALID_REPORT_FORMAT");
        };
    }

    private static String formatInstant(Instant value) {
        return value == null ? "" : ISO.format(value);
    }

    private static String str(Object value) {
        return value == null ? "" : value.toString();
    }

    private static String enumName(Enum<?> value) {
        return value == null ? "" : value.name();
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private enum ReportFormat {
        PDF, EXCEL
    }

    private enum ReportType {
        USERS("Users", new String[]{
                "id", "email", "firstName", "lastName", "role", "status",
                "organization", "phone", "createdAt", "lastLoginAt"
        }),
        EVENTS("Events", new String[]{
                "id", "slug", "title", "status", "city", "capacity", "visibility",
                "priceFrom", "isFree", "organizerName", "startAt", "endAt", "createdAt"
        }),
        REFUNDS("Refunds", new String[]{
                "id", "eventId", "participantEmail", "amount", "currency", "reason",
                "status", "requestedAt", "processedAt", "adminNote"
        }),
        AUDIT("Audit", new String[]{
                "id", "actorName", "action", "targetType", "targetId", "createdAt", "metadata"
        });

        private final String title;
        private final String[] headers;

        ReportType(String title, String[] headers) {
            this.title = title;
            this.headers = headers;
        }
    }
}

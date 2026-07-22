package com.mbevents._mb_events.service.ticket;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.mbevents._mb_events.entity.Event;
import com.mbevents._mb_events.entity.Registration;
import com.mbevents._mb_events.entity.Ticket;
import com.mbevents._mb_events.entity.User;
import com.mbevents._mb_events.entity.Venue;
import com.mbevents._mb_events.mapper.TicketMapper;
import com.mbevents._mb_events.util.QrCodeGenerator;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Single-page ticket PDF — sober white layout matching product design tokens.
 */
@Service
@RequiredArgsConstructor
public class TicketPdfService {

    private static final Color BG = Color.WHITE;
    private static final Color TEXT = new Color(0x11, 0x18, 0x27);
    private static final Color TEXT_SECONDARY = new Color(0x6B, 0x72, 0x80);
    private static final Color BORDER = new Color(0xE5, 0xE7, 0xEB);
    private static final Color ACCENT = new Color(0x53, 0xB2, 0x9A);

    /** One-page ticket size (fits all content without overflow). */
    private static final Rectangle PAGE = new Rectangle(480, 640);

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH).withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("HH:mm", Locale.FRENCH).withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter ISSUED_FMT =
            DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", Locale.FRENCH).withZone(ZoneId.systemDefault());

    private final QrCodeGenerator qrCodeGenerator;
    private final TicketMapper ticketMapper;

    private BaseFont interRegular;
    private BaseFont interSemiBold;
    private BaseFont interBold;

    @PostConstruct
    void loadFonts() {
        interRegular = loadFont("/fonts/Inter-Regular.ttf");
        interSemiBold = loadFont("/fonts/Inter-SemiBold.ttf");
        interBold = loadFont("/fonts/Inter-Bold.ttf");
    }

    public byte[] generate(Registration registration, Event event, List<Ticket> tickets) {
        if (tickets == null || tickets.isEmpty()) {
            throw new IllegalArgumentException("At least one ticket is required");
        }
        Ticket ticket = tickets.get(0);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PAGE, 32, 32, 28, 24);
            PdfWriter writer = PdfWriter.getInstance(document, out);
            writer.setStrictImageSequence(true);
            document.open();

            PdfPTable content = buildContent(registration, event, ticket);
            content.setKeepTogether(true);
            document.add(content);

            document.close();
            return out.toByteArray();
        } catch (DocumentException | IOException ex) {
            throw new IllegalStateException("Unable to generate ticket PDF", ex);
        }
    }

    public String fileName(Event event, Registration registration) {
        String eventPart = slug(event.getTitle());
        String namePart = slug(registration.getParticipantFirstName() + "-" + registration.getParticipantLastName());
        return "billet-" + eventPart + "-" + namePart + ".pdf";
    }

    private PdfPTable buildContent(Registration registration, Event event, Ticket ticket)
            throws DocumentException, IOException {
        PdfPTable root = new PdfPTable(1);
        root.setWidthPercentage(100);
        root.setSplitLate(false);
        root.setSplitRows(false);

        // Event title
        PdfPCell titleCell = new PdfPCell(new Phrase(nullToEmpty(event.getTitle()), font(interBold, 22, TEXT)));
        titleCell.setBorder(Rectangle.NO_BORDER);
        titleCell.setBackgroundColor(BG);
        titleCell.setPadding(0);
        titleCell.setPaddingBottom(10);
        root.addCell(titleCell);

        root.addCell(accentLine());

        // Participant | Ticket
        root.addCell(twoCol(
                field("Participant", participantFullName(registration)),
                field("Ticket", ticketTypeValue(ticket))));

        // Date | Heure
        root.addCell(twoCol(
                field("Date", formatDate(event)),
                field("Heure", formatTime(event))));

        // Lieu | Organisateur
        root.addCell(twoCol(
                field("Lieu", formatLieu(event)),
                field("Organisateur", resolveOrganizerName(event))));

        root.addCell(hairline());

        // QR + meta side by side (saves vertical space → one page)
        root.addCell(qrAndMeta(ticket));

        return root;
    }

    private String ticketTypeValue(Ticket ticket) {
        String typeName = ticket.getTicketType() != null ? ticket.getTicketType().getName() : "";
        if (!StringUtils.hasText(typeName)) {
            typeName = "Standard";
        }
        if (StringUtils.hasText(ticket.getSeatLabel())) {
            return typeName + " · Place " + ticket.getSeatLabel();
        }
        return typeName;
    }

    private PdfPCell twoCol(PdfPCell left, PdfPCell right) throws DocumentException {
        PdfPTable row = new PdfPTable(2);
        row.setWidthPercentage(100);
        row.setWidths(new float[]{1f, 1f});
        left.setPaddingRight(12);
        right.setPaddingLeft(4);
        row.addCell(left);
        row.addCell(right);

        PdfPCell wrap = new PdfPCell(row);
        wrap.setBorder(Rectangle.NO_BORDER);
        wrap.setPadding(0);
        return wrap;
    }

    private PdfPCell field(String label, String value) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(0);
        cell.setPaddingBottom(12);

        Paragraph lab = new Paragraph(label, font(interRegular, 10, TEXT_SECONDARY));
        lab.setSpacingAfter(2);
        cell.addElement(lab);

        Paragraph val = new Paragraph(nullToEmpty(value), font(interSemiBold, 14, TEXT));
        cell.addElement(val);
        return cell;
    }

    private PdfPCell qrAndMeta(Ticket ticket) throws IOException, DocumentException {
        PdfPTable row = new PdfPTable(2);
        row.setWidthPercentage(100);
        row.setWidths(new float[]{1f, 1.15f});

        // QR
        PdfPCell qrCell = new PdfPCell();
        qrCell.setBorder(Rectangle.NO_BORDER);
        qrCell.setPadding(0);
        qrCell.setPaddingTop(4);
        qrCell.setHorizontalAlignment(Element.ALIGN_LEFT);
        qrCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        String qrUrl = ticketMapper.toResponse(ticket).publicQrUrl();
        Image qr = Image.getInstance(qrCodeGenerator.toPng(qrUrl));
        qr.scaleAbsolute(118, 118);
        qr.setAlignment(Element.ALIGN_LEFT);
        qrCell.addElement(qr);

        // Meta
        PdfPCell metaCell = new PdfPCell();
        metaCell.setBorder(Rectangle.NO_BORDER);
        metaCell.setPadding(0);
        metaCell.setPaddingLeft(16);
        metaCell.setPaddingTop(18);
        metaCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        metaCell.addElement(metaBlock("ID Ticket", shortTicketId(ticket)));
        metaCell.addElement(metaBlock("Émission", formatIssued(ticket)));

        Paragraph powered = new Paragraph();
        powered.setSpacingBefore(14);
        powered.add(new Phrase("Powered by ", font(interRegular, 9, TEXT_SECONDARY)));
        powered.add(new Phrase("3MB Events", font(interSemiBold, 9, ACCENT)));
        metaCell.addElement(powered);

        row.addCell(qrCell);
        row.addCell(metaCell);

        PdfPCell wrap = new PdfPCell(row);
        wrap.setBorder(Rectangle.NO_BORDER);
        wrap.setPadding(0);
        wrap.setPaddingTop(4);
        return wrap;
    }

    private Paragraph metaBlock(String label, String value) {
        Paragraph p = new Paragraph();
        p.setSpacingAfter(8);
        p.add(new Phrase(label + "\n", font(interRegular, 10, TEXT_SECONDARY)));
        p.add(new Phrase(nullToEmpty(value), font(interSemiBold, 12, TEXT)));
        return p;
    }

    private PdfPCell accentLine() {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setBorderWidthBottom(2f);
        cell.setBorderColorBottom(ACCENT);
        cell.setFixedHeight(2);
        cell.setPadding(0);
        cell.setPaddingBottom(14);
        return cell;
    }

    private PdfPCell hairline() {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setBorderWidthBottom(1f);
        cell.setBorderColorBottom(BORDER);
        cell.setFixedHeight(1);
        cell.setPadding(0);
        cell.setPaddingTop(2);
        cell.setPaddingBottom(8);
        return cell;
    }

    private Font font(BaseFont base, float size, Color color) {
        return new Font(base, size, Font.NORMAL, color);
    }

    private BaseFont loadFont(String classpath) {
        try (InputStream in = getClass().getResourceAsStream(classpath)) {
            if (in == null) {
                return BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            }
            byte[] bytes = in.readAllBytes();
            String name = classpath.substring(classpath.lastIndexOf('/') + 1);
            return BaseFont.createFont(name, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, bytes, null);
        } catch (Exception ex) {
            try {
                return BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            } catch (Exception fallback) {
                throw new IllegalStateException("Unable to load PDF fonts", fallback);
            }
        }
    }

    private String formatDate(Event event) {
        if (event.getStartAt() == null) {
            return "—";
        }
        return DATE_FMT.format(event.getStartAt());
    }

    private String formatTime(Event event) {
        if (event.getStartAt() == null) {
            return "—";
        }
        return TIME_FMT.format(event.getStartAt());
    }

    private String formatIssued(Ticket ticket) {
        if (ticket.getIssuedAt() == null) {
            return "—";
        }
        return ISSUED_FMT.format(ticket.getIssuedAt());
    }

    private String shortTicketId(Ticket ticket) {
        if (StringUtils.hasText(ticket.getQrCode())) {
            return ticket.getQrCode();
        }
        String id = ticket.getId().toString().replace("-", "");
        return id.substring(0, Math.min(12, id.length())).toUpperCase(Locale.ROOT);
    }

    private String formatLieu(Event event) {
        Venue venue = event.getVenue();
        if (venue != null && StringUtils.hasText(venue.getName())) {
            if (StringUtils.hasText(venue.getCity())) {
                return venue.getName() + ", " + venue.getCity();
            }
            return venue.getName();
        }
        return event.getCity() != null ? event.getCity() : "—";
    }

    private String participantFullName(Registration registration) {
        return (nullToEmpty(registration.getParticipantFirstName()) + " "
                + nullToEmpty(registration.getParticipantLastName())).trim();
    }

    private String resolveOrganizerName(Event event) {
        User organizer = event.getOrganizer();
        if (organizer == null) {
            return "Organisateur";
        }
        if (organizer.getOrganizationEntity() != null
                && StringUtils.hasText(organizer.getOrganizationEntity().getName())) {
            return organizer.getOrganizationEntity().getName();
        }
        if (StringUtils.hasText(organizer.getOrganization())) {
            return organizer.getOrganization();
        }
        return organizer.getFirstName() + " " + organizer.getLastName();
    }

    private String slug(String value) {
        if (!StringUtils.hasText(value)) {
            return "ticket";
        }
        String normalized = java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (normalized.length() > 40) {
            normalized = normalized.substring(0, 40).replaceAll("-$", "");
        }
        return StringUtils.hasText(normalized) ? normalized : "ticket";
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}

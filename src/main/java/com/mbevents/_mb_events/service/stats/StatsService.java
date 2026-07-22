package com.mbevents._mb_events.service.stats;

import com.mbevents._mb_events.dto.response.stats.AdminStatsResponse;
import com.mbevents._mb_events.dto.response.stats.ChartPointResponse;
import com.mbevents._mb_events.dto.response.stats.EventAuditResponse;
import com.mbevents._mb_events.dto.response.stats.OrganizerStatsResponse;
import com.mbevents._mb_events.entity.Event;
import com.mbevents._mb_events.entity.RefundRequest;
import com.mbevents._mb_events.entity.Registration;
import com.mbevents._mb_events.entity.Ticket;
import com.mbevents._mb_events.entity.TicketType;
import com.mbevents._mb_events.entity.User;
import com.mbevents._mb_events.enums.EventStatus;
import com.mbevents._mb_events.enums.RefundStatus;
import com.mbevents._mb_events.enums.RegistrationStatus;
import com.mbevents._mb_events.enums.TicketStatus;
import com.mbevents._mb_events.enums.UserRole;
import com.mbevents._mb_events.exception.ResourceNotFoundException;
import com.mbevents._mb_events.repository.EventRepository;
import com.mbevents._mb_events.repository.RefundRequestRepository;
import com.mbevents._mb_events.repository.RegistrationRepository;
import com.mbevents._mb_events.repository.TicketRepository;
import com.mbevents._mb_events.repository.UserRepository;
import com.mbevents._mb_events.security.OwnershipGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StatsService {

    private static final int CHART_MONTHS = 6;
    private static final int TOP_EVENTS_LIMIT = 5;
    private static final Set<RegistrationStatus> PAID_STATUSES =
            Set.of(RegistrationStatus.CONFIRMED, RegistrationStatus.ATTENDED);
    private static final Set<RegistrationStatus> ACTIVE_STATUSES =
            Set.of(RegistrationStatus.CONFIRMED, RegistrationStatus.ATTENDED, RegistrationStatus.PENDING);
    private static final Set<RegistrationStatus> NOSHOW_BASE_STATUSES =
            Set.of(RegistrationStatus.CONFIRMED, RegistrationStatus.ATTENDED);
    private static final DateTimeFormatter DAY_LABEL =
            DateTimeFormatter.ofPattern("dd MMM", Locale.FRENCH);

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final TicketRepository ticketRepository;
    private final RefundRequestRepository refundRequestRepository;
    private final UserRepository userRepository;
    private final OwnershipGuard ownershipGuard;

    public OrganizerStatsResponse getOrganizerStats(UUID organizerId) {
        ownershipGuard.requireSelfOrAdmin(organizerId);
        List<Event> events = eventRepository.findByOrganizerId(organizerId);
        return buildStats(events);
    }

    public OrganizerStatsResponse getEventStats(UUID eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        ownershipGuard.requireEventOwnerOrAdmin(event);
        return buildStats(List.of(event));
    }

    @Transactional(readOnly = true)
    public EventAuditResponse getEventAudit(UUID eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        ownershipGuard.requireEventOwnerOrAdmin(event);

        List<Registration> all = registrationRepository.findByEventIdWithDetails(eventId);
        List<Ticket> tickets = ticketRepository.findByEventIdWithRegistration(eventId);
        Set<UUID> scannedRegistrationIds = tickets.stream()
                .filter(t -> t.getStatus() == TicketStatus.USED)
                .filter(t -> t.getRegistration() != null)
                .map(t -> t.getRegistration().getId())
                .collect(Collectors.toSet());

        List<Registration> active = all.stream()
                .filter(r -> ACTIVE_STATUSES.contains(r.getStatus()))
                .toList();
        List<Registration> waitlist = all.stream()
                .filter(r -> r.getStatus() == RegistrationStatus.WAITLIST)
                .toList();
        List<Registration> paid = all.stream()
                .filter(r -> PAID_STATUSES.contains(r.getStatus()))
                .toList();

        long registeredCount = active.size();
        long registeredQuantity = active.stream().mapToLong(Registration::getQuantity).sum();
        int capacity = event.getCapacity() == null ? 0 : event.getCapacity();
        double occupancyRate = capacity <= 0
                ? 0
                : roundRate(registeredQuantity * 100.0 / capacity);

        List<EventAuditResponse.BreakdownItem> byTicketType = buildBreakdown(active);

        List<ChartPointResponse> trend = buildCumulativeDailyTrend(active);

        BigDecimal revenue = paid.stream()
                .map(Registration::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<RefundRequest> refunds = refundRequestRepository.findByEventId(eventId);
        long pendingRefunds = refunds.stream()
                .filter(r -> r.getStatus() == RefundStatus.REQUESTED)
                .count();
        List<RefundRequest> processedRefunds = refunds.stream()
                .filter(r -> r.getStatus() == RefundStatus.PROCESSED || r.getStatus() == RefundStatus.APPROVED)
                .toList();
        BigDecimal refundsAmount = processedRefunds.stream()
                .map(RefundRequest::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        boolean after = event.getEndAt() != null && Instant.now().isAfter(event.getEndAt());
        String phase = after ? "AFTER" : "BEFORE";

        List<Registration> eligibleForAttendance = all.stream()
                .filter(r -> NOSHOW_BASE_STATUSES.contains(r.getStatus())
                        || r.getStatus() == RegistrationStatus.WAITLIST)
                .toList();
        List<Registration> attended = eligibleForAttendance.stream()
                .filter(r -> isAttended(r, scannedRegistrationIds))
                .toList();
        long attendedCount = attended.size();
        long denom = eligibleForAttendance.size();
        double attendanceRate = denom == 0 ? 0 : roundRate(attendedCount * 100.0 / denom);
        long noShowCount = eligibleForAttendance.stream()
                .filter(r -> !isAttended(r, scannedRegistrationIds))
                .filter(r -> r.getStatus() != RegistrationStatus.WAITLIST)
                .count();
        long noShowDenom = eligibleForAttendance.stream()
                .filter(r -> r.getStatus() != RegistrationStatus.WAITLIST)
                .count();
        double noShowRate = noShowDenom == 0 ? 0 : roundRate(noShowCount * 100.0 / noShowDenom);

        List<EventAuditResponse.BreakdownItem> attendeesByType = after
                ? buildBreakdown(attended)
                : List.of();

        BigDecimal finalRevenue = revenue.subtract(refundsAmount);
        if (finalRevenue.signum() < 0) {
            finalRevenue = BigDecimal.ZERO;
        }

        return EventAuditResponse.builder()
                .eventId(event.getId().toString())
                .title(event.getTitle())
                .phase(phase)
                .startAt(event.getStartAt())
                .endAt(event.getEndAt())
                .capacity(capacity)
                .registeredCount(registeredCount)
                .registeredQuantity(registeredQuantity)
                .occupancyRate(occupancyRate)
                .registrationsByTicketType(byTicketType)
                .registrationTrend(trend)
                .revenueCollected(revenue)
                .waitlistCount(waitlist.size())
                .pendingRefundsCount(pendingRefunds)
                .attendedCount(attendedCount)
                .attendanceRate(attendanceRate)
                .noShowCount(noShowCount)
                .noShowRate(noShowRate)
                .attendeesByTicketType(attendeesByType)
                .finalRevenue(finalRevenue)
                .refundsProcessedAmount(refundsAmount)
                .refundsProcessedCount(processedRefunds.size())
                .build();
    }

    public AdminStatsResponse getAdminStats() {
        ownershipGuard.requireAdmin();

        long totalUsers = userRepository.count();
        long totalOrganizers = userRepository.countByRole(UserRole.ORGANIZER);
        long totalEvents = eventRepository.count();
        BigDecimal totalRevenue = registrationRepository.sumTotalPriceByStatusIn(PAID_STATUSES);

        YearMonth currentMonth = YearMonth.now(ZoneOffset.UTC);
        Instant since = currentMonth.minusMonths(CHART_MONTHS - 1L)
                .atDay(1)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant();
        List<User> recentUsers = userRepository.findByCreatedAtAfter(since);
        List<ChartPointResponse> usersOverTime = buildMonthlyChart(
                recentUsers,
                User::getCreatedAt,
                u -> BigDecimal.ONE,
                CHART_MONTHS
        );

        List<ChartPointResponse> eventsByCategory = eventRepository.countEventsGroupedByCategory().stream()
                .map(row -> ChartPointResponse.builder()
                        .label((String) row[0])
                        .value(BigDecimal.valueOf((Long) row[1]))
                        .build())
                .toList();

        List<ChartPointResponse> eventsByStatus = eventRepository.countEventsGroupedByStatus().stream()
                .map(row -> ChartPointResponse.builder()
                        .label(((EventStatus) row[0]).name())
                        .value(BigDecimal.valueOf((Long) row[1]))
                        .build())
                .toList();

        return AdminStatsResponse.builder()
                .totalUsers(totalUsers)
                .totalOrganizers(totalOrganizers)
                .totalEvents(totalEvents)
                .totalRevenue(totalRevenue == null ? BigDecimal.ZERO : totalRevenue)
                .usersOverTime(usersOverTime)
                .eventsByCategory(eventsByCategory)
                .eventsByStatus(eventsByStatus)
                .build();
    }

    private static boolean isAttended(Registration registration, Set<UUID> scannedRegistrationIds) {
        if (registration.getCheckedInAt() != null) {
            return true;
        }
        if (registration.getStatus() == RegistrationStatus.ATTENDED) {
            return true;
        }
        return scannedRegistrationIds.contains(registration.getId());
    }

    private List<EventAuditResponse.BreakdownItem> buildBreakdown(List<Registration> registrations) {
        Map<String, List<Registration>> byType = registrations.stream()
                .collect(Collectors.groupingBy(r -> {
                    TicketType type = r.getTicketType();
                    return type == null ? "—" : type.getId().toString();
                }, LinkedHashMap::new, Collectors.toList()));

        List<EventAuditResponse.BreakdownItem> items = new ArrayList<>();
        for (Map.Entry<String, List<Registration>> entry : byType.entrySet()) {
            List<Registration> group = entry.getValue();
            TicketType type = group.getFirst().getTicketType();
            items.add(EventAuditResponse.BreakdownItem.builder()
                    .ticketTypeId(entry.getKey())
                    .ticketTypeName(type == null ? "Sans type" : type.getName())
                    .count(group.size())
                    .quantity(group.stream().mapToLong(Registration::getQuantity).sum())
                    .build());
        }
        items.sort(Comparator.comparing(EventAuditResponse.BreakdownItem::quantity).reversed());
        return items;
    }

    private List<ChartPointResponse> buildCumulativeDailyTrend(List<Registration> registrations) {
        if (registrations.isEmpty()) {
            return List.of();
        }
        Map<LocalDate, Long> perDay = registrations.stream()
                .collect(Collectors.groupingBy(
                        r -> r.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate(),
                        Collectors.counting()
                ));
        LocalDate earliest = perDay.keySet().stream().min(LocalDate::compareTo).orElse(LocalDate.now(ZoneOffset.UTC));
        LocalDate end = LocalDate.now(ZoneOffset.UTC);
        final LocalDate start = earliest.isBefore(end.minusDays(44)) ? end.minusDays(44) : earliest;
        List<ChartPointResponse> points = new ArrayList<>();
        long cumulative = registrations.stream()
                .filter(r -> r.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate().isBefore(start))
                .count();
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            cumulative += perDay.getOrDefault(day, 0L);
            points.add(ChartPointResponse.builder()
                    .label(capitalize(day.format(DAY_LABEL)))
                    .value(BigDecimal.valueOf(cumulative))
                    .build());
        }
        return points;
    }

    private static double roundRate(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    private OrganizerStatsResponse buildStats(List<Event> events) {
        Map<UUID, Event> eventsById = events.stream()
                .collect(Collectors.toMap(Event::getId, Function.identity()));
        List<UUID> eventIds = new ArrayList<>(eventsById.keySet());
        List<Registration> registrations = eventIds.isEmpty()
                ? Collections.emptyList()
                : registrationRepository.findByEvent_IdIn(eventIds);

        BigDecimal totalRevenue = registrations.stream()
                .filter(this::isPaidRegistration)
                .map(Registration::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long totalTicketsSold = registrations.stream()
                .filter(this::isPaidRegistration)
                .mapToLong(Registration::getQuantity)
                .sum();

        List<ChartPointResponse> registrationsOverTime = buildMonthlyChart(
                registrations,
                Registration::getCreatedAt,
                r -> BigDecimal.ONE,
                CHART_MONTHS
        );
        List<ChartPointResponse> revenueOverTime = buildMonthlyChart(
                registrations.stream()
                        .filter(this::isPaidRegistration)
                        .toList(),
                Registration::getCreatedAt,
                Registration::getTotalPrice,
                CHART_MONTHS
        );

        Map<UUID, Long> registrationCountByEvent = registrations.stream()
                .collect(Collectors.groupingBy(r -> r.getEvent().getId(), Collectors.counting()));

        List<OrganizerStatsResponse.TopEventResponse> topEvents = registrationCountByEvent.entrySet().stream()
                .sorted(Map.Entry.<UUID, Long>comparingByValue().reversed())
                .limit(TOP_EVENTS_LIMIT)
                .map(entry -> {
                    Event event = eventsById.get(entry.getKey());
                    return OrganizerStatsResponse.TopEventResponse.builder()
                            .eventId(entry.getKey().toString())
                            .title(event == null ? null : event.getTitle())
                            .registrations(entry.getValue())
                            .build();
                })
                .toList();

        return OrganizerStatsResponse.builder()
                .totalEvents(events.size())
                .totalRegistrations(registrations.size())
                .totalRevenue(totalRevenue)
                .totalTicketsSold(totalTicketsSold)
                .registrationsOverTime(registrationsOverTime)
                .revenueOverTime(revenueOverTime)
                .topEvents(topEvents)
                .build();
    }

    /**
     * Sold tickets/revenue = registrations that are actually paid:
     * paid lifecycle status + strictly positive amount.
     */
    private boolean isPaidRegistration(Registration registration) {
        return PAID_STATUSES.contains(registration.getStatus())
                && registration.getTotalPrice() != null
                && registration.getTotalPrice().signum() > 0;
    }

    private <T> List<ChartPointResponse> buildMonthlyChart(
            List<T> items,
            Function<T, Instant> dateFn,
            Function<T, BigDecimal> valueFn,
            int months
    ) {
        Map<YearMonth, BigDecimal> byMonth = items.stream()
                .collect(Collectors.groupingBy(
                        item -> YearMonth.from(dateFn.apply(item).atZone(ZoneOffset.UTC)),
                        Collectors.reducing(BigDecimal.ZERO, valueFn, BigDecimal::add)
                ));

        YearMonth current = YearMonth.now(ZoneOffset.UTC);
        List<ChartPointResponse> chart = new ArrayList<>(months);
        for (int i = months - 1; i >= 0; i--) {
            YearMonth month = current.minusMonths(i);
            String label = capitalize(
                    month.getMonth().getDisplayName(TextStyle.SHORT, Locale.FRENCH)
            ) + " " + month.getYear();
            chart.add(ChartPointResponse.builder()
                    .label(label)
                    .value(byMonth.getOrDefault(month, BigDecimal.ZERO))
                    .build());
        }
        return chart;
    }

    private static String capitalize(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }
}

package com.mbevents._mb_events.dto.request.ticket;

import com.mbevents._mb_events.enums.TicketTypeKind;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
public class CreateTicketTypeRequest {
    @NotBlank private String eventId;
    @NotBlank @Size(max = 255) private String name;
    @NotNull private TicketTypeKind kind;
    @NotNull @PositiveOrZero private BigDecimal price;
    @NotBlank @Size(min = 3, max = 3) private String currency;
    @NotNull @Positive private Integer quantityTotal;
    private Instant saleStartAt;
    private Instant saleEndAt;
    /** Always 1 — one participant = one registration. */
    @Min(1) @Max(1)
    private Integer maxPerOrder = 1;
    @Size(max = 4000) private String description;
}

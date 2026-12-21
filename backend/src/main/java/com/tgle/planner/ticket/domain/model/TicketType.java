package com.tgle.planner.ticket.domain.model;

import com.tgle.planner.core.errorhandling.exception.ConflictException;
import com.tgle.planner.core.errorhandling.exception.InvalidTicketTypeException;
import com.tgle.planner.shared.domain.Capacity;
import com.tgle.planner.ticket.domain.TicketTypeValidator;
import com.tgle.planner.ticket.domain.data.TicketTypeCreateData;
import com.tgle.planner.ticket.domain.data.TicketTypeUpdateData;
import com.tgle.planner.ticket.domain.enums.TicketTypeStatus;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class TicketType {
    @EqualsAndHashCode.Include
    private final Long id;
    private final Long publicId;
    private final Long eventId;
    private final String name;
    private final String description;
    private final Long price;
    private final String currency;
    private final Capacity capacity;
    private final TicketTypeStatus status;

    @Builder(toBuilder = true)
    private TicketType(Long id, Long publicId, Long eventId, String name, String description,
                       Long price, String currency, Capacity capacity, TicketTypeStatus status
    ) {
        String normalizedName = name != null ? name.trim() : null;
        String normalizedCurrency = currency != null ? currency.toUpperCase(Locale.ROOT) : null;

        TicketTypeValidator.validatePublicId(publicId);
        TicketTypeValidator.validateEventId(eventId);
        TicketTypeValidator.validateName(normalizedName);
        TicketTypeValidator.validateDescription(description);
        TicketTypeValidator.validatePrice(price);
        TicketTypeValidator.validateCurrency(currency);

        this.id = id;
        this.publicId = publicId;
        this.eventId = eventId;
        this.name = normalizedName;
        this.description = description;
        this.price = price;
        this.currency = normalizedCurrency;
        this.capacity = capacity != null ? capacity : Capacity.unlimited();
        this.status = status != null ? status : TicketTypeStatus.ACTIVE;
    }

    public static TicketType create(TicketTypeCreateData data, Long publicId, Long eventId) {
        return TicketType.builder()
                .publicId(publicId)
                .eventId(eventId)
                .name(data.name())
                .description(data.description())
                .price(data.price())
                .currency(data.currency())
                .capacity(data.capacity())
                .build();
    }

    public TicketType update(TicketTypeUpdateData data) {
        TicketTypeBuilder builder = toBuilder();
        if (data.name() != null) {
            builder.name(data.name());
        }
        data.description().ifPresent(builder::description);
        if (data.price() != null) {
            builder.price(data.price());
        }
        if (data.currency() != null) {
            builder.currency(data.currency());
        }
        data.capacity().ifPresent(builder::capacity);
        if (data.status() != null) {
            builder.status(data.status());
        }
        return builder.build();
    }

    public Integer remaining(long soldCount) {
        if (capacity.isUnlimited()) {
            return null;
        }
        return (int) Math.max(0, capacity.value() - soldCount);
    }

    public void ensureCanUpdate(TicketTypeUpdateData data, long soldCount, long issuedCount) {
        List<String> errors = new ArrayList<>();

        if (issuedCount > 0) {
            ensurePriceAndCurrencyUnchanged(data.price(), data.currency());
        }
        if (data.capacity() != null && data.capacity().isPresent()) {
            TicketTypeValidator.checkCapacityNotBelowSold(data.capacity().orElse(null), soldCount)
                    .ifPresent(errors::add);
        }
        if (!errors.isEmpty()) {
            throw new InvalidTicketTypeException(errors);
        }
    }

    public void ensureCanBeDeleted(long issuedCount) {
        if (issuedCount > 0) {
            throw new ConflictException("A ticket type with issued tickets cannot be deleted, archive it instead");
        }
    }

    public void ensureCanBeSold(long soldCount) {
        if (!isActive()) {
            throw new ConflictException("This ticket type is not available");
        }
        if (!capacity.isUnlimited() && soldCount >= capacity.value()) {
            throw new ConflictException("This ticket type is sold out");
        }
    }

    private void ensurePriceAndCurrencyUnchanged(Long newPrice, String newCurrency) {
        List<String> errors = new ArrayList<>();

        TicketTypeValidator.checkPriceUnchanged(price, newPrice)
                .ifPresent(errors::add);
        TicketTypeValidator.checkCurrencyUnchanged(currency, newCurrency)
                .ifPresent(errors::add);

        if (!errors.isEmpty()) {
            throw new ConflictException(errors);
        }
    }

    private boolean isActive() {
        return status == TicketTypeStatus.ACTIVE;
    }
}

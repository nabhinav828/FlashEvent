package com.flashevent.booking.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class BookTicketRequest {

    @NotNull
    @Positive
    private Long eventId;

    @NotNull
    private String userId;

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }
}

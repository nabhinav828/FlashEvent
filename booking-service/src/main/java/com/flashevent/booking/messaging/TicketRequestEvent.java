package com.flashevent.booking.messaging;

import java.util.UUID;

public class TicketRequestEvent {

    private String requestId;
    private Long eventId;
    private String userId;
    private long timestamp;

    public static TicketRequestEvent of(Long eventId, String userId) {
        TicketRequestEvent e = new TicketRequestEvent();
        e.setRequestId(UUID.randomUUID().toString());
        e.setEventId(eventId);
        e.setUserId(userId);
        e.setTimestamp(System.currentTimeMillis());
        return e;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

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

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}

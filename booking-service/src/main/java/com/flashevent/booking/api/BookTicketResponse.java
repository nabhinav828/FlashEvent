package com.flashevent.booking.api;

public class BookTicketResponse {

    private boolean success;
    private String message;
    private Long reservationId;
    private String requestId;

    public static BookTicketResponse ok(Long reservationId) {
        BookTicketResponse r = new BookTicketResponse();
        r.setSuccess(true);
        r.setMessage("Ticket booked");
        r.setReservationId(reservationId);
        return r;
    }

    public static BookTicketResponse soldOut() {
        BookTicketResponse r = new BookTicketResponse();
        r.setSuccess(false);
        r.setMessage("Sold out");
        r.setReservationId(null);
        return r;
    }

    /** Phase 3: async accepted (request queued). */
    public static BookTicketResponse accepted(String requestId) {
        BookTicketResponse r = new BookTicketResponse();
        r.setSuccess(true);
        r.setMessage("Request accepted");
        r.setReservationId(null);
        r.setRequestId(requestId);
        return r;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Long getReservationId() {
        return reservationId;
    }

    public void setReservationId(Long reservationId) {
        this.reservationId = reservationId;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }
}

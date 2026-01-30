package com.flashevent.payment.api;

public class PayResponse {

    private boolean success;
    private String transactionId;
    private String message;

    public static PayResponse ok(String transactionId) {
        PayResponse r = new PayResponse();
        r.setSuccess(true);
        r.setTransactionId(transactionId);
        r.setMessage("Payment successful");
        return r;
    }

    public static PayResponse failed(String transactionId, String message) {
        PayResponse r = new PayResponse();
        r.setSuccess(false);
        r.setTransactionId(transactionId);
        r.setMessage(message);
        return r;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}

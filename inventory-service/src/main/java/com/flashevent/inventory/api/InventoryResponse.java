package com.flashevent.inventory.api;

public class InventoryResponse {

    private boolean success;
    private String message;
    private Integer remaining;

    public static InventoryResponse ok(int remaining) {
        InventoryResponse r = new InventoryResponse();
        r.setSuccess(true);
        r.setMessage("Reserved");
        r.setRemaining(remaining);
        return r;
    }

    public static InventoryResponse failed(String message) {
        InventoryResponse r = new InventoryResponse();
        r.setSuccess(false);
        r.setMessage(message);
        r.setRemaining(null);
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

    public Integer getRemaining() {
        return remaining;
    }

    public void setRemaining(Integer remaining) {
        this.remaining = remaining;
    }
}

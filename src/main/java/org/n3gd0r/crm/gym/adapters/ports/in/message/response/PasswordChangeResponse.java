package org.n3gd0r.crm.gym.adapters.ports.in.message.response;

public record PasswordChangeResponse(boolean changed, String error) {
    public static PasswordChangeResponse ok() {
        return new PasswordChangeResponse(true, null);
    }
    public static PasswordChangeResponse failed(String error) {
        return new PasswordChangeResponse(false, error);
    }
}

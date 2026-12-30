package org.n3gd0r.crm.gym.adapters.ports.in.message.response;

public record LoginResponse(boolean authenticated, String username, String role) {
    public static LoginResponse ok(String username, String role) {
        return new LoginResponse(true, username, role);
    }

    public static LoginResponse denied() {
        return new LoginResponse(false, null, null);
    }
}

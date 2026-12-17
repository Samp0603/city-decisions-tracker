package com.citytracker.dto;

import java.util.List;

public record AuthSessionResponse(boolean authenticated, String username, List<String> roles) {
    public AuthSessionResponse {
        roles = List.copyOf(roles);
    }
}

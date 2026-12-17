package com.citytracker.dto;

public record AuthLogoutResponse(boolean authenticated, String message) {
}

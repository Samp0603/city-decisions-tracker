package com.citytracker.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiErrorResponse(

        boolean success,

        int status,

        String code,

        String message,

        Map<String, String> errors

) {
}
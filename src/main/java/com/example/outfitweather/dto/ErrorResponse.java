package com.example.outfitweather.dto;

public record ErrorResponse(
        int status,
        String message
) {
}
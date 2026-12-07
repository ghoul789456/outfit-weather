package com.example.outfitweather.dto;

public record CityResponse(
        long id,
        String name,
        double latitude,
        double longitude,
        String country,
        String admin1,
        String timezone,
        String admin2,
        String admin3
) {
}
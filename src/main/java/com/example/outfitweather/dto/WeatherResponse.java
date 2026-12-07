package com.example.outfitweather.dto;

public record WeatherResponse(
        double temperature,
        double apparentTemperature,
        int weatherCode,
        String time,
        Double maxTemperature,
        Double minTemperature,
        Integer humidity,
        Double windSpeed,
        // 所选地点今日的最高降水概率（0～100），缺失时为 null。
        Integer precipitationProbability
) {
}

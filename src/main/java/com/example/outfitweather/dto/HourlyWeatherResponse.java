package com.example.outfitweather.dto;

import java.util.List;

public record HourlyWeatherResponse(
        String date,
        String timezone,
        String temperatureUnit,
        List<HourlyTemperature> hourly
) {
    public record HourlyTemperature(
            // 地点当地时间，不带时区偏移；与外层 timezone 配合使用。
            String time,
            // 上游缺测时为 null，前端应作为曲线断点处理。
            Double temperature
    ) {
    }
}

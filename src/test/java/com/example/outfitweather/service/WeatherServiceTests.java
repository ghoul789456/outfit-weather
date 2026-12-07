package com.example.outfitweather.service;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WeatherServiceTests {

    @Test
    void mapsUpstreamFieldsAndMatchesDailyDataToLocalDate() {
        var result = JsonMapper.builder().build().readValue("""
                {
                  "current": {
                    "time": "2026-12-07T00:15",
                    "temperature_2m": 15.0,
                    "apparent_temperature": 13.0,
                    "weather_code": 3,
                    "relative_humidity_2m": 72,
                    "wind_speed_10m": 12.0
                  },
                  "daily": {
                    "time": ["2026-12-06", "2026-12-07"],
                    "temperature_2m_max": [22.0, 19.0],
                    "temperature_2m_min": [10.0, 8.0],
                    "precipitation_probability_max": [80, 10]
                  }
                }
                """, WeatherService.OpenMeteoResponse.class);

        var weather = WeatherService.toWeatherResponse(result);

        assertAll(
                () -> assertEquals(15.0, weather.temperature()),
                () -> assertEquals(13.0, weather.apparentTemperature()),
                () -> assertEquals(3, weather.weatherCode()),
                () -> assertEquals("2026-12-07T00:15", weather.time()),
                () -> assertEquals(Double.valueOf(19), weather.maxTemperature()),
                () -> assertEquals(Double.valueOf(8), weather.minTemperature()),
                () -> assertEquals(Integer.valueOf(72), weather.humidity()),
                () -> assertEquals(Double.valueOf(12), weather.windSpeed()),
                () -> assertEquals(Integer.valueOf(10), weather.precipitationProbability())
        );
    }

    @Test
    void missingOptionalDataStaysNullInsteadOfBecomingZero() {
        var current = new WeatherService.CurrentWeather(
                15.0, 13.0, 3, "2026-12-07T12:00", null, null);
        // 概率数组缺失、最低温数组过短，都应返回 null。
        var daily = new WeatherService.DailyWeather(
                List.of("2026-12-07"), List.of(19.0), List.of(), null);

        var weather = WeatherService.toWeatherResponse(
                new WeatherService.OpenMeteoResponse(current, daily));

        assertEquals(Double.valueOf(19), weather.maxTemperature());
        assertNull(weather.minTemperature());
        assertNull(weather.humidity());
        assertNull(weather.windSpeed());
        assertNull(weather.precipitationProbability());

        var withoutDaily = WeatherService.toWeatherResponse(
                new WeatherService.OpenMeteoResponse(current, null));
        assertNull(withoutDaily.maxTemperature());
    }

    @Test
    void neverUsesAnotherDaysForecast() {
        var current = new WeatherService.CurrentWeather(
                0.0, 0.0, 0, "2026-12-07T00:00", 0, 0.0);
        var daily = new WeatherService.DailyWeather(
                List.of("2026-12-06"), List.of(19.0), List.of(8.0), List.of(50));

        var weather = WeatherService.toWeatherResponse(
                new WeatherService.OpenMeteoResponse(current, daily));

        assertNull(weather.maxTemperature());
        assertNull(weather.minTemperature());
        assertNull(weather.precipitationProbability());
        assertEquals(Integer.valueOf(0), weather.humidity());
        assertEquals(Double.valueOf(0), weather.windSpeed());
    }

    @Test
    void missingCurrentWeatherUsesExistingUpstreamErrorHandling() {
        assertThrows(RestClientException.class,
                () -> WeatherService.toWeatherResponse(null));
        var incomplete = new WeatherService.CurrentWeather(
                null, 13.0, 3, "2026-12-07T12:00", 72, 12.0);
        assertThrows(RestClientException.class,
                () -> WeatherService.toWeatherResponse(
                        new WeatherService.OpenMeteoResponse(incomplete, null)));
    }
}

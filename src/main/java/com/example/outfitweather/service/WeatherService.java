package com.example.outfitweather.service;

import com.example.outfitweather.dto.WeatherResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import org.springframework.http.client.JdkClientHttpRequestFactory;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;

@Service
public class WeatherService {

    private final RestClient restClient;

    public WeatherService() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(Duration.ofSeconds(10));

        this.restClient = RestClient.builder()
                .baseUrl("https://api.open-meteo.com")
                .requestFactory(requestFactory)
                .build();
    }

    public WeatherResponse getWeather(double latitude, double longitude) {

        OpenMeteoResponse result = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/v1/forecast")
                        .queryParam("latitude", latitude)
                        .queryParam("longitude", longitude)
                        .queryParam("current",
                                "temperature_2m,apparent_temperature,weather_code,relative_humidity_2m,wind_speed_10m")
                        .queryParam("daily",
                                "temperature_2m_max,temperature_2m_min,precipitation_probability_max")
                        .queryParam("forecast_days", 1)
                        .queryParam("temperature_unit", "celsius")
                        .queryParam("wind_speed_unit", "kmh")
                        .queryParam("timezone", "auto")
                        .build())
                .retrieve()
                .body(OpenMeteoResponse.class);

        return toWeatherResponse(result);
    }

    static WeatherResponse toWeatherResponse(OpenMeteoResponse result) {
        if (result == null || result.current() == null) {
            throw new RestClientException("天气服务未返回当前天气数据");
        }
        CurrentWeather current = result.current();
        if (current.temperature() == null || current.apparentTemperature() == null
                || current.weatherCode() == null || current.time() == null) {
            throw new RestClientException("天气服务缺少必要的当前天气字段");
        }

        String date;
        try {
            // 使用上游按地点时区返回的日期，避免跨时区时误取服务器的今天。
            date = LocalDateTime.parse(current.time()).toLocalDate().toString();
        } catch (DateTimeParseException exception) {
            throw new RestClientException("天气服务返回的时间格式无效", exception);
        }
        DailyWeather daily = result.daily();
        int dayIndex = daily == null || daily.time() == null
                ? -1 : daily.time().indexOf(date);

        return new WeatherResponse(
                current.temperature(),
                current.apparentTemperature(),
                current.weatherCode(),
                current.time(),
                daily == null ? null : valueAt(daily.maxTemperature(), dayIndex),
                daily == null ? null : valueAt(daily.minTemperature(), dayIndex),
                current.humidity(),
                current.windSpeed(),
                daily == null ? null : valueAt(daily.precipitationProbability(), dayIndex)
        );
    }

    private static <T> T valueAt(List<T> values, int index) {
        return values == null || index < 0 || index >= values.size()
                ? null : values.get(index);
    }

    public record OpenMeteoResponse(
            CurrentWeather current,
            DailyWeather daily
    ) {
    }

    public record CurrentWeather(
            @JsonProperty("temperature_2m")
            Double temperature,

            @JsonProperty("apparent_temperature")
            Double apparentTemperature,

            @JsonProperty("weather_code")
            Integer weatherCode,

            String time,

            @JsonProperty("relative_humidity_2m")
            Integer humidity,

            @JsonProperty("wind_speed_10m")
            Double windSpeed
    ) {
    }

    public record DailyWeather(
            List<String> time,

            @JsonProperty("temperature_2m_max")
            List<Double> maxTemperature,

            @JsonProperty("temperature_2m_min")
            List<Double> minTemperature,

            @JsonProperty("precipitation_probability_max")
            List<Integer> precipitationProbability
    ) {
    }
}

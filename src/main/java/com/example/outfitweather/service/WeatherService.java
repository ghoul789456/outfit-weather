package com.example.outfitweather.service;

import com.example.outfitweather.dto.HourlyWeatherResponse;
import com.example.outfitweather.dto.HourlyWeatherResponse.HourlyTemperature;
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
import java.util.ArrayList;
import java.util.List;

@Service
public class WeatherService {

    private final RestClient restClient;

    public WeatherService() {
        this(createRestClient());
    }

    WeatherService(RestClient restClient) {
        this.restClient = restClient;
    }

    private static RestClient createRestClient() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(Duration.ofSeconds(10));

        return RestClient.builder()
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

    public HourlyWeatherResponse getHourlyWeather(double latitude, double longitude) {
        OpenMeteoHourlyResponse result = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/v1/forecast")
                        .queryParam("latitude", latitude)
                        .queryParam("longitude", longitude)
                        .queryParam("hourly", "temperature_2m")
                        .queryParam("forecast_days", 1)
                        .queryParam("temperature_unit", "celsius")
                        .queryParam("timezone", "auto")
                        .build())
                .retrieve()
                .body(OpenMeteoHourlyResponse.class);

        if (result == null || result.timezone() == null || result.timezone().isBlank()
                || result.hourly() == null || result.hourly().time() == null
                || result.hourly().temperature() == null) {
            throw new RestClientException("天气服务未返回必要的逐小时天气数据");
        }

        HourlyWeather hourly = result.hourly();
        if (hourly.time().size() != 24 || hourly.temperature().size() != 24) {
            throw new RestClientException("天气服务返回的全天逐小时数据不完整");
        }

        List<HourlyTemperature> points = new ArrayList<>(24);
        LocalDateTime startOfDay = null;
        for (int i = 0; i < hourly.time().size(); i++) {
            String time = hourly.time().get(i);
            if (time == null) {
                throw new RestClientException("天气服务返回的逐小时时间缺失");
            }
            LocalDateTime localTime;
            try {
                localTime = LocalDateTime.parse(time);
            } catch (DateTimeParseException exception) {
                throw new RestClientException("天气服务返回的逐小时时间格式无效", exception);
            }
            if (startOfDay == null) {
                // 使用地点当地日期，不依赖后端服务器的日期或时区。
                startOfDay = localTime.toLocalDate().atStartOfDay();
            }
            if (!localTime.equals(startOfDay.plusHours(i))) {
                throw new RestClientException("天气服务返回的逐小时时间范围无效");
            }
            points.add(new HourlyTemperature(time, hourly.temperature().get(i)));
        }

        return new HourlyWeatherResponse(
                startOfDay.toLocalDate().toString(), result.timezone(), "°C", List.copyOf(points));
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

    public record OpenMeteoHourlyResponse(String timezone, HourlyWeather hourly) {
    }

    public record HourlyWeather(
            List<String> time,
            @JsonProperty("temperature_2m") List<Double> temperature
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

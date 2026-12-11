package com.example.outfitweather.controller;

import com.example.outfitweather.dto.HourlyWeatherResponse;
import com.example.outfitweather.dto.WeatherResponse;
import com.example.outfitweather.service.WeatherService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class WeatherController {

    private final WeatherService weatherService;

    public WeatherController(WeatherService weatherService) {
        this.weatherService = weatherService;
    }

    @GetMapping("/api/weather")
    public WeatherResponse weather(
            @RequestParam("latitude") double latitude,
            @RequestParam("longitude") double longitude
    ) {
        validateCoordinates(latitude, longitude);
        return weatherService.getWeather(latitude, longitude);
    }

    @GetMapping("/api/weather/hourly")
    public HourlyWeatherResponse hourlyWeather(
            @RequestParam("latitude") double latitude,
            @RequestParam("longitude") double longitude
    ) {
        validateCoordinates(latitude, longitude);
        return weatherService.getHourlyWeather(latitude, longitude);
    }

    private static void validateCoordinates(double latitude, double longitude) {
        if (!Double.isFinite(latitude)
                || latitude < -90 || latitude > 90) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "纬度必须在 -90 到 90 之间"
            );
        }

        if (!Double.isFinite(longitude)
                || longitude < -180 || longitude > 180) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "经度必须在 -180 到 180 之间"
            );
        }
    }
}

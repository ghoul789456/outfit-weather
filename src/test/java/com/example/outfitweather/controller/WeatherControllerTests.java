package com.example.outfitweather.controller;

import com.example.outfitweather.dto.HourlyWeatherResponse;
import com.example.outfitweather.dto.HourlyWeatherResponse.HourlyTemperature;
import com.example.outfitweather.exception.GlobalExceptionHandler;
import com.example.outfitweather.service.WeatherService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClientException;

import java.util.stream.IntStream;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class WeatherControllerTests {
    private WeatherService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(WeatherService.class);
        mvc = MockMvcBuilders.standaloneSetup(new WeatherController(service))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void exposesHourlyPointsAsChartReadyJson() throws Exception {
        var points = IntStream.range(0, 24).mapToObj(hour ->
                new HourlyTemperature("2026-12-08T%02d:00".formatted(hour), hour == 8 ? null : 10.5))
                .toList();
        when(service.getHourlyWeather(31.2304, 121.4737)).thenReturn(
                new HourlyWeatherResponse("2026-12-08", "Asia/Shanghai", "°C", points));

        mvc.perform(get("/api/weather/hourly").param("latitude", "31.2304").param("longitude", "121.4737"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value("2026-12-08"))
                .andExpect(jsonPath("$.timezone").value("Asia/Shanghai"))
                .andExpect(jsonPath("$.temperatureUnit").value("°C"))
                .andExpect(jsonPath("$.hourly.length()").value(24))
                .andExpect(jsonPath("$.hourly[0].time").value("2026-12-08T00:00"))
                .andExpect(jsonPath("$.hourly[0].temperature").value(10.5))
                .andExpect(jsonPath("$.hourly[8].temperature").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.hourly[23].time").value("2026-12-08T23:00"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"latitude=91&longitude=0", "latitude=0&longitude=-181",
            "latitude=NaN&longitude=0", "latitude=0&longitude=Infinity",
            "longitude=0", "latitude=abc&longitude=0"})
    void rejectsInvalidCoordinatesBeforeCallingUpstream(String query) throws Exception {
        mvc.perform(get("/api/weather/hourly?" + query)).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void convertsAnUpstreamFailureToTheExisting502Response() throws Exception {
        when(service.getHourlyWeather(31.2304, 121.4737)).thenThrow(new RestClientException("upstream unavailable"));

        mvc.perform(get("/api/weather/hourly").param("latitude", "31.2304").param("longitude", "121.4737"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.message").value("天气服务暂时不可用，请稍后重试"));
    }
}

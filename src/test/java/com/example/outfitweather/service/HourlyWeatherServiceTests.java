package com.example.outfitweather.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class HourlyWeatherServiceTests {
    private MockRestServiceServer upstream;
    private WeatherService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder client = RestClient.builder().baseUrl("https://api.open-meteo.com");
        upstream = MockRestServiceServer.bindTo(client).build();
        service = new WeatherService(client.build());
    }

    @Test
    void requestsTheWholeLocalDayAndPairsEveryTemperatureWithItsTime() {
        var times = times("2026-12-09");
        var temperatures = temperatures();
        // 地点的今天可能和服务器不同；保留零点至深夜的全部时间点。
        expectForecast(payload("Pacific/Kiritimati", times, temperatures));

        var response = service.getHourlyWeather(31.2304, 121.4737);

        assertEquals("2026-12-09", response.date());
        assertEquals("Pacific/Kiritimati", response.timezone());
        assertEquals("°C", response.temperatureUnit());
        assertEquals(24, response.hourly().size());
        for (int i = 0; i < 24; i++) {
            assertEquals(times.get(i), response.hourly().get(i).time());
            assertEquals(temperatures.get(i), response.hourly().get(i).temperature());
        }
        upstream.verify();
    }

    @Test
    void preservesMissingTemperaturesAsNullAndZeroAsZero() {
        var temperatures = new ArrayList<>(temperatures());
        temperatures.set(8, null);
        temperatures.set(9, 0.0);
        expectForecast(payload("Asia/Shanghai", times("2026-12-08"), temperatures));

        var response = service.getHourlyWeather(31.2304, 121.4737);

        assertNull(response.hourly().get(8).temperature());
        assertEquals(Double.valueOf(0), response.hourly().get(9).temperature());
        assertEquals(24, response.hourly().size());
        upstream.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{}", "{\"timezone\":\"Asia/Shanghai\"}",
            "{\"timezone\":\"Asia/Shanghai\",\"hourly\":{\"time\":[],\"temperature_2m\":[]}}"})
    void rejectsMissingHourlyData(String body) {
        expectForecast(body);

        assertThrows(RestClientException.class, () -> service.getHourlyWeather(31.2304, 121.4737));
        upstream.verify();
    }

    @Test
    void rejectsUnalignedTemperatureArrays() {
        expectForecast(payload("Asia/Shanghai", times("2026-12-08"), temperatures().subList(0, 23)));

        assertThrows(RestClientException.class, () -> service.getHourlyWeather(31.2304, 121.4737));
        upstream.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"invalid", "2026-12-09T08:00", "2026-12-08T07:00"})
    void rejectsInvalidOrOutOfOrderTimes(String time) {
        var times = new ArrayList<>(times("2026-12-08"));
        times.set(8, time);
        expectForecast(payload("Asia/Shanghai", times, temperatures()));

        assertThrows(RestClientException.class, () -> service.getHourlyWeather(31.2304, 121.4737));
        upstream.verify();
    }

    @Test
    void propagatesUpstreamFailuresToTheExistingErrorHandler() {
        upstream.expect(request -> {}).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThrows(RestClientException.class, () -> service.getHourlyWeather(31.2304, 121.4737));
        upstream.verify();
    }

    private void expectForecast(String body) {
        upstream.expect(request -> {
            assertEquals("/v1/forecast", request.getURI().getPath());
            var query = UriComponentsBuilder.fromUri(request.getURI()).build().getQueryParams();
            assertEquals("31.2304", query.getFirst("latitude"));
            assertEquals("121.4737", query.getFirst("longitude"));
            assertEquals("temperature_2m", query.getFirst("hourly"));
            assertEquals("1", query.getFirst("forecast_days"));
            assertEquals("auto", query.getFirst("timezone"));
            assertEquals("celsius", query.getFirst("temperature_unit"));
            assertFalse(query.containsKey("forecast_hours"));
        }).andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
    }

    private static List<String> times(String date) {
        return IntStream.range(0, 24).mapToObj(hour -> "%sT%02d:00".formatted(date, hour)).toList();
    }

    private static List<Double> temperatures() {
        return IntStream.range(0, 24).mapToObj(hour -> hour - 5.5).toList();
    }

    private static String payload(String timezone, List<String> times, List<Double> temperatures) {
        return JsonMapper.builder().build().writeValueAsString(Map.of(
                "timezone", timezone,
                "hourly", Map.of("time", times, "temperature_2m", temperatures)));
    }
}

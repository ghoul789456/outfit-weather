package com.example.outfitweather.service;

import com.example.outfitweather.dto.CityResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Set;

@Service
public class CityService {

    // 保留首都、省级及二、三级行政中心，以及市县级行政区域。
    // 普通聚落 PPL 和乡镇级行政中心 PPLA4 等不进入城市选择列表。
    private static final Set<String> CITY_FEATURE_CODES = Set.of(
            "PPLC", "PPLG", "PPLCD", "PPLA", "PPLA2", "PPLA3",
            "ADM2", "ADM3"
    );

    private final RestClient restClient;

    public CityService() {
        this(openMeteoClient());
    }

    CityService(RestClient restClient) {
        this.restClient = restClient;
    }

    private static RestClient openMeteoClient() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(Duration.ofSeconds(10));

        return RestClient.builder()
                .baseUrl("https://geocoding-api.open-meteo.com")
                .requestFactory(requestFactory)
                .build();
    }

    public List<CityResponse> search(String keyword) {
        List<CityResponse> cities = searchByName(keyword);
        if (!cities.isEmpty()) {
            return cities;
        }

        // 上游中文地名的收录方式不统一。过滤掉普通聚落后，再补查“市”字变体。
        String alternative = alternateCityName(keyword);
        return alternative == null ? cities : searchByName(alternative);
    }

    private static String alternateCityName(String keyword) {
        if (!keyword.codePoints().allMatch(codePoint ->
                Character.UnicodeScript.of(codePoint) == Character.UnicodeScript.HAN)) {
            return null;
        }
        if (keyword.endsWith("市")) {
            return keyword.length() > 2 ? keyword.substring(0, keyword.length() - 1) : null;
        }
        return keyword.length() < 100 ? keyword + "市" : null;
    }

    private List<CityResponse> searchByName(String keyword) {
        CitySearchResult result = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/v1/search")
                        .queryParam("name", "{keyword}")
                        // 先获取更多候选，避免前十条中的普通聚落挤掉有效城市。
                        .queryParam("count", 100)
                        .queryParam("language", "zh")
                        .build(keyword))
                .retrieve()
                .body(CitySearchResult.class);

        if (result == null) {
            throw new RestClientException("城市服务返回空响应");
        }

        if (result.results() == null) {
            return List.of();
        }

        return result.results().stream()
                .filter(location -> location.featureCode() != null
                        && CITY_FEATURE_CODES.contains(location.featureCode()))
                .limit(10)
                .map(location -> new CityResponse(
                        location.id(), location.name(),
                        location.latitude(), location.longitude(),
                        location.country(), location.admin1(), location.timezone(),
                        location.admin2(), location.admin3()
                ))
                .toList();
    }

    public record CitySearchResult(
            List<GeocodingLocation> results
    ) {
    }

    // 第三方数据结构与对 App 返回的 DTO 分开，筛选字段不暴露给前端。
    public record GeocodingLocation(
            long id,
            String name,
            double latitude,
            double longitude,
            String country,
            String admin1,
            String timezone,
            String admin2,
            String admin3,
            @JsonProperty("feature_code") String featureCode
    ) {
    }
}

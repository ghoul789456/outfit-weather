package com.example.outfitweather.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CityServiceTests {
    private MockRestServiceServer upstream;
    private CityService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder client = RestClient.builder()
                .baseUrl("https://geocoding-api.open-meteo.com");
        upstream = MockRestServiceServer.bindTo(client).build();
        service = new CityService(client.build());
    }

    @Test
    void retriesWithoutCitySuffixWhenFullNameHasNoResults() {
        expectSearch("成都市", "{}");
        expectSearch("成都", location(1815286, "成都", "PPLA"));

        var results = service.search("成都市");

        assertEquals(1, results.size());
        assertEquals(1815286L, results.getFirst().id());
        upstream.verify();
    }

    @Test
    void retriesWithCitySuffixWhenOnlyAnUnrelatedSettlementMatches() {
        expectSearch("绵阳", location(10022750, "绵阳", "PPL"));
        expectSearch("绵阳市", location(1800627, "绵阳市", "PPLA3"));

        var results = service.search("绵阳");

        assertEquals(1, results.size());
        assertEquals(1800627L, results.getFirst().id());
        upstream.verify();
    }

    @Test
    void usesOneRequestWhenTheOriginalNameMatchesACity() {
        expectSearch("绵阳市", location(1800627, "绵阳市", "PPLA3"));

        assertEquals(1800627L, service.search("绵阳市").getFirst().id());
        upstream.verify();
    }

    @Test
    void doesNotAppendAChineseSuffixToPinyin() {
        expectSearch("mianyang", "{\"results\":[]}");

        assertTrue(service.search("mianyang").isEmpty());
        upstream.verify();
    }

    private void expectSearch(String name, String response) {
        upstream.expect(request -> {
            assertEquals("/v1/search", request.getURI().getPath());
            assertTrue(Arrays.asList(request.getURI().getQuery().split("&")).contains("name=" + name));
        }).andRespond(withSuccess(response, MediaType.APPLICATION_JSON));
    }

    private static String location(long id, String name, String featureCode) {
        return """
                {"results":[{"id":%d,"name":"%s","feature_code":"%s","latitude":30.57,"longitude":104.07}]}
                """.formatted(id, name, featureCode);
    }
}

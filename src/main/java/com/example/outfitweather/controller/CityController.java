package com.example.outfitweather.controller;

import com.example.outfitweather.dto.CityResponse;
import com.example.outfitweather.service.CityService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
public class CityController {

    private final CityService cityService;

    public CityController(CityService cityService) {
        this.cityService = cityService;
    }

    @GetMapping("/api/cities")
    public List<CityResponse> search(
            @RequestParam("keyword") String keyword
    ) {
        String cleanedKeyword = keyword.strip();

        if (cleanedKeyword.length() < 2
                || cleanedKeyword.length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "搜索关键词长度必须在 2 到 100 个字符之间"
            );
        }

        return cityService.search(cleanedKeyword);
    }
}
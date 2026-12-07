package com.example.outfitweather.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;


//@RestController：声明这是处理 HTTP 请求的控制器，返回值会被转换成 JSON。
//@GetMapping("/api/hello")：接收这个路径的 GET 请求，类似前端fetch
//Map.of(...)：创建返回的数据。

@RestController
public class HelloController {

    @GetMapping("/api/hello")
    public Map<String, String> hello() {
        return Map.of(
                "message", "你好，微候！",
                "status", "ok"
        );
    }
}
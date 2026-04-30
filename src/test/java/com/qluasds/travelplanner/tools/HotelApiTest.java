package com.qluasds.travelplanner.tools;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

/**
 * 接口盒子 周边酒店POI接口 测试用例
 * 适配酒店查询api.php接口，参数：关键词+经纬度+半径
 */
public class HotelApiTest {
    @Test
    public void testHotelApi() {

        String apiUrl = "http://101.35.2.25/api/other/diming.php";
        String id = "10016013";
        String key = "2fb893371849b5d009334161fa727292";
        String words = "酒店";
        String lon = "117.0009";
        String lat = "36.6758";
        String radius = "5000";

        HttpClient client = HttpClient.newHttpClient();

        try {
            // 拼接酒店接口必填参数
            String params = String.format(
                    "id=%s&key=%s&words=%s&lon=%s&lat=%s&radius=%s&show=1",
                    id,
                    key,
                    URLEncoder.encode(words, StandardCharsets.UTF_8),
                    lon,
                    lat,
                    radius
            );

            // 完整请求地址
            String fullUrl = apiUrl + "?" + params;
            System.out.println("请求地址：" + fullUrl);

            // 发送请求
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(fullUrl))
                    .timeout(java.time.Duration.ofSeconds(20))
                    .GET()
                    .build();

            // 获取结果
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            // 打印最终数据
            System.out.println("\n===== 接口返回结果 =====");
            System.out.println("状态码：" + response.statusCode());
            System.out.println("数据：\n" + response.body());

        } catch (Exception e) {
            System.err.println("调用失败：" + e.getMessage());
            e.printStackTrace();
        }
    }
}
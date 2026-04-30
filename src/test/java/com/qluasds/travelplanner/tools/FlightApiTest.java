package com.qluasds.travelplanner.tools;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

/**
 * 接口盒子 机票查询接口 测试用例（适配jipiaolist.php）
 * 纯原生Java HttpClient测试，无Spring依赖
 * 适配你提供的参数文档：star/end/stary/starm/stard
 */
public class FlightApiTest {
    @Test
    public void testFlightApi() {

        // 机票接口地址（按你给的地址填写，无404问题）
        String apiUrl = "http://124.222.204.22/api/dingzhi/jipiaolist.php";
        // 你的固定开发者信息（和火车票接口共用）
        String id = "10016013";
        String key = "2fb893371849b5d009334161fa727292";
        // 机票查询参数（严格匹配文档：起点/终点/出发年/月/日）
        String star = "上海";       // 起点：城市名（不带后缀）或机场代码（如SHA）
        String end = "北京";         // 终点：城市名（不带后缀）或机场代码（如PEK）
        String stary = "2026";      // 出发年
        String starm = "4";          // 出发月
        String stard = "28";         // 出发日

        HttpClient client = HttpClient.newHttpClient();

        try {
            // 拼接参数（严格按文档参数名：star/end/stary/starm/stard，中文自动编码）
            String params = String.format(
                    "id=%s&key=%s&star=%s&end=%s&stary=%s&starm=%s&stard=%s",
                    id,
                    key,
                    URLEncoder.encode(star, StandardCharsets.UTF_8),
                    URLEncoder.encode(end, StandardCharsets.UTF_8),
                    stary, starm, stard
            );

            // 完整请求地址
            String fullUrl = apiUrl + "?" + params;
            System.out.println("请求地址：" + fullUrl);

            // 发送请求（和火车票测试类写法完全一致）
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(fullUrl))
                    .timeout(java.time.Duration.ofSeconds(20))
                    .GET()
                    .build();

            // 获取结果（和火车票测试类写法完全一致）
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            // 打印最终数据（格式和火车票测试类完全一致）
            System.out.println("\n===== 接口返回结果 =====");
            System.out.println("状态码：" + response.statusCode());
            System.out.println("数据：\n" + response.body());

        } catch (Exception e) {
            System.err.println("调用失败：" + e.getMessage());
            e.printStackTrace();
        }
    }
}
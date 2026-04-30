package com.qluasds.travelplanner.tools;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

/**
 * 接口盒子 12306 火车票接口 测试用例（适配你第一张图里的接口地址）
 * 命令行运行：java TrainApiTest 接口地址 通讯KEY 出发地 目的地 日期
 * 示例：java TrainApiTest http://101.35.2.25/api/12306/api2.php 你的通讯KEY 北京 上海 2026-05-01
 */
public class TrainApiTest {
    @Test
    public void testTrainApi() {

        String apiUrl = "http://101.35.2.25/api/12306/api4.php";
        String id = "10016013";
        String key = "2fb893371849b5d009334161fa727292";
        String add = "济南";
        String end = "泰安";
        String y = "2026";
        String m = "4";
        String d = "28";

        HttpClient client = HttpClient.newHttpClient();

        try {
            // 拼接参数（中文自动编码，接口要求格式）
            String params = String.format(
                    "id=%s&key=%s&add=%s&end=%s&y=%s&m=%s&d=%s",
                    id,
                    key,
                    URLEncoder.encode(add, StandardCharsets.UTF_8),
                    URLEncoder.encode(end, StandardCharsets.UTF_8),
                    y, m, d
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
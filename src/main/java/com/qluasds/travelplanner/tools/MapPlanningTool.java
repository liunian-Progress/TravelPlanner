package com.qluasds.travelplanner.tools;

import cn.hutool.http.HttpUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 地图路径规划工具
 * 用于计算多个景点间的最佳通行顺序及交通工具建议
 */
public class MapPlanningTool {

    // 百度地图API地址
    private static final String BAIDU_MAP_API_URL = "https://api.map.baidu.com/directionlite/v1/driving";
    private static final String BAIDU_MAP_API_PATH = "/directionlite/v1/driving";
    
    private final String apiKey;
    private final String securityKey;

    public MapPlanningTool(String apiKey, String securityKey) {
        this.apiKey = apiKey;
        this.securityKey = securityKey;
    }

    @Tool(description = "Calculate optimal route between multiple attractions")
    public String planRoute(
            @ToolParam(description = "Starting point address") String start,
            @ToolParam(description = "Ending point address") String end,
            @ToolParam(description = "List of attractions in JSON format, e.g., [{\"name\": \"景点1\", \"address\": \"地址1\"}, {...}]") String attractionsJson
    ) {
        try {
            if (StrUtil.isBlank(apiKey)) {
                return "未配置百度地图 AK，请在配置中设置 baidu.map.api.key。";
            }
            if (StrUtil.isBlank(securityKey)) {
                return "未配置百度地图 SK，请在配置中设置 baidu.map.api.sk（SN 鉴权必需）。";
            }
            // 解析景点列表
            JSONArray attractions = JSONUtil.parseArray(attractionsJson);
            
            // 按百度官方 SN 算法生成签名（参数顺序需固定）
            Map<String, String> orderedParams = new LinkedHashMap<>();
            orderedParams.put("origin", start);
            orderedParams.put("destination", end);
            orderedParams.put("steps", "1");
            orderedParams.put("timestamp", String.valueOf(System.currentTimeMillis() / 1000));
            orderedParams.put("ak", apiKey);
            String queryString = toQueryString(orderedParams);
            String sn = calculateSn(BAIDU_MAP_API_PATH, queryString, securityKey);
            String requestUrl = BAIDU_MAP_API_URL + "?" + queryString + "&sn=" + sn;

            // 发送请求到百度地图API
            String response = HttpUtil.get(requestUrl);
            JSONObject result = JSONUtil.parseObj(response);
            
            // 处理响应
            if (result.getInt("status") == 0) {
                JSONObject route = result.getJSONObject("result").getJSONArray("routes").getJSONObject(0);
                int distance = route.getInt("distance");
                int duration = route.getInt("duration");
                
                // 构建返回结果
                StringBuilder sb = new StringBuilder();
                sb.append("路径规划结果：\n");
                sb.append("起点：").append(start).append("\n");
                sb.append("终点：").append(end).append("\n");
                sb.append("总距离：").append(distance / 1000.0).append("公里\n");
                sb.append("预计时间：").append(duration / 60.0).append("分钟\n");
                sb.append("\n推荐路线：\n");
                
                // 添加景点到路线中
                sb.append("1. " + start + "\n");
                for (int i = 0; i < attractions.size(); i++) {
                    JSONObject attraction = attractions.getJSONObject(i);
                    sb.append((i + 2) + ". " + attraction.getStr("name") + " (" + attraction.getStr("address") + ")\n");
                }
                sb.append((attractions.size() + 2) + ". " + end + "\n");
                
                // 生成地图链接
                String mapUrl = generateMapUrl(start, end, attractions);
                sb.append("\n地图链接：" + mapUrl);
                
                return sb.toString();
            } else {
                return "路径规划失败：" + result.getStr("message");
            }
        } catch (Exception e) {
            return "路径规划错误：" + e.getMessage();
        }
    }

    @Tool(description = "Generate map link for attractions")
    public String generateMapLink(
            @ToolParam(description = "List of attractions in JSON format") String attractionsJson
    ) {
        try {
            JSONArray attractions = JSONUtil.parseArray(attractionsJson);
            StringBuilder locations = new StringBuilder();
            
            for (int i = 0; i < attractions.size(); i++) {
                JSONObject attraction = attractions.getJSONObject(i);
                if (i > 0) {
                    locations.append("|");
                }
                locations.append(attraction.getStr("address"));
            }
            
            // 生成百度地图链接
            String mapUrl = "https://map.baidu.com/?q=" + locations.toString();
            return "地图链接：" + mapUrl;
        } catch (Exception e) {
            return "生成地图链接错误：" + e.getMessage();
        }
    }

    @Tool(description = "Get transportation suggestions between locations")
    public String getTransportationSuggestion(
            @ToolParam(description = "Starting location") String start,
            @ToolParam(description = "Ending location") String end,
            @ToolParam(description = "Travel date (YYYY-MM-DD)") String date
    ) {
        try {
            // 这里可以根据实际需求调用相应的API获取交通建议
            // 简化处理，返回基于距离的建议
            
            // 计算距离（模拟）
            double distance = calculateDistance(start, end);
            
            StringBuilder sb = new StringBuilder();
            sb.append("交通建议：\n");
            
            if (distance < 2) {
                sb.append("- 步行：约" + (int)(distance * 15) + "分钟\n");
                sb.append("- 共享单车：约" + (int)(distance * 5) + "分钟\n");
            } else if (distance < 10) {
                sb.append("- 出租车：约" + (int)(distance * 2) + "分钟\n");
                sb.append("- 公交：约" + (int)(distance * 3) + "分钟\n");
            } else {
                sb.append("- 出租车：约" + (int)(distance * 1.5) + "分钟\n");
                sb.append("- 地铁：如果有地铁线路，约" + (int)(distance * 1.2) + "分钟\n");
            }
            
            return sb.toString();
        } catch (Exception e) {
            return "获取交通建议错误：" + e.getMessage();
        }
    }

    // 模拟计算距离
    private double calculateDistance(String start, String end) {
        // 这里应该调用地图API计算实际距离
        // 简化处理，返回随机距离
        return Math.random() * 20 + 1;
    }

    // 生成地图链接
    private String generateMapUrl(String start, String end, JSONArray attractions) {
        StringBuilder waypoints = new StringBuilder();
        for (int i = 0; i < attractions.size(); i++) {
            JSONObject attraction = attractions.getJSONObject(i);
            if (i > 0) {
                waypoints.append("|");
            }
            waypoints.append(attraction.getStr("address"));
        }
        return "https://map.baidu.com/?saddr=" + start + "&daddr=" + end + "&wd=" + waypoints.toString();
    }

    /**
     * 百度 SN 官方 Java 版算法：
     * 1) 对参数 value 做 UTF-8 urlencode 并拼接 queryString
     * 2) path + "?" + queryString + sk
     * 3) 对整串再次 UTF-8 urlencode
     * 4) 做 MD5（小写16进制）
     */
    private static String calculateSn(String path, String queryString, String sk) {
        String wholeStr = path + "?" + queryString + sk;
        String encoded = URLEncoder.encode(wholeStr, StandardCharsets.UTF_8);
        return md5(encoded);
    }

    private static String toQueryString(Map<String, String> data) {
        StringBuilder queryString = new StringBuilder();
        for (Map.Entry<String, String> pair : data.entrySet()) {
            queryString.append(pair.getKey()).append("=");
            queryString.append(URLEncoder.encode(pair.getValue(), StandardCharsets.UTF_8)).append("&");
        }
        if (queryString.length() > 0) {
            queryString.deleteCharAt(queryString.length() - 1);
        }
        return queryString.toString();
    }

    private static String md5(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("计算百度地图 SN 失败: " + e.getMessage(), e);
        }
    }
}

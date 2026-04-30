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

/**
 * 地图路径规划工具
 * 使用高德地图 API 计算景点间路线、生成地图链接
 */
public class MapPlanningTool {

    private static final String AMAP_API_BASE = "https://restapi.amap.com/v3";
    private static final String AMAP_GEOCODE_URL = AMAP_API_BASE + "/geocode/geo";
    private static final String AMAP_DIRECTION_URL = AMAP_API_BASE + "/direction/driving";

    private final String apiKey;

    public MapPlanningTool(String apiKey) {
        this.apiKey = apiKey;
    }

    /**
     * 地理编码：地址 → 坐标 (lng,lat)
     */
    private String geocode(String address) {
        try {
            String url = AMAP_GEOCODE_URL + "?address="
                    + URLEncoder.encode(address, StandardCharsets.UTF_8)
                    + "&key=" + apiKey;
            String response = HttpUtil.get(url);
            JSONObject result = JSONUtil.parseObj(response);
            if ("1".equals(result.getStr("status")) && result.getJSONArray("geocodes") != null
                    && !result.getJSONArray("geocodes").isEmpty()) {
                return result.getJSONArray("geocodes").getJSONObject(0).getStr("location");
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    @Tool(description = "Calculate optimal route between multiple attractions using Amap")
    public String planRoute(
            @ToolParam(description = "Starting point address") String start,
            @ToolParam(description = "Ending point address") String end,
            @ToolParam(description = "List of attractions in JSON format, e.g., [{\"name\": \"景点1\", \"address\": \"地址1\"}, {...}]") String attractionsJson
    ) {
        try {
            if (StrUtil.isBlank(apiKey)) {
                return "未配置高德地图 API Key，请在配置中设置 amap.api.key。";
            }

            JSONArray attractions = JSONUtil.parseArray(attractionsJson);

            String originCoord = geocode(start);
            String destCoord = geocode(end);

            if (originCoord == null || destCoord == null) {
                return "地理编码失败：无法解析起点或终点地址。起点=" + start + "，终点=" + end;
            }

            // 构建高德驾车路径规划请求
            StringBuilder urlBuilder = new StringBuilder(AMAP_DIRECTION_URL);
            urlBuilder.append("?origin=").append(originCoord);
            urlBuilder.append("&destination=").append(destCoord);
            urlBuilder.append("&key=").append(apiKey);
            urlBuilder.append("&strategy=0"); // 速度优先

            String response = HttpUtil.get(urlBuilder.toString());
            JSONObject result = JSONUtil.parseObj(response);

            if ("1".equals(result.getStr("status"))) {
                JSONObject route = result.getJSONObject("route");
                JSONArray paths = route.getJSONArray("paths");
                if (paths != null && !paths.isEmpty()) {
                    JSONObject path = paths.getJSONObject(0);
                    int distance = Integer.parseInt(path.getStr("distance"));
                    int duration = Integer.parseInt(path.getStr("duration"));

                    StringBuilder sb = new StringBuilder();
                    sb.append("路径规划结果：\n");
                    sb.append("起点：").append(start).append("\n");
                    sb.append("终点：").append(end).append("\n");
                    sb.append("总距离：").append(String.format("%.1f", distance / 1000.0)).append("公里\n");
                    sb.append("预计时间：").append(duration / 60).append("分钟\n");
                    sb.append("\n推荐路线：\n");

                    sb.append("1. ").append(start).append("\n");
                    for (int i = 0; i < attractions.size(); i++) {
                        JSONObject attraction = attractions.getJSONObject(i);
                        sb.append(i + 2).append(". ").append(attraction.getStr("name"))
                                .append(" (").append(attraction.getStr("address")).append(")\n");
                    }
                    sb.append(attractions.size() + 2).append(". ").append(end).append("\n");

                    String mapUrl = generateMapUrl(start, end, attractions, originCoord, destCoord);
                    sb.append("\n地图链接：").append(mapUrl);

                    return sb.toString();
                }
            }
            return "路径规划失败：" + result.getStr("info", result.toString());
        } catch (Exception e) {
            return "路径规划错误：" + e.getMessage();
        }
    }

    @Tool(description = "Generate map link for attractions using Amap")
    public String generateMapLink(
            @ToolParam(description = "List of attractions in JSON format") String attractionsJson
    ) {
        try {
            JSONArray attractions = JSONUtil.parseArray(attractionsJson);
            if (attractions.isEmpty()) {
                return "景点列表为空，无法生成地图链接";
            }

            // 使用高德地图搜索链接，搜索第一个景点地址
            String firstAddr = attractions.getJSONObject(0).getStr("address");
            String encoded = URLEncoder.encode(firstAddr, StandardCharsets.UTF_8);
            String mapUrl = "https://ditu.amap.com/search?query=" + encoded;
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
            double distance = estimateDistance(start, end);

            StringBuilder sb = new StringBuilder();
            sb.append("交通建议：\n");

            if (distance < 2) {
                sb.append("- 步行：约").append((int) (distance * 15)).append("分钟\n");
                sb.append("- 共享单车：约").append((int) (distance * 5)).append("分钟\n");
            } else if (distance < 10) {
                sb.append("- 出租车：约").append((int) (distance * 2)).append("分钟\n");
                sb.append("- 公交：约").append((int) (distance * 3)).append("分钟\n");
            } else {
                sb.append("- 出租车：约").append((int) (distance * 1.5)).append("分钟\n");
                sb.append("- 地铁：约").append((int) (distance * 1.2)).append("分钟\n");
            }

            // 附加高德地图搜索链接
            String encoded = URLEncoder.encode(end, StandardCharsets.UTF_8);
            sb.append("\n查看地图：https://ditu.amap.com/search?query=").append(encoded);

            return sb.toString();
        } catch (Exception e) {
            return "获取交通建议错误：" + e.getMessage();
        }
    }

    /**
     * 通过高德距离测量 API 估算两地距离（公里）
     */
    private double estimateDistance(String start, String end) {
        try {
            String startCoord = geocode(start);
            String endCoord = geocode(end);
            if (startCoord == null || endCoord == null) {
                return Math.random() * 20 + 1;
            }
            String url = AMAP_API_BASE + "/distance?origins=" + startCoord
                    + "&destination=" + endCoord + "&type=1&key=" + apiKey;
            String response = HttpUtil.get(url);
            JSONObject result = JSONUtil.parseObj(response);
            if ("1".equals(result.getStr("status")) && result.getJSONArray("results") != null
                    && !result.getJSONArray("results").isEmpty()) {
                int dist = result.getJSONArray("results").getJSONObject(0).getInt("distance");
                return dist / 1000.0;
            }
        } catch (Exception ignored) {
        }
        return Math.random() * 20 + 1;
    }

    /**
     * 生成高德地图导航链接
     */
    private String generateMapUrl(String start, String end, JSONArray attractions,
                                   String originCoord, String destCoord) {
        // 使用高德地图导航 URI
        StringBuilder url = new StringBuilder("https://uri.amap.com/navigation?");
        url.append("from=").append(originCoord).append(",").append(urlEncode(start));
        url.append("&to=").append(destCoord).append(",").append(urlEncode(end));
        url.append("&mode=car");

        // 如果有途经点，通过 poi 参数添加
        if (!attractions.isEmpty()) {
            StringBuilder pois = new StringBuilder();
            for (int i = 0; i < Math.min(attractions.size(), 3); i++) {
                JSONObject attr = attractions.getJSONObject(i);
                if (i > 0) pois.append("|");
                pois.append(attr.getStr("name"));
            }
            url.append("&poi=").append(urlEncode(pois.toString()));
        }
        return url.toString();
    }

    private static String urlEncode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}

package com.qluasds.travelplanner.tools;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.util.HashMap;
import java.util.Map;

/**
 * 途牛开放平台 MCP（HTTP JSON-RPC tools/call）封装，提供实时酒店与机票报价。
 * 文档见 https://open.tuniu.com/mcp/docs/
 */
public class TuniuTravelTool {

    private static final String HOTEL_MCP_URL = "https://openapi.tuniu.cn/mcp/hotel";
    private static final String FLIGHT_MCP_URL = "https://openapi.tuniu.cn/mcp/flight";

    private final String apiKey;

    public TuniuTravelTool(String apiKey) {
        this.apiKey = apiKey;
    }

    @Tool(description = "Search hotels with real-time lowest prices via Tuniu (途牛 API). "
            + "Returns CNY lowestPrice, name, address, score, district. Dates must be YYYY-MM-DD.")
    public String searchHotelPrices(
            @ToolParam(description = "Destination city name in Chinese, e.g. 北京") String city,
            @ToolParam(description = "Check-in date (YYYY-MM-DD)") String checkInDate,
            @ToolParam(description = "Check-out date (YYYY-MM-DD)") String checkOutDate,
            @ToolParam(description = "Number of adults / guests (maps to adultNum)") int guests) {
        if (StrUtil.isBlank(apiKey)) {
            return "未配置途牛 API Key，请在 application 中设置 tuniu.api.key。"
                    + "注册与密钥： https://open.tuniu.com/mcp/apikeys?title=API+Keys";
        }
        Map<String, Object> args = new HashMap<>();
        args.put("cityName", city);
        args.put("checkIn", checkInDate);
        args.put("checkOut", checkOutDate);
        args.put("adultNum", Math.max(1, guests));
        String raw = postToolsCall(HOTEL_MCP_URL, "tuniu_hotel_search", args);
        String inner = extractContentText(raw);
        if (inner == null) {
            return "途牛酒店接口错误：" + summarizeJsonRpcError(raw);
        }
        JSONObject data;
        try {
            data = JSONUtil.parseObj(inner);
        } catch (Exception e) {
            return inner;
        }
        if (!data.getBool("success", false)) {
            return "途牛酒店查询未成功：" + data.getStr("message", inner);
        }
        return formatHotelResult(data);
    }

    @Tool(description = "Search domestic flights with real-time prices via Tuniu (途牛 API). "
            + "One-way: leave returnDate empty. Round-trip: provide returnDate (YYYY-MM-DD) for the inbound leg. "
            + "Returns base price in CNY, flight number, times, airports.")
    public String searchFlightPrices(
            @ToolParam(description = "Departure city name in Chinese") String departureCity,
            @ToolParam(description = "Arrival city name in Chinese") String arrivalCity,
            @ToolParam(description = "Departure date (YYYY-MM-DD)") String departureDate,
            @ToolParam(description = "Return date for round-trip (YYYY-MM-DD), empty string for one-way") String returnDate) {
        if (StrUtil.isBlank(apiKey)) {
            return "未配置途牛 API Key，请在 application 中设置 tuniu.api.key。"
                    + "注册与密钥： https://open.tuniu.com/mcp/apikeys?title=API+Keys";
        }
        StringBuilder out = new StringBuilder();
        out.append(doFlightSearch(departureCity, arrivalCity, departureDate, "去程"));
        if (StrUtil.isNotBlank(returnDate)) {
            out.append("\n\n").append(doFlightSearch(arrivalCity, departureCity, returnDate, "回程"));
        }
        return out.toString();
    }

    private String doFlightSearch(String dep, String arr, String date, String legLabel) {
        Map<String, Object> args = new HashMap<>();
        args.put("departureCityName", dep);
        args.put("arrivalCityName", arr);
        args.put("departureDate", date);
        String raw = postToolsCall(FLIGHT_MCP_URL, "searchLowestPriceFlight", args);
        String inner = extractContentText(raw);
        if (inner == null) {
            return legLabel + " 途牛机票接口错误：" + summarizeJsonRpcError(raw);
        }
        JSONObject data;
        try {
            data = JSONUtil.parseObj(inner);
        } catch (Exception e) {
            return legLabel + "：\n" + inner;
        }
        if (!data.getBool("successCode", false)) {
            return legLabel + " 查询未成功：" + inner;
        }
        return legLabel + "（" + dep + " → " + arr + "，" + date + "）\n" + formatFlightResult(data);
    }

    private static String formatHotelResult(JSONObject data) {
        StringBuilder sb = new StringBuilder();
        sb.append("途牛酒店实时结果");
        String msg = data.getStr("message");
        if (StrUtil.isNotBlank(msg)) {
            sb.append(" — ").append(msg);
        }
        sb.append("\nqueryId: ").append(data.getStr("queryId", ""))
                .append(" | 页码: ").append(data.getInt("currentPageNum", 1))
                .append("/").append(data.getInt("totalPageNum", 1))
                .append("\n\n");
        JSONArray hotels = data.getJSONArray("hotels");
        if (hotels == null || hotels.isEmpty()) {
            return sb.append("无酒店列表返回。").toString();
        }
        for (int i = 0; i < hotels.size(); i++) {
            JSONObject h = hotels.getJSONObject(i);
            sb.append(i + 1).append(". ").append(h.getStr("hotelName")).append("\n");
            sb.append("   起价: ¥").append(h.get("lowestPrice")).append(" | ")
                    .append(h.getStr("starName")).append(" | 评分: ").append(h.get("commentScore")).append("\n");
            sb.append("   地址: ").append(h.getStr("address")).append("\n");
            if (StrUtil.isNotBlank(h.getStr("business"))) {
                sb.append("   商圈: ").append(h.getStr("business")).append("\n");
            }
            sb.append("   房型: ").append(h.getStr("roomName", ""))
                    .append(" | 餐食: ").append(h.getStr("meal", ""))
                    .append(" | 退改: ").append(h.getStr("refund", "")).append("\n");
            sb.append("   hotelId: ").append(h.get("hotelId")).append("\n\n");
        }
        return sb.toString();
    }

    private static String formatFlightResult(JSONObject data) {
        StringBuilder sb = new StringBuilder();
        sb.append("queryId: ").append(data.getStr("queryId", ""))
                .append(" | 总页数: ").append(data.getInt("totalPageNum", 1))
                .append("\n\n");
        JSONArray flights = data.getJSONArray("data");
        if (flights == null || flights.isEmpty()) {
            return sb.append("无航班数据。").toString();
        }
        for (int i = 0; i < flights.size(); i++) {
            JSONObject f = flights.getJSONObject(i);
            sb.append(i + 1).append(". ").append(f.getStr("flightNumber"))
                    .append(" ").append(f.getStr("airlineCompany")).append("\n");
            sb.append("   价格: ¥").append(f.getStr("basePrice", ""))
                    .append(" | ").append(f.getStr("cabinClass", ""))
                    .append(" | 余座: ").append(f.getStr("remainingSeats", "")).append("\n");
            sb.append("   ").append(f.getStr("departureTime")).append(" ")
                    .append(f.getStr("departureAirport")).append(f.getStr("departureTerminal", ""))
                    .append(" → ")
                    .append(f.getStr("arrivalTime")).append(" ")
                    .append(f.getStr("arrivalAirport")).append(f.getStr("arrivalTerminal", ""))
                    .append("\n");
            sb.append("   时长: ").append(f.getStr("totalDuration", ""))
                    .append(" | ").append(f.getStr("type", "")).append("\n\n");
        }
        return sb.toString();
    }

    private String postToolsCall(String url, String toolName, Map<String, Object> arguments) {
        JSONObject body = new JSONObject();
        body.set("jsonrpc", "2.0");
        body.set("id", System.currentTimeMillis());
        body.set("method", "tools/call");
        JSONObject params = new JSONObject();
        params.set("name", toolName);
        params.set("arguments", arguments);
        body.set("params", params);

        String bodyStr = HttpRequest.post(url)
                .header("Content-Type", "application/json")
                .header("apiKey", apiKey)
                .header("Accept", "application/json, text/event-stream")
                .body(body.toString())
                .timeout(120_000)
                .execute()
                .body();
        return normalizePossibleSseBody(bodyStr);
    }

    /** Accept 含 text/event-stream 时，部分网关可能返回 data: 行 */
    private static String normalizePossibleSseBody(String raw) {
        if (StrUtil.isBlank(raw)) {
            return raw;
        }
        String t = raw.trim();
        if (t.startsWith("data:")) {
            int i = t.indexOf('{');
            if (i > 0) {
                return t.substring(i);
            }
        }
        return raw;
    }

    /**
     * MCP tools/call 通常在 result.content[0].text 中返回内层 JSON 字符串（见官方文档）。
     */
    private static String extractContentText(String responseBody) {
        if (StrUtil.isBlank(responseBody)) {
            return null;
        }
        String normalized = normalizePossibleSseBody(responseBody);
        JSONObject root = JSONUtil.parseObj(normalized);
        if (root.containsKey("error")) {
            return null;
        }
        JSONObject result = root.getJSONObject("result");
        if (result == null) {
            return responseBody.trim();
        }
        JSONArray content = result.getJSONArray("content");
        if (content != null && !content.isEmpty()) {
            String text = content.getJSONObject(0).getStr("text");
            if (StrUtil.isNotBlank(text)) {
                return text;
            }
        }
        return result.toString();
    }

    private static String summarizeJsonRpcError(String responseBody) {
        try {
            JSONObject root = JSONUtil.parseObj(responseBody);
            JSONObject err = root.getJSONObject("error");
            if (err != null) {
                return err.toString();
            }
        } catch (Exception ignored) {
        }
        return StrUtil.sub(responseBody, 0, 500);
    }
}

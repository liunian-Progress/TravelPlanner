package com.qluasds.travelplanner.tools;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class TrainSearchTool {

    private static final String API_URL = "http://101.35.2.25/api/12306/api4.php";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final String apiId;
    private final String apiKey;

    public TrainSearchTool(String apiId, String apiKey) {
        this.apiId = apiId;
        this.apiKey = apiKey;
    }

    @Tool(description = "查询12306火车票实时信息（车次、出发/到达时间、各等级座位票价）。"
            + "date格式为yyyy-MM-dd，用户未给年份时默认使用当前年份。日期不能是过去。")
    public String searchTrains(
            @ToolParam(description = "出发城市名称，如 济南、北京") String from,
            @ToolParam(description = "到达城市名称，如 泰安、上海") String to,
            @ToolParam(description = "出发日期，格式yyyy-MM-dd，如 2026-04-28。月份和日期不足两位需补零") String date) {

        if (StrUtil.isBlank(apiId) || StrUtil.isBlank(apiKey)) {
            return "未配置12306火车票查询API参数，请在配置中设置 train.api.id 和 train.api.key。";
        }

        try {
            String year, month, day;
            LocalDate today = LocalDate.now();

            date = date.trim();

            if (date.matches("\\d{1,2}-\\d{1,2}")) {
                String[] parts = date.split("-");
                int m = Integer.parseInt(parts[0]);
                int d = Integer.parseInt(parts[1]);
                year = String.valueOf(today.getYear());
                month = pad2(m);
                day = pad2(d);
            } else if (date.matches("\\d{2,4}-\\d{1,2}-\\d{1,2}")) {
                String[] parts = date.split("-");
                year = parts[0];
                month = pad2(Integer.parseInt(parts[1]));
                day = pad2(Integer.parseInt(parts[2]));
            } else {
                return "日期格式无效：" + date + "，请输入 yyyy-MM-dd 或 MM-dd 格式。";
            }

            LocalDate parsed;
            try {
                parsed = LocalDate.parse(year + "-" + month + "-" + day, DATE_FMT);
            } catch (DateTimeParseException e) {
                return "日期解析失败：" + date + "，请输入有效日期。";
            }

            if (parsed.isBefore(today)) {
                return "查询日期 " + year + "-" + month + "-" + day + " 已过去（今天是 " + today.format(DATE_FMT) + "），请提供今天或未来的日期。";
            }

            String params = String.format("id=%s&key=%s&add=%s&end=%s&y=%s&m=%s&d=%s",
                    apiId,
                    apiKey,
                    URLEncoder.encode(from, StandardCharsets.UTF_8),
                    URLEncoder.encode(to, StandardCharsets.UTF_8),
                    year, month, day);

            String fullUrl = API_URL + "?" + params;
            String response = HttpUtil.get(fullUrl, 20000);

            return formatTrainResult(response, from, to, year, month, day);
        } catch (Exception e) {
            return "12306火车票查询失败：" + e.getMessage();
        }
    }

    private static String pad2(int n) {
        return n < 10 ? "0" + n : String.valueOf(n);
    }

    private String formatTrainResult(String response, String from, String to,
                                     String year, String month, String day) {
        if (StrUtil.isBlank(response)) {
            return "查询返回为空，请检查出发/到达城市及日期是否正确。";
        }

        JSONObject root;
        try {
            root = JSONUtil.parseObj(response);
        } catch (Exception e) {
            return response;
        }

        if (root.containsKey("code") && root.getInt("code") != 200) {
            return "查询失败：" + root.getStr("msg", "未知错误");
        }

        Object dataObj = root.get("datas");
        if (dataObj == null) {
            dataObj = root.get("data");
        }
        JSONArray trains;
        if (dataObj instanceof JSONArray) {
            trains = (JSONArray) dataObj;
        } else if (dataObj == null && root.containsKey("train_number")) {
            trains = new JSONArray();
            trains.add(root);
        } else {
            try {
                trains = JSONUtil.parseArray(response);
            } catch (Exception e) {
                return "解析结果失败，原始返回：" + StrUtil.sub(response, 0, 500);
            }
        }

        if (trains == null || trains.isEmpty()) {
            return from + " → " + to + " 未查询到 " + year + "-" + month + "-" + day + " 的火车票信息。";
        }

        StringBuilder sb = new StringBuilder();
        sb.append(from).append(" → ").append(to).append(" ")
                .append(year).append("-").append(month).append("-").append(day)
                .append(" 火车票（共").append(trains.size()).append("趟）：\n\n");

        for (int i = 0; i < trains.size(); i++) {
            JSONObject t = trains.getJSONObject(i);
            String trainOrder = t.getStr("train_order", "");
            String trainType = t.getStr("train_type", "");
            String departStation = t.getStr("depart_name", t.getStr("star_name", ""));
            String arriveStation = t.getStr("arrive_name", "");
            String departTime = t.getStr("depart_time", "");
            String arriveTime = t.getStr("arrive_time", "");
            String allTime = t.getStr("alltime", "");
            String dayDiff = t.getStr("day_difference", "0");

            sb.append(i + 1).append(". ").append(trainOrder).append("（").append(trainType).append("）\n");
            sb.append("   ").append(departStation).append(" ")
                    .append(departTime).append(" → ").append(arriveStation).append(" ")
                    .append(arriveTime);
            if (!"0".equals(dayDiff)) {
                sb.append(" (+").append(dayDiff).append("天)");
            }
            sb.append(" | 历时").append(allTime).append("\n");

            appendPrice(sb, t, "swz", "商务座");
            appendPrice(sb, t, "tdz", "特等座");
            appendPrice(sb, t, "ydz", "一等座");
            appendPrice(sb, t, "edz", "二等座");
            appendPrice(sb, t, "rz", "软座");
            appendPrice(sb, t, "yz", "硬座");
            appendPrice(sb, t, "rw", "软卧");
            appendPrice(sb, t, "yw", "硬卧");
            appendPrice(sb, t, "wz", "无座");

            sb.append("\n");
        }

        return sb.toString();
    }

    private void appendPrice(StringBuilder sb, JSONObject t, String key, String label) {
        String price = t.getStr(key, "");
        if (StrUtil.isNotBlank(price) && !"0.00".equals(price) && !"0".equals(price)) {
            sb.append("   ").append(label).append("：¥").append(price).append("\n");
        }
    }
}

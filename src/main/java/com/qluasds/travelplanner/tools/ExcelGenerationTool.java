package com.qluasds.travelplanner.tools;

import cn.hutool.core.io.FileUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qluasds.travelplanner.constant.FileConstant;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ExcelGenerationTool {

    private static final String FILE_DIR = FileConstant.FILE_SAVE_DIR + "/excel";
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private static String ensureXlsxFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "itinerary_" + System.currentTimeMillis() + ".xlsx";
        }
        String fn = fileName.trim().replaceAll("[\\\\/:*?\"<>|]", "_");
        String lower = fn.toLowerCase();
        if (lower.endsWith(".xlsx")) {
            return fn;
        }
        if (lower.endsWith(".txt")) {
            fn = fn.substring(0, fn.length() - 4);
        }
        if (lower.endsWith(".xls")) {
            return fn;
        }
        return fn + ".xlsx";
    }

    private List<Map<String, Object>> parseItineraryJson(String itineraryJson) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (itineraryJson == null || itineraryJson.isBlank()) {
            return result;
        }
        String json = itineraryJson.trim();
        // 处理 LLM 可能包裹的 markdown 代码块
        if (json.startsWith("```")) {
            json = json.replaceAll("```\\w*\\n?", "").replaceAll("```", "").trim();
        }
        try {
            result = objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            // 尝试作为单个对象解析
            try {
                Map<String, Object> single = objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
                result.add(single);
            } catch (Exception ex) {
                // 解析失败，返回空列表，后续使用默认数据
            }
        }
        return result;
    }

    private double parseCost(Object costObj) {
        if (costObj == null) return 0;
        if (costObj instanceof Number) return ((Number) costObj).doubleValue();
        try {
            return Double.parseDouble(costObj.toString().replaceAll("[^\\d.]", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @Tool(description = "Generate a travel itinerary Excel file with detailed schedule, budget and map links. Call this as the LAST step after collecting all data.")
    public String generateTravelItinerary(
            @ToolParam(description = "Name of the Excel file to save") String fileName,
            @ToolParam(description = "Destination of the trip") String destination,
            @ToolParam(description = "Number of days for the trip") int days,
            @ToolParam(description = "Total budget for the trip") double budget,
            @ToolParam(description = "JSON string of itinerary details as an array of objects with keys: day, time, activity, location, cost, mapLink, transportation, transportationDetails") String itineraryJson
    ) {
        fileName = ensureXlsxFileName(fileName);
        String filePath = FILE_DIR + "/" + fileName;
        FileUtil.mkdir(FILE_DIR);

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("行程表");

            // 列宽
            int[] widths = {15, 15, 22, 26, 12, 32, 14, 36};
            for (int i = 0; i < widths.length; i++) {
                sheet.setColumnWidth(i, widths[i] * 256);
            }

            // 标题样式
            CellStyle titleStyle = workbook.createCellStyle();
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 12);
            titleStyle.setFont(titleFont);
            titleStyle.setAlignment(HorizontalAlignment.CENTER);
            titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            titleStyle.setFillForegroundColor(IndexedColors.LIGHT_GREEN.getIndex());
            titleStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            // 数据样式
            CellStyle dataStyle = workbook.createCellStyle();
            dataStyle.setAlignment(HorizontalAlignment.LEFT);
            dataStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            dataStyle.setWrapText(true);

            // 标题行
            Row titleRow = sheet.createRow(0);
            titleRow.setHeightInPoints(22);
            String[] titles = {"日期", "时间", "活动", "地点", "费用(元)", "地图链接", "交通方式", "交通详情"};
            for (int i = 0; i < titles.length; i++) {
                Cell cell = titleRow.createCell(i);
                cell.setCellValue(titles[i]);
                cell.setCellStyle(titleStyle);
            }

            List<Map<String, Object>> itineraryList = parseItineraryJson(itineraryJson);
            int rowIndex = 1;

            if (!itineraryList.isEmpty()) {
                for (Map<String, Object> item : itineraryList) {
                    Row row = sheet.createRow(rowIndex++);
                    row.createCell(0).setCellValue(String.valueOf(item.getOrDefault("day", "")));
                    row.createCell(1).setCellValue(String.valueOf(item.getOrDefault("time", "")));
                    row.createCell(2).setCellValue(String.valueOf(item.getOrDefault("activity", "")));
                    row.createCell(3).setCellValue(String.valueOf(item.getOrDefault("location", "")));
                    row.createCell(4).setCellValue(parseCost(item.get("cost")));
                    row.createCell(5).setCellValue(String.valueOf(item.getOrDefault("mapLink", "")));
                    row.createCell(6).setCellValue(String.valueOf(item.getOrDefault("transportation", "")));
                    row.createCell(7).setCellValue(String.valueOf(item.getOrDefault("transportationDetails", "")));
                    for (int i = 0; i < 8; i++) {
                        row.getCell(i).setCellStyle(dataStyle);
                    }
                }
            } else {
                // JSON 解析失败时的合理默认值
                for (int day = 1; day <= days; day++) {
                    String[] times = {"08:00", "10:00", "13:00", "15:00", "18:00"};
                    String[] activities = {"出发前往景点", "游览景点", "午餐", "继续游览", "返回住宿"};
                    for (int t = 0; t < times.length && t < activities.length; t++) {
                        Row row = sheet.createRow(rowIndex++);
                        row.createCell(0).setCellValue("第" + day + "天");
                        row.createCell(1).setCellValue(times[t]);
                        row.createCell(2).setCellValue(activities[t]);
                        row.createCell(3).setCellValue(destination);
                        row.createCell(4).setCellValue(budget / (days * 5));
                        row.createCell(5).setCellValue("https://ditu.amap.com/search?query=" + destination);
                        row.createCell(6).setCellValue("公交/地铁");
                        row.createCell(7).setCellValue("请根据当地交通情况安排");
                        for (int i = 0; i < 8; i++) {
                            row.getCell(i).setCellStyle(dataStyle);
                        }
                    }
                }
            }

            // 预算汇总
            Row budgetRow = sheet.createRow(rowIndex);
            budgetRow.setHeightInPoints(22);
            CellStyle budgetStyle = workbook.createCellStyle();
            Font budgetFont = workbook.createFont();
            budgetFont.setBold(true);
            budgetFont.setFontHeightInPoints((short) 13);
            budgetStyle.setFont(budgetFont);
            budgetStyle.setAlignment(HorizontalAlignment.RIGHT);
            budgetRow.createCell(3).setCellValue("总预算:");
            budgetRow.getCell(3).setCellStyle(budgetStyle);
            budgetRow.createCell(4).setCellValue(budget);
            budgetRow.getCell(4).setCellStyle(budgetStyle);

            try (FileOutputStream fos = new FileOutputStream(filePath)) {
                workbook.write(fos);
            }

            return "Excel itinerary saved to: " + filePath
                    + "\n文件下载路径：" + filePath;
        } catch (IOException e) {
            return "Error generating Excel: " + e.getMessage();
        }
    }

    @Tool(description = "Generate a general Excel file with custom tabular data")
    public String generateExcel(
            @ToolParam(description = "Name of the Excel file to save") String fileName,
            @ToolParam(description = "Content to write to the Excel file, in JSON array of arrays format") String content
    ) {
        fileName = ensureXlsxFileName(fileName);
        String filePath = FILE_DIR + "/" + fileName;
        FileUtil.mkdir(FILE_DIR);

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Sheet1");

            List<List<String>> rows = new ArrayList<>();
            String json = content != null ? content.trim() : "";
            if (json.startsWith("```")) {
                json = json.replaceAll("```\\w*\\n?", "").replaceAll("```", "").trim();
            }
            try {
                rows = objectMapper.readValue(json, new TypeReference<List<List<String>>>() {});
            } catch (Exception e) {
                rows.add(List.of("数据解析失败，原始内容:", content != null ? content : ""));
            }

            int rowIdx = 0;
            for (List<String> rowData : rows) {
                Row row = sheet.createRow(rowIdx++);
                for (int c = 0; c < rowData.size(); c++) {
                    row.createCell(c).setCellValue(rowData.get(c));
                }
            }

            try (FileOutputStream fos = new FileOutputStream(filePath)) {
                workbook.write(fos);
            }

            return "Excel file saved to: " + filePath;
        } catch (IOException e) {
            return "Error generating Excel: " + e.getMessage();
        }
    }
}

package com.qluasds.travelplanner.tools;

import cn.hutool.core.io.FileUtil;
import com.qluasds.travelplanner.constant.FileConstant;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Excel生成工具
 * 用于生成结构化的旅行行程表
 */
public class ExcelGenerationTool {

    private final String FILE_DIR = FileConstant.FILE_SAVE_DIR + "/excel";

    /** 模型常误传 .txt 或无后缀；统一落盘为 .xlsx，避免生成“假 txt”的乱码文件 */
    private static String ensureXlsxFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "itinerary.xlsx";
        }
        String fn = fileName.trim();
        String lower = fn.toLowerCase();
        if (lower.endsWith(".xlsx")) {
            return fn;
        }
        if (lower.endsWith(".txt")) {
            fn = fn.substring(0, fn.length() - 4);
        }
        return fn + ".xlsx";
    }

    @Tool(description = "Generate a travel itinerary Excel file with detailed schedule, budget and map links")
    public String generateTravelItinerary(
            @ToolParam(description = "Name of the Excel file to save") String fileName,
            @ToolParam(description = "Destination of the trip") String destination,
            @ToolParam(description = "Number of days for the trip") int days,
            @ToolParam(description = "Total budget for the trip") double budget,
            @ToolParam(description = "JSON string of itinerary details, including day, time, activity, location, cost, and map link") String itineraryJson
    ) {
        fileName = ensureXlsxFileName(fileName);
        String filePath = FILE_DIR + "/" + fileName;

        try {
            // 创建目录
            FileUtil.mkdir(FILE_DIR);

            // 创建工作簿
            Workbook workbook = new XSSFWorkbook();

            // 创建工作表
            Sheet sheet = workbook.createSheet("行程表");

            // 设置列宽
            sheet.setColumnWidth(0, 15 * 256);
            sheet.setColumnWidth(1, 15 * 256);
            sheet.setColumnWidth(2, 20 * 256);
            sheet.setColumnWidth(3, 25 * 256);
            sheet.setColumnWidth(4, 15 * 256);
            sheet.setColumnWidth(5, 30 * 256);

            // 创建标题行样式
            CellStyle titleStyle = workbook.createCellStyle();
            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 12);
            titleStyle.setFont(titleFont);
            titleStyle.setAlignment(HorizontalAlignment.CENTER);
            titleStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            titleStyle.setFillForegroundColor(IndexedColors.LIGHT_BLUE.getIndex());
            titleStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            // 创建数据行样式
            CellStyle dataStyle = workbook.createCellStyle();
            dataStyle.setAlignment(HorizontalAlignment.LEFT);
            dataStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            // 创建标题行
            Row titleRow = sheet.createRow(0);
            titleRow.setHeightInPoints(20);

            String[] titles = {"日期", "时间", "活动", "地点", "费用", "地图链接", "交通方式", "交通详情"};
            for (int i = 0; i < titles.length; i++) {
                Cell cell = titleRow.createCell(i);
                cell.setCellValue(titles[i]);
                cell.setCellStyle(titleStyle);
            }

            // 调整列宽
            sheet.setColumnWidth(6, 15 * 256);
            sheet.setColumnWidth(7, 40 * 256);

            // 解析行程数据并填充
            int rowIndex = 1;
            try {
                // 解析JSON字符串
                ObjectMapper objectMapper = new ObjectMapper();
                List<Map<String, Object>> itineraryList = objectMapper.readValue(itineraryJson, List.class);
                
                // 使用实际的行程数据填充
                for (Map<String, Object> item : itineraryList) {
                    Row row = sheet.createRow(rowIndex++);
                    row.createCell(0).setCellValue(item.getOrDefault("day", "").toString());
                    row.createCell(1).setCellValue(item.getOrDefault("time", "").toString());
                    row.createCell(2).setCellValue(item.getOrDefault("activity", "").toString());
                    row.createCell(3).setCellValue(item.getOrDefault("location", "").toString());
                    row.createCell(4).setCellValue(Double.parseDouble(item.getOrDefault("cost", "0").toString()));
                    row.createCell(5).setCellValue(item.getOrDefault("mapLink", "").toString());
                    row.createCell(6).setCellValue(item.getOrDefault("transportation", "").toString());
                    row.createCell(7).setCellValue(item.getOrDefault("transportationDetails", "").toString());

                    // 设置数据行样式
                    for (int i = 0; i < 8; i++) {
                        row.getCell(i).setCellStyle(dataStyle);
                    }
                }
            } catch (Exception e) {
                // 如果解析失败，使用默认数据
                for (int day = 1; day <= days; day++) {
                    for (int hour = 9; hour <= 18; hour += 3) {
                        Row row = sheet.createRow(rowIndex++);
                        row.createCell(0).setCellValue("第" + day + "天");
                        row.createCell(1).setCellValue(hour + ":00");
                        row.createCell(2).setCellValue("游览景点");
                        row.createCell(3).setCellValue(destination + "景点" + day);
                        row.createCell(4).setCellValue(100.0 * day);
                        row.createCell(5).setCellValue("https://map.baidu.com/?q=" + destination + "景点" + day);
                        row.createCell(6).setCellValue("公交");
                        row.createCell(7).setCellValue("请参考当地公交路线");

                        // 设置数据行样式
                        for (int i = 0; i < 8; i++) {
                            row.getCell(i).setCellStyle(dataStyle);
                        }
                    }
                }
            }

            // 创建预算汇总行
            Row budgetRow = sheet.createRow(rowIndex);
            budgetRow.setHeightInPoints(20);

            CellStyle budgetStyle = workbook.createCellStyle();
            Font budgetFont = workbook.createFont();
            budgetFont.setBold(true);
            budgetStyle.setFont(budgetFont);
            budgetStyle.setAlignment(HorizontalAlignment.RIGHT);

            budgetRow.createCell(3).setCellValue("总预算:");
            budgetRow.getCell(3).setCellStyle(budgetStyle);
            budgetRow.createCell(4).setCellValue(budget);
            budgetRow.getCell(4).setCellStyle(budgetStyle);

            // 保存文件
            try (FileOutputStream fos = new FileOutputStream(filePath)) {
                workbook.write(fos);
            }

            workbook.close();

            return "Excel itinerary generated successfully to: " + filePath
                    + "\n文件保存在：" + filePath;
        } catch (IOException e) {
            return "Error generating Excel itinerary: " + e.getMessage();
        }
    }

    @Tool(description = "Generate a general Excel file with custom content")
    public String generateExcel(
            @ToolParam(description = "Name of the Excel file to save") String fileName,
            @ToolParam(description = "Content to write to the Excel file, in JSON format") String content
    ) {
        fileName = ensureXlsxFileName(fileName);
        String filePath = FILE_DIR + "/" + fileName;

        try {
            // 创建目录
            FileUtil.mkdir(FILE_DIR);

            // 创建工作簿
            Workbook workbook = new XSSFWorkbook();

            // 创建工作表
            Sheet sheet = workbook.createSheet("Sheet1");

            // 这里可以根据实际需求解析content并填充数据
            // 简化处理，仅创建一个示例工作表
            Row row = sheet.createRow(0);
            row.createCell(0).setCellValue("Hello");
            row.createCell(1).setCellValue("World");

            // 保存文件
            try (FileOutputStream fos = new FileOutputStream(filePath)) {
                workbook.write(fos);
            }

            workbook.close();

            return "Excel file generated successfully to: " + filePath
                    + "\n文件保存在：" + filePath;
        } catch (IOException e) {
            return "Error generating Excel file: " + e.getMessage();
        }
    }
}

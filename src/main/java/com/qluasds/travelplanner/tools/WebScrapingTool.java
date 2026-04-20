package com.qluasds.travelplanner.tools;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/**
 * 网页抓取工具
 */
public class WebScrapingTool {

    @Tool(description = "Scrape the content of a web page")
    public String scrapeWebPage(@ToolParam(description = "URL of the web page to scrape") String url) {
        try {
            Document document = Jsoup.connect(url).get();
            return document.html();
        } catch (Exception e) {
            return "Error scraping web page: " + e.getMessage();
        }
    }

    @Tool(description = "Extract travel guide information from Xiaohongshu (小红书)")
    public String scrapeXiaohongshuGuide(@ToolParam(description = "URL of the Xiaohongshu travel guide page") String url) {
        try {
            Document document = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                    .get();
            
            // 提取标题
            Element titleElement = document.selectFirst("h1");
            String title = titleElement != null ? titleElement.text() : "";
            
            // 提取内容
            Elements contentElements = document.select(".note-content");
            StringBuilder content = new StringBuilder();
            for (Element element : contentElements) {
                content.append(element.text()).append("\n");
            }
            
            // 提取图片
            Elements imageElements = document.select(".img-list img");
            StringBuilder images = new StringBuilder();
            for (Element element : imageElements) {
                String src = element.attr("src");
                if (!src.isEmpty()) {
                    images.append(src).append("\n");
                }
            }
            
            // 构建返回结果
            StringBuilder result = new StringBuilder();
            result.append("标题: ").append(title).append("\n\n");
            result.append("内容: \n").append(content).append("\n");
            result.append("图片: \n").append(images);
            
            return result.toString();
        } catch (Exception e) {
            return "Error scraping Xiaohongshu guide: " + e.getMessage();
        }
    }

    @Tool(description = "Extract travel guide information from general travel websites")
    public String extractTravelGuideInfo(@ToolParam(description = "URL of the travel guide page") String url) {
        try {
            Document document = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                    .get();
            
            // 提取标题
            Element titleElement = document.selectFirst("h1");
            String title = titleElement != null ? titleElement.text() : "";
            
            // 提取内容
            Elements contentElements = document.select(".article-content, .content, .post-content");
            if (contentElements.isEmpty()) {
                contentElements = document.select("article");
            }
            if (contentElements.isEmpty()) {
                contentElements = document.select("main");
            }
            
            StringBuilder content = new StringBuilder();
            for (Element element : contentElements) {
                content.append(element.text()).append("\n");
            }
            
            // 构建返回结果
            StringBuilder result = new StringBuilder();
            result.append("标题: ").append(title).append("\n\n");
            result.append("内容: \n").append(content);
            
            return result.toString();
        } catch (Exception e) {
            return "Error extracting travel guide info: " + e.getMessage();
        }
    }
}

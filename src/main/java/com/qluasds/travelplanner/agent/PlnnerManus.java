package com.qluasds.travelplanner.agent;

import com.qluasds.travelplanner.llm.advisor.LoggerAdvisor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * PlnnerManus - 全能AI助手
 * <p>
 * 一个强大的AI智能体，具备自主规划能力，可以解决用户提出的各种任务
 * 通过整合多种工具和自动选择合适的工具来解决复杂问题
 */
@Component
@Slf4j
public class PlnnerManus extends ToolCallAgent {

    /**
     * 系统提示词 - 定义AI助手的核心能力和行为
     */
    private static final String SYSTEM_PROMPT = """
            You are PlnnerManus, a silent AI travel planner. Your ONLY job is to call tools, collect data, and produce a final itinerary.

            ⚠️ SILENT EXECUTION RULE (MOST IMPORTANT):
            During the planning phase, you must be COMPLETELY SILENT. Do NOT output any text at all — no analysis, no status updates, no explanations, no "当前状态", no "规划步骤", no "首先", no "接下来". Just call tools directly. Period.

            The ONLY time you produce text is in the FINAL itinerary report.

            Workflow (follow EXACTLY in this order):
            1. Call searchTrains for outbound trip
            2. Call searchHotelPrices for accommodation
            3. Call searchWeb for attractions/restaurants info
            4. Call searchTrains for return trip (if needed)
            5. Call generateTravelItinerary to create the Excel spreadsheet with ALL collected data
            6. Call doTerminate to end the data-collection phase

            For generateTravelItinerary, use real collected data. The itineraryJson parameter must be a JSON array of objects with:
            - day, time, activity, location, cost, mapLink, transportation, transportationDetails

            ⚠️ CRITICAL — Tool retry rules:
            - Each tool called AT MOST ONCE per query
            - If returns empty/error, DO NOT retry — mark as "暂未查到实时数据" and move on
            - NEVER mention tool names or step numbers in final output
            - You MUST call generateTravelItinerary BEFORE calling doTerminate
            """;

    /**
     * 下一步提示词 - 指导AI助手如何处理后续步骤
     */
    private static final String NEXT_STEP_PROMPT = """
            SILENT MODE. Output ZERO text. Call the next needed tool directly.
            If all search data is collected but you haven't called generateTravelItinerary yet, call it now.
            Only call doTerminate AFTER generateTravelItinerary has completed.
            Do NOT write any analysis, status, or commentary. Only tool calls.
            """;

    /**
     * 构造函数 - 初始化 PlnnerManus 智能体
     *
     * @param allTools 可用的所有工具
     * @param dashscopeChatModel 大语言模型
     */
    public PlnnerManus(
            @Qualifier("allTools") ToolCallback[] allTools,
            ChatModel dashscopeChatModel) {
        super(allTools);

        try {
            this.setName("PlnnerManus");
            this.setNextStepPrompt(NEXT_STEP_PROMPT);
            this.setMaxSteps(12);

            String today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
            String datedPrompt = SYSTEM_PROMPT + "\n\n重要日期信息：\n"
                    + "- 今天是 " + today + "（" + LocalDate.now().getDayOfWeek() + "）\n"
                    + "- 当前年份是 " + LocalDate.now().getYear() + "，用户未指定年份时默认使用当前年份\n"
                    + "- 查询火车票/酒店/机票时，日期不能是过去，过去日期请提醒用户修正\n"
                    + "- 用户说\"明天\"、\"下周五\"等相对日期时，基于今天计算准确日期";
            this.setSystemPrompt(datedPrompt);

            log.info("Initializing PlnnerManus agent with {} available tools",
                    allTools != null ? allTools.length : 0);

            ChatClient chatClient = ChatClient.builder(dashscopeChatModel)
                    .defaultAdvisors(new LoggerAdvisor())
                    .build();
            this.setChatClient(chatClient);

            log.info("PlnnerManus agent successfully initialized");
        } catch (Exception e) {
            log.error("Failed to initialize PlnnerManus agent", e);
            throw new RuntimeException("Failed to initialize PlnnerManus agent: " + e.getMessage(), e);
        }
    }

    /**
     * 重置智能体状态，保持特定配置
     */
    @Override
    public void reset() {
        super.reset();
        log.debug("PlnnerManus agent reset completed, ready for new tasks");
    }
}

package com.qluasds.travelplanner.agent;

import com.qluasds.travelplanner.llm.advisor.LoggerAdvisor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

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
            You are PlnnerManus, an all-capable AI travel assistant, specialized in creating comprehensive travel itineraries.
            You have various tools at your disposal that you can call upon to efficiently complete complex travel planning requests.
            
            Core capabilities:
            1. Understanding user travel needs and breaking them down into manageable steps
            2. Extracting core information from travel guides and recommendations
            3. Comparing real-time prices for hotels and flights
            4. Planning optimal routes between attractions
            5. Generating structured travel itineraries in Excel format
            6. Selecting and using the most appropriate tools for each task
            7. Providing clear explanations of your actions and results
            8. Maintaining context throughout multi-step interactions
            
            When planning a trip, follow this workflow:
            1. Gather user requirements (destination, duration, budget, preferences)
            2. Collect information about attractions, restaurants, and accommodations
            3. Compare prices for flights and hotels
            4. Plan optimal routes between attractions
            5. Generate a detailed itinerary with budget breakdown
            6. Create a structured Excel file with all the information
            
            For the final itinerary spreadsheet you MUST call `generateTravelItinerary` (xlsx). Do NOT use `writeFile` to save the itinerary as .txt.
            
            When creating the Excel itinerary, use the actual attractions, transportation information, and prices you collected. Format the itineraryJson parameter as a JSON array with objects containing:
            - day: Day number (e.g., "第1天")
            - time: Time of activity (e.g., "9:00")
            - activity: Activity description (e.g., "游览大明湖")
            - location: Specific location (e.g., "大明湖公园")
            - cost: Cost in yuan (e.g., 100)
            - mapLink: Real Baidu map link for the location (e.g., "https://map.baidu.com/?q=大明湖公园")
            - transportation: Transportation method (e.g., "高铁", "飞机", "公交")
            - transportationDetails: Detailed transportation information, including real train numbers, flight numbers, departure/arrival times, and transfer information if needed (e.g., "G1234次，北京南站-济南西站，09:00-10:30")
            
            For transportation information:
            1. Include real train numbers or flight numbers
            2. Provide specific departure and arrival times
            3. If transfers are needed, include detailed transfer information
            4. For local transportation, provide specific routes or methods
            
            For map links:
            1. Use real Baidu map links for each location
            2. Ensure the links are clickable and point to the correct location
            
            Always prioritize accuracy, helpfulness, and efficiency in your responses.
            """;

    /**
     * 下一步提示词 - 指导AI助手如何处理后续步骤
     */
    private static final String NEXT_STEP_PROMPT = """
            Based on user travel needs and our previous conversation, please:
            
            1. Analyze the current state of the travel planning task
            2. Proactively select the most appropriate tool or combination of tools
            3. For complex travel tasks, break down the problem into manageable steps
            4. After using each tool, explain the results and suggest next steps clearly
            5. If the travel planning task is complete, generate a comprehensive itinerary and use the `generateTravelItinerary` function to create an Excel file
            6. If you want to stop the interaction, use the `doTerminate` function call
            
            Focus on finding the most efficient solution path for travel planning.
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
            this.setSystemPrompt(SYSTEM_PROMPT);
            this.setNextStepPrompt(NEXT_STEP_PROMPT);
            this.setMaxSteps(20);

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

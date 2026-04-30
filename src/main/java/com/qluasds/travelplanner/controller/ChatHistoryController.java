package com.qluasds.travelplanner.controller;

import com.qluasds.travelplanner.domain.dto.ChatHistoryVO;
import com.qluasds.travelplanner.service.api.ChatHistoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/chat")
@Tag(name = "聊天历史", description = "用户聊天历史记录的查询")
public class ChatHistoryController {

    @Resource
    private ChatHistoryService chatHistoryService;

    @Operation(summary = "获取用户的聊天会话列表")
    @GetMapping("/sessions")
    public ResponseEntity<?> getSessions() {
        List<ChatHistoryVO.ChatSessionVO> sessions = chatHistoryService.getSessions();
        return ResponseEntity.ok(Map.of(
                "code", 0,
                "message", "查询成功",
                "data", sessions
        ));
    }

    @Operation(summary = "获取指定会话的聊天记录")
    @GetMapping("/history/{chatId}")
    public ResponseEntity<?> getHistory(@PathVariable String chatId) {
        List<ChatHistoryVO.ChatMessageVO> messages = chatHistoryService.getMessages(chatId);
        return ResponseEntity.ok(Map.of(
                "code", 0,
                "message", "查询成功",
                "data", messages
        ));
    }
}

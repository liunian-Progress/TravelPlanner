package com.qluasds.travelplanner.service.api;

import com.qluasds.travelplanner.domain.dto.ChatHistoryVO;

import java.util.List;

public interface ChatHistoryService {

    void saveMessage(String chatId, String role, String content);

    void saveMessage(Long userId, String chatId, String role, String content);

    void saveMessages(String chatId, List<ChatHistoryVO.ChatMessageVO> messages);

    List<ChatHistoryVO.ChatMessageVO> getMessages(String chatId);

    List<ChatHistoryVO.ChatSessionVO> getSessions();

    void recordSession(String chatId, String title);
}

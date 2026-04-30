package com.qluasds.travelplanner.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ChatHistoryVO {

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ChatMessageVO {
        private String role;
        private String content;
        private LocalDateTime createTime;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ChatSessionVO {
        private String chatId;
        private String title;
        private LocalDateTime createTime;
        private int messageCount;
    }
}

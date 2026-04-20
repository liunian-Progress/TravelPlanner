package com.qluasds.travelplanner.mapper;

import com.baomidou.mybatisplus.extension.repository.CrudRepository;
import com.qluasds.travelplanner.dao.ChatMessage;
import org.springframework.stereotype.Component;

@Component
public class ChatMessageRepository extends CrudRepository<ChatMessageMapper, ChatMessage> {
}

package com.example.hotel_management_project.Services;

import com.example.hotel_management_project.DTO.Request.ChatRequest;
import com.example.hotel_management_project.DTO.Response.ChatResponse;

public interface AiService {

    ChatResponse chat(ChatRequest request);

    void clearConversation(String conversationId);
}


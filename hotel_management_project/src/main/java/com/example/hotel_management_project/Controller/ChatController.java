package com.example.hotel_management_project.Controller;

import com.example.hotel_management_project.DTO.Request.ChatRequest;
import com.example.hotel_management_project.DTO.Response.ApiResponse;
import com.example.hotel_management_project.DTO.Response.ChatResponse;
import com.example.hotel_management_project.Services.AiService;
import com.example.hotel_management_project.Services.HotelContextService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/ai", "/api/chat"})
public class ChatController {

    private final AiService aiService;
    private final HotelContextService hotelContextService;

    public ChatController(AiService aiService, HotelContextService hotelContextService) {
        this.aiService = aiService;
        this.hotelContextService = hotelContextService;
    }

    @PostMapping("/chat")
    public ResponseEntity<ApiResponse<ChatResponse>> chat(@RequestBody @Valid ChatRequest request) {
        ChatResponse response = aiService.chat(request);
        ApiResponse<ChatResponse> apiResponse = new ApiResponse<>();
        apiResponse.setMessage("Nhận phản hồi từ trợ lý AI thành công");
        apiResponse.setResult(response);
        return ResponseEntity.ok(apiResponse);
    }

    @DeleteMapping("/chat/{conversationId}")
    public ResponseEntity<ApiResponse<Void>> clearChat(@PathVariable String conversationId) {
        aiService.clearConversation(conversationId);
        ApiResponse<Void> apiResponse = new ApiResponse<>();
        apiResponse.setMessage("Đã làm mới cuộc trò chuyện");
        return ResponseEntity.ok(apiResponse);
    }

    @GetMapping("/context")
    public ResponseEntity<ApiResponse<String>> getContext() {
        String context = hotelContextService.buildRealtimeHotelContext();
        ApiResponse<String> apiResponse = new ApiResponse<>();
        apiResponse.setMessage("Lấy ngữ cảnh khách sạn thành công");
        apiResponse.setResult(context);
        return ResponseEntity.ok(apiResponse);
    }
}

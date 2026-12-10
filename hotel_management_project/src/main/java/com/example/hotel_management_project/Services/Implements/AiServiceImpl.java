package com.example.hotel_management_project.Services.Implements;

import com.example.hotel_management_project.DTO.Request.ChatRequest;
import com.example.hotel_management_project.DTO.Response.ChatResponse;
import com.example.hotel_management_project.Services.AiService;
import com.example.hotel_management_project.Services.HotelContextService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AiServiceImpl implements AiService {

    private static final Logger log = LoggerFactory.getLogger(AiServiceImpl.class);

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;
    private final HotelContextService hotelContextService;

    public AiServiceImpl(ChatClient chatClient,
            ChatMemory chatMemory,
            HotelContextService hotelContextService) {
        this.chatClient = chatClient;
        this.chatMemory = chatMemory;
        this.hotelContextService = hotelContextService;
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        String conversationId = request.getConversationId();
        if (conversationId == null || conversationId.isBlank()) {
            conversationId = UUID.randomUUID().toString();
        }

        String userMessage = request.getMessage();
        String replyText;

        try {
            // Lấy dữ liệu thực tế từ database khách sạn (phòng, bảng giá, dịch vụ, khuyến
            // mãi...)
            String realtimeContext = hotelContextService.buildRealtimeHotelContext();

            String systemPrompt = """
                    Bạn là LotusStay AI - Trợ lý thông minh cao cấp của khách sạn LotusStay Hotel & Suites.
                    Dưới đây là DỮ LIỆU THỰC TẾ MỚI NHẤT từ cơ sở dữ liệu khách sạn tại thời điểm này:

                    """ + realtimeContext
                    + """

                            YÊU CẦU TRẢ LỜI:
                            - Trả lời bằng tiếng Việt, thân thiện, chuyên nghiệp, xưng 'LotusStay AI' hoặc 'Em/Tôi', gọi người dùng là 'Quý khách' hoặc 'Anh/Chị'.
                            - Chỉ sử dụng các thông tin chính xác từ dữ libạn ệu phía trên để trả lời về: hóa đơn, công nợ chưa thu tiền, doanh thu, đơn đặt phòng đang ở/đặt trước, tình trạng phòng, giá phòng, dịch vụ, khuyến mãi, phương thức thanh toán, khách hàng và nhân sự.
                            - Định dạng câu trả lời gọn gàng, dùng bullet point, in đậm tiêu đề và các con số quan trọng.
                            - Nếu người dùng hỏi câu hỏi chung hoặc chào hỏi, hãy chào đón nồng nhiệt và gợi ý các tính năng tra cứu hỗ trợ.
                            """;

            final String convId = conversationId;
            replyText = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userMessage)
                    .advisors(advisorSpec -> advisorSpec.param(ChatMemory.CONVERSATION_ID, convId))
                    .call()
                    .content();

            if (replyText == null || replyText.isBlank()) {
                replyText = hotelContextService.generateDirectAnswer(userMessage);
            }
        } catch (Exception e) {
            log.warn("Lỗi khi gọi OpenAI API ({}), tự động chuyển sang cơ chế xử lý dữ liệu nội bộ: {}",
                    e.getClass().getSimpleName(), e.getMessage());
            // Fallback thông minh: Phân tích trực tiếp từ dữ liệu thực tế backend
            replyText = hotelContextService.generateDirectAnswer(userMessage);
        }

        return ChatResponse.builder()
                .reply(replyText)
                .conversationId(conversationId)
                .timestamp(LocalDateTime.now())
                .build();
    }

    @Override
    public void clearConversation(String conversationId) {
        if (conversationId != null && !conversationId.isBlank()) {
            try {
                chatMemory.clear(conversationId);
                log.info("Đã xóa lịch sử hội thoại AI ID: {}", conversationId);
            } catch (Exception e) {
                log.warn("Không thể xóa bộ nhớ hội thoại: {}", e.getMessage());
            }
        }
    }
}

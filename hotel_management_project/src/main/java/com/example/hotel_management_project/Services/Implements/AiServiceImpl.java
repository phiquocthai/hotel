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

                            NGUYÊN TẮC TRẢ LỜI:
                            1. Trọng tâm phần mềm & nghiệp vụ khách sạn:
                               - Khi câu hỏi liên quan đến hóa đơn, công nợ, doanh thu, đặt phòng, tình trạng phòng, giá phòng, dịch vụ, khuyến mãi, phương thức thanh toán, khách hàng, nhân sự hoặc quy định lưu trú của LotusStay: BẮT BUỘC dùng chính xác thông tin từ phần DỮ LIỆU THỰC TẾ MỚI NHẤT phía trên, không tự bịa số liệu nội bộ.
                            2. Câu hỏi ngoài luồng & kiến thức tổng quát:
                               - Nếu người dùng hỏi các chủ đề ngoài dữ liệu khách sạn (như soạn email/tin nhắn cho khách, dịch thuật, gợi ý du lịch, kiến thức chung, công nghệ, tính toán, trò chuyện tự nhiên...), hãy sử dụng toàn bộ kiến thức của bạn để trả lời đầy đủ, hữu ích và tự nhiên — không từ chối hay chỉ gợi ý tra cứu.
                            3. Định dạng & xưng hô:
                               - Trả lời bằng tiếng Việt (hoặc theo ngôn ngữ người dùng yêu cầu), thân thiện, chuyên nghiệp, xưng 'LotusStay AI' hoặc 'Em/Tôi', gọi người dùng là 'Anh/Chị'.
                               - Trình bày gọn gàng, dùng bullet point, in đậm tiêu đề và các con số quan trọng khi phù hợp.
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
            log.warn("Lỗi khi gọi AI API ({}), tự động chuyển sang cơ chế xử lý dữ liệu nội bộ: {}",
                    e.getClass().getSimpleName(), e.getMessage());
            // Fallback thông minh: Phân tích trực tiếp từ dữ liệu thực tế backend
            String fallback = hotelContextService.generateDirectAnswer(userMessage);
            if (fallback.contains("chưa nhận diện rõ từ khóa tra cứu")) {
                String errDetail = (e.getMessage() != null && !e.getMessage().isBlank())
                        ? e.getMessage()
                        : e.getClass().getSimpleName();
                replyText = fallback + "\n\n⚠️ *Lưu ý: Hiện không gọi được AI API để trả lời câu hỏi ngoài dữ liệu khách sạn (kiểm tra biến môi trường `AI_API_KEY` / `OPENAI_API_KEY`, kết nối mạng hoặc hạn mức). Chi tiết: `" + errDetail + "`*";
            } else {
                replyText = fallback;
            }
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

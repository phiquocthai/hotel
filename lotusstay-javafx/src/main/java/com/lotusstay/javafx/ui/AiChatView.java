package com.lotusstay.javafx.ui;

import com.fasterxml.jackson.databind.JsonNode;
import com.lotusstay.javafx.net.ApiClient;
import com.lotusstay.javafx.net.ApiResponse;
import com.lotusstay.javafx.net.ApiService;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Giao diện Trợ lý thông minh LotusStay AI.
 * Kết nối với Spring AI Backend (ChatClient + ChatMemory + Hotel Data RAG Context).
 */
public class AiChatView {

    private static String conversationId = UUID.randomUUID().toString();
    private static VBox messagesBox;
    private static ScrollPane chatScrollPane;
    private static TextField inputField;
    private static Button sendButton;
    private static HBox typingIndicator;

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    public static Node build() {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #0A0D14;");
        root.setPadding(new Insets(20, 24, 20, 24));

        // ── 1. Header ────────────────────────────────────────────────────────
        VBox topBox = new VBox(14);
        topBox.setStyle("-fx-background-color: #10141D; -fx-padding: 16 20; -fx-background-radius: 12; -fx-border-color: #1E2532; -fx-border-radius: 12; -fx-border-width: 1;");

        HBox headerRow = new HBox(12);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        Node aiAvatar = IconUtils.icon("robot", 24, Color.web("#F59E0B"));
        StackPane avatarBadge = new StackPane(aiAvatar);
        avatarBadge.setStyle("-fx-background-color: rgba(245, 158, 11, 0.12); -fx-padding: 10; -fx-background-radius: 10; -fx-border-color: rgba(245, 158, 11, 0.3); -fx-border-radius: 10; -fx-border-width: 1;");

        VBox titleBox = new VBox(3);
        HBox titleWithBadge = new HBox(8);
        titleWithBadge.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("Trợ lý AI LotusStay (AI Assistant)");
        title.setStyle("-fx-font-family: 'Inter', sans-serif; -fx-font-size: 16px; -fx-font-weight: 800; -fx-text-fill: #FFFFFF;");

        Label onlineBadge = new Label("● Trực tuyến & Sẵn sàng");
        onlineBadge.setStyle("-fx-font-family: 'Inter', sans-serif; -fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #10B981; -fx-background-color: rgba(16, 185, 129, 0.12); -fx-padding: 2 8; -fx-background-radius: 6;");

        titleWithBadge.getChildren().addAll(title, onlineBadge);

        Label subtitle = new Label("Tích hợp Spring AI ChatClient & ChatMemory: Truy xuất hóa đơn chưa thu, đặt phòng, doanh thu, phòng trống, dịch vụ & chính sách.");
        subtitle.setStyle("-fx-font-family: 'Inter', sans-serif; -fx-font-size: 12px; -fx-text-fill: #8C9CB2;");
        titleBox.getChildren().addAll(titleWithBadge, subtitle);

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);

        Button newChatBtn = new Button("Đoạn chat mới");
        newChatBtn.setGraphic(IconUtils.icon("refresh", 14, Color.web("#F59E0B")));
        newChatBtn.setGraphicTextGap(8);
        newChatBtn.setStyle("-fx-background-color: #1A2230; -fx-text-fill: #E2E8F0; -fx-border-color: #334155; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 8 16; -fx-font-family: 'Inter', sans-serif; -fx-font-weight: 600; -fx-font-size: 12.5px; -fx-cursor: hand;");
        newChatBtn.setOnAction(e -> startNewConversation());

        headerRow.getChildren().addAll(avatarBadge, titleBox, headerSpacer, newChatBtn);

        // Quick Suggestion Chips (Gợi ý câu hỏi nhanh)
        FlowPane chipsRow = new FlowPane(8, 8);
        chipsRow.setAlignment(Pos.CENTER_LEFT);

        Label chipTitle = new Label("Gợi ý nhanh:");
        chipTitle.setStyle("-fx-font-family: 'Inter', sans-serif; -fx-font-size: 11.5px; -fx-font-weight: 700; -fx-text-fill: #F59E0B;");
        chipsRow.getChildren().add(chipTitle);

        String[] quickPrompts = {
                "Hóa đơn nào chưa thu tiền?",
                "Đơn đặt phòng đang ở & đặt trước?",
                "Thống kê doanh thu & công nợ?",
                "Tình trạng phòng hôm nay?",
                "Bảng giá các loại phòng?",
                "Phương thức thanh toán & STK?"
        };

        for (String prompt : quickPrompts) {
            Button chip = new Button(prompt);
            chip.setStyle("-fx-background-color: #1A2230; -fx-text-fill: #CBD5E1; -fx-border-color: #2D3748; -fx-border-width: 1; -fx-border-radius: 14; -fx-background-radius: 14; -fx-padding: 4 12; -fx-font-family: 'Inter', sans-serif; -fx-font-size: 11.5px; -fx-cursor: hand;");
            chip.setOnMouseEntered(ev -> chip.setStyle("-fx-background-color: #2D3748; -fx-text-fill: #F59E0B; -fx-border-color: #F59E0B; -fx-border-width: 1; -fx-border-radius: 14; -fx-background-radius: 14; -fx-padding: 4 12; -fx-font-family: 'Inter', sans-serif; -fx-font-size: 11.5px; -fx-cursor: hand;"));
            chip.setOnMouseExited(ev -> chip.setStyle("-fx-background-color: #1A2230; -fx-text-fill: #CBD5E1; -fx-border-color: #2D3748; -fx-border-width: 1; -fx-border-radius: 14; -fx-background-radius: 14; -fx-padding: 4 12; -fx-font-family: 'Inter', sans-serif; -fx-font-size: 11.5px; -fx-cursor: hand;"));
            chip.setOnAction(ev -> handleSendMessage(prompt));
            chipsRow.getChildren().add(chip);
        }

        topBox.getChildren().addAll(headerRow, chipsRow);
        root.setTop(topBox);

        // ── 2. Message History Area ──────────────────────────────────────────
        messagesBox = new VBox(16);
        messagesBox.setPadding(new Insets(16, 12, 16, 12));
        messagesBox.setStyle("-fx-background-color: #0A0D14;");

        chatScrollPane = new ScrollPane(messagesBox);
        chatScrollPane.setFitToWidth(true);
        chatScrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        chatScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        chatScrollPane.setStyle("-fx-background-color: #0A0D14; -fx-background: #0A0D14; -fx-border-color: transparent;");
        VBox.setVgrow(chatScrollPane, Priority.ALWAYS);

        // Typing indicator
        typingIndicator = new HBox(8);
        typingIndicator.setAlignment(Pos.CENTER_LEFT);
        typingIndicator.setPadding(new Insets(4, 16, 4, 16));
        typingIndicator.setVisible(false);
        typingIndicator.setManaged(false);

        ProgressIndicator pi = new ProgressIndicator();
        pi.setPrefSize(16, 16);
        pi.setMaxSize(16, 16);

        Label typingText = new Label("LotusStay AI đang suy nghĩ và tra cứu dữ liệu khách sạn...");
        typingText.setStyle("-fx-font-family: 'Inter', sans-serif; -fx-font-size: 12px; -fx-font-style: italic; -fx-text-fill: #94A3B8;");
        typingIndicator.getChildren().addAll(pi, typingText);

        VBox centerBox = new VBox(chatScrollPane, typingIndicator);
        centerBox.setPadding(new Insets(12, 0, 12, 0));
        root.setCenter(centerBox);

        // Add initial greeting message
        addBotMessage("""
                👋 Xin chào! Em là **LotusStay AI** — Trợ lý thông minh cao cấp của khách sạn LotusStay Hotel & Suites.
                
                Em được kết nối trực tiếp với cơ sở dữ liệu thời gian thực của khách sạn để hỗ trợ:
                • 🟢 **Kiểm tra tình trạng phòng:** Tra cứu số phòng trống, đang có khách, đang dọn dẹp...
                • 💎 **Bảng giá & Hạng phòng:** Xem mức giá theo ngày/đêm của từng hạng phòng.
                • 🛎️ **Dịch vụ khách sạn:** Danh sách dịch vụ và biểu phí hiện hành.
                • 🎁 **Khuyến mãi & Giảm giá:** Tra cứu các mã voucher đang có hiệu lực.
                • 💳 **Thanh toán:** Lấy thông tin STK ngân hàng hoặc quy trình thanh toán tiền mặt/chuyển khoản.
                • 🕒 **Quy định:** Chính sách nhận phòng (14:00) và trả phòng (12:00).
                
                Hãy nhập câu hỏi bên dưới hoặc bấm vào các nút gợi ý nhanh để bắt đầu!
                """);

        // ── 3. Bottom Input Bar ──────────────────────────────────────────────
        HBox bottomBar = new HBox(10);
        bottomBar.setAlignment(Pos.CENTER);
        bottomBar.setStyle("-fx-background-color: #10141D; -fx-padding: 12 16; -fx-background-radius: 12; -fx-border-color: #1E2532; -fx-border-radius: 12; -fx-border-width: 1;");

        inputField = new TextField();
        inputField.setPromptText("Nhập câu hỏi hoặc yêu cầu cho Trợ lý AI (nhấn Enter để gửi)...");
        inputField.setStyle("-fx-background-color: #1A2230; -fx-text-fill: #FFFFFF; -fx-prompt-text-fill: #64748B; -fx-border-color: #334155; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 10 14; -fx-font-family: 'Inter', sans-serif; -fx-font-size: 13px;");
        HBox.setHgrow(inputField, Priority.ALWAYS);

        inputField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                handleSendMessage(inputField.getText());
            }
        });

        sendButton = new Button("Gửi");
        sendButton.setGraphic(IconUtils.icon("send", 14, Color.web("#0A0D14")));
        sendButton.setGraphicTextGap(8);
        sendButton.setStyle("-fx-background-color: #F59E0B; -fx-text-fill: #0A0D14; -fx-font-family: 'Inter', sans-serif; -fx-font-weight: 700; -fx-font-size: 13px; -fx-padding: 10 20; -fx-background-radius: 8; -fx-cursor: hand;");
        sendButton.setOnAction(e -> handleSendMessage(inputField.getText()));

        bottomBar.getChildren().addAll(inputField, sendButton);
        root.setBottom(bottomBar);

        return root;
    }

    private static void handleSendMessage(String rawText) {
        if (rawText == null || rawText.trim().isEmpty()) return;
        String text = rawText.trim();
        inputField.clear();

        // 1. Hiển thị tin nhắn người dùng
        addUserMessage(text);

        // 2. Bật trạng thái loading
        setLoading(true);

        // 3. Gọi API bất đồng bộ (tránh đơ giao diện)
        CompletableFuture.runAsync(() -> {
            try {
                ApiResponse<JsonNode> resp = ApiService.sendAiChat(text, conversationId);
                Platform.runLater(() -> {
                    setLoading(false);
                    if (resp != null && resp.result != null) {
                        JsonNode r = resp.result;
                        String reply = r.has("reply") ? r.get("reply").asText() : "";
                        if (r.has("conversationId") && !r.get("conversationId").isNull()) {
                            conversationId = r.get("conversationId").asText();
                        }
                        if (reply.isBlank()) {
                            reply = "Dạ, em không nhận được phản hồi. Quý khách vui lòng thử lại ạ!";
                        }
                        addBotMessage(reply);
                    } else {
                        String errMsg = resp != null && resp.message != null ? resp.message : "Không nhận được phản hồi từ máy chủ AI.";
                        addBotMessage("⚠️ " + errMsg);
                    }
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    setLoading(false);
                    addBotMessage("⚠️ Đã có lỗi xảy ra khi kết nối: " + ex.getMessage());
                });
            }
        });
    }

    private static void addUserMessage(String message) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.TOP_RIGHT);

        VBox bubble = new VBox(4);
        bubble.setMaxWidth(680);
        bubble.setStyle("-fx-background-color: #1E293B; -fx-padding: 12 16; -fx-background-radius: 14 14 2 14; -fx-border-color: #F59E0B; -fx-border-width: 1; -fx-border-radius: 14 14 2 14;");

        Label msgLabel = new Label(message);
        msgLabel.setWrapText(true);
        msgLabel.setStyle("-fx-font-family: 'Inter', sans-serif; -fx-font-size: 13.5px; -fx-text-fill: #FFFFFF;");

        Label timeLabel = new Label(LocalTime.now().format(TIME_FMT));
        timeLabel.setStyle("-fx-font-family: 'Inter', sans-serif; -fx-font-size: 10px; -fx-text-fill: #94A3B8;");
        timeLabel.setAlignment(Pos.CENTER_RIGHT);

        bubble.getChildren().addAll(msgLabel, timeLabel);

        Label userAvatar = new Label("TÔI");
        userAvatar.setStyle("-fx-background-color: #F59E0B; -fx-text-fill: #0A0D14; -fx-font-weight: 800; -fx-font-size: 10px; -fx-padding: 6 8; -fx-background-radius: 6;");

        row.getChildren().addAll(bubble, userAvatar);
        messagesBox.getChildren().add(row);
        scrollToBottom();
    }

    private static void addBotMessage(String markdownText) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.TOP_LEFT);

        Node botIcon = IconUtils.icon("robot", 18, Color.web("#F59E0B"));
        StackPane botBadge = new StackPane(botIcon);
        botBadge.setStyle("-fx-background-color: rgba(245, 158, 11, 0.15); -fx-padding: 8; -fx-background-radius: 8; -fx-border-color: rgba(245, 158, 11, 0.3); -fx-border-radius: 8; -fx-border-width: 1;");

        VBox bubble = new VBox(6);
        bubble.setMaxWidth(720);
        bubble.setStyle("-fx-background-color: #141A24; -fx-padding: 14 18; -fx-background-radius: 2 14 14 14; -fx-border-color: #232D3F; -fx-border-width: 1; -fx-border-radius: 2 14 14 14;");

        Node formattedContent = parseMarkdownText(markdownText);

        Label timeLabel = new Label("LotusStay AI • " + LocalTime.now().format(TIME_FMT));
        timeLabel.setStyle("-fx-font-family: 'Inter', sans-serif; -fx-font-size: 10px; -fx-text-fill: #64748B;");

        bubble.getChildren().addAll(formattedContent, timeLabel);
        row.getChildren().addAll(botBadge, bubble);

        messagesBox.getChildren().add(row);
        scrollToBottom();
    }

    private static Node parseMarkdownText(String text) {
        VBox container = new VBox(4);
        String[] lines = text.split("\n");

        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                container.getChildren().add(new Region() {{ setMinHeight(6); }});
                continue;
            }

            TextFlow flow = new TextFlow();
            flow.setMaxWidth(680);

            // Xử lý bullet point
            if (line.startsWith("•") || line.startsWith("-") || line.startsWith("*")) {
                Text bullet = new Text(" •  ");
                bullet.setFill(Color.web("#F59E0B"));
                bullet.setFont(Font.font("Inter", FontWeight.BOLD, 13.5));
                flow.getChildren().add(bullet);
                line = line.substring(1).trim();
            }

            // Phân tích cú pháp in đậm **...** hoặc inline code `...`
            int idx = 0;
            while (idx < line.length()) {
                int boldStart = line.indexOf("**", idx);
                int codeStart = line.indexOf("`", idx);

                if (boldStart != -1 && (codeStart == -1 || boldStart < codeStart)) {
                    int boldEnd = line.indexOf("**", boldStart + 2);
                    if (boldEnd != -1) {
                        if (boldStart > idx) {
                            Text plain = new Text(line.substring(idx, boldStart));
                            plain.setFill(Color.web("#E2E8F0"));
                            plain.setFont(Font.font("Inter", FontWeight.NORMAL, 13));
                            flow.getChildren().add(plain);
                        }
                        Text bold = new Text(line.substring(boldStart + 2, boldEnd));
                        bold.setFill(Color.web("#FFFFFF"));
                        bold.setFont(Font.font("Inter", FontWeight.BOLD, 13));
                        flow.getChildren().add(bold);
                        idx = boldEnd + 2;
                        continue;
                    }
                } else if (codeStart != -1) {
                    int codeEnd = line.indexOf("`", codeStart + 1);
                    if (codeEnd != -1) {
                        if (codeStart > idx) {
                            Text plain = new Text(line.substring(idx, codeStart));
                            plain.setFill(Color.web("#E2E8F0"));
                            plain.setFont(Font.font("Inter", FontWeight.NORMAL, 13));
                            flow.getChildren().add(plain);
                        }
                        Text code = new Text(line.substring(codeStart + 1, codeEnd));
                        code.setFill(Color.web("#F59E0B"));
                        code.setFont(Font.font("Consolas", FontWeight.BOLD, 13));
                        flow.getChildren().add(code);
                        idx = codeEnd + 1;
                        continue;
                    }
                }

                Text remaining = new Text(line.substring(idx));
                remaining.setFill(Color.web("#E2E8F0"));
                remaining.setFont(Font.font("Inter", FontWeight.NORMAL, 13));
                flow.getChildren().add(remaining);
                break;
            }

            container.getChildren().add(flow);
        }

        return container;
    }

    private static void setLoading(boolean loading) {
        typingIndicator.setVisible(loading);
        typingIndicator.setManaged(loading);
        sendButton.setDisable(loading);
        inputField.setDisable(loading);
        if (loading) {
            scrollToBottom();
        } else {
            inputField.requestFocus();
        }
    }

    private static void scrollToBottom() {
        Platform.runLater(() -> {
            chatScrollPane.layout();
            chatScrollPane.setVvalue(1.0);
        });
    }

    private static void startNewConversation() {
        String oldConv = conversationId;
        conversationId = UUID.randomUUID().toString();
        ApiService.clearAiChat(oldConv);
        messagesBox.getChildren().clear();
        addBotMessage("✨ Đã bắt đầu cuộc hội thoại mới! LotusStay AI sẵn sàng hỗ trợ Quý khách.");
    }
}


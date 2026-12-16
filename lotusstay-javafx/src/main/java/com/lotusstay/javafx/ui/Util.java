package com.lotusstay.javafx.ui;

import com.lotusstay.javafx.model.Booking;
import com.lotusstay.javafx.net.ApiClient;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public class Util {

    public static void applyTheme(Alert a) {
        try {
            DialogPane pane = a.getDialogPane();
            if (pane != null) {
                if (Util.class.getResource("/com/lotusstay/javafx/theme.css") != null) {
                    pane.getStylesheets().add(
                            Util.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());
                }
                pane.setMinWidth(520);
                pane.setPrefWidth(540);
                pane.setMaxWidth(700);
                pane.setMinHeight(Region.USE_PREF_SIZE);

                String txt = a.getContentText();
                if (txt != null && !txt.isBlank() && (pane.getContent() == null || pane.getContent() instanceof Label)) {
                    Label msgLbl = new Label(txt);
                    msgLbl.setWrapText(true);
                    msgLbl.setMinHeight(Region.USE_PREF_SIZE);
                    msgLbl.setPrefWidth(490);
                    msgLbl.setMaxWidth(650);
                    msgLbl.setMaxHeight(Double.MAX_VALUE);
                    msgLbl.setStyle("-fx-font-family: 'Segoe UI', 'Inter', sans-serif; -fx-font-size: 13.5px; -fx-text-fill: #E2E8F0; -fx-line-spacing: 3; -fx-padding: 0;");
                    VBox wrapper = new VBox(msgLbl);
                    wrapper.setPadding(new Insets(16, 24, 16, 24));
                    wrapper.setMinHeight(Region.USE_PREF_SIZE);
                    pane.setContent(wrapper);
                }
                Node hdrLbl = pane.lookup(".header-panel .label");
                if (hdrLbl instanceof Label hl) {
                    hl.setWrapText(true);
                    hl.setMinHeight(Region.USE_PREF_SIZE);
                }
            }
        } catch (Exception ignored) {}
    }

    public static void error(String message) {
        Alert a = new Alert(Alert.AlertType.ERROR, message);
        a.setTitle("Lỗi");
        a.setHeaderText("Có lỗi xảy ra");
        applyTheme(a);
        a.showAndWait();
    }

    public static void info(String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, message);
        a.setTitle("Thông báo");
        a.setHeaderText(null);
        applyTheme(a);
        a.showAndWait();
    }

    public static void success(String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, message);
        a.setTitle("Thành công");
        a.setHeaderText("Thông báo");
        applyTheme(a);
        a.showAndWait();
    }

    public static void warning(String message) {
        Alert a = new Alert(Alert.AlertType.WARNING, message);
        a.setTitle("Cảnh báo");
        a.setHeaderText("Cảnh báo hệ thống");
        applyTheme(a);
        a.showAndWait();
    }

    /** Form xác nhận dùng chung cho toàn hệ thống (Dark Luxury Theme, nút tiếng Việt). */
    public static void confirm(String title, String headerText, String contentText,
                               String okLabel, String cancelLabel, Runnable onConfirm) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title != null && !title.isBlank() ? title : "Xác nhận");
        alert.setHeaderText(headerText != null && !headerText.isBlank() ? headerText : "Xác nhận thao tác");
        alert.setContentText(contentText != null && !contentText.isBlank()
                ? contentText
                : "Bạn có chắc chắn muốn thực hiện thao tác này không?");

        ButtonType okBtn = new ButtonType(
                okLabel != null && !okLabel.isBlank() ? okLabel : "Xác nhận",
                ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelBtn = new ButtonType(
                cancelLabel != null && !cancelLabel.isBlank() ? cancelLabel : "Hủy bỏ",
                ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(okBtn, cancelBtn);

        applyTheme(alert);
        DialogPane pane = alert.getDialogPane();
        if (pane != null) {
            Node okNode = pane.lookupButton(okBtn);
            if (okNode instanceof Button b) {
                b.setDefaultButton(true);
            }
            Node cancelNode = pane.lookupButton(cancelBtn);
            if (cancelNode instanceof Button b) {
                b.setCancelButton(true);
            }
        }

        alert.showAndWait().filter(bt -> bt == okBtn).ifPresent(bt -> {
            if (onConfirm != null) onConfirm.run();
        });
    }

    /** Form xác nhận xóa dùng chung cho toàn bộ bảng dữ liệu trong LotusStay. */
    public static void confirmDelete(String title, String headerText, String contentText, Runnable onConfirm) {
        String body = (contentText != null && !contentText.isBlank())
                ? contentText
                : "Bạn có chắc chắn muốn xóa mục này không? Dữ liệu đã xóa sẽ không thể phục hồi.";
        confirm(
                title != null && !title.isBlank() ? title : "Xác nhận xóa",
                headerText != null && !headerText.isBlank() ? headerText : "Xác nhận xóa dữ liệu",
                body,
                "Xác nhận xóa",
                "Hủy bỏ",
                onConfirm
        );
    }

    /**
     * Cấu hình cột STT đánh số thứ tự liên tiếp 1, 2, 3... theo trang hiện tại
     * (không hiển thị khóa chính id trong CSDL; vẫn giữ nguyên model.id cho Sửa/Xóa/Thao tác).
     */
    public static <T> void setupSequentialSttColumn(
            TableColumn<T, String> col,
            IntSupplier pageSupplier,
            IntSupplier pageSizeSupplier,
            String cellStyle,
            Pos alignment) {
        col.setCellValueFactory(d -> new SimpleStringProperty(""));
        col.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() < 0 || getTableView() == null
                        || getTableView().getItems() == null
                        || getIndex() >= getTableView().getItems().size()) {
                    setText(null);
                    setGraphic(null);
                } else {
                    int pageIdx = pageSupplier != null ? Math.max(1, pageSupplier.getAsInt()) : 1;
                    int pageSize = pageSizeSupplier != null ? Math.max(1, pageSizeSupplier.getAsInt()) : 10;
                    setText(String.valueOf((pageIdx - 1) * pageSize + getIndex() + 1));
                    setGraphic(null);
                    if (cellStyle != null && !cellStyle.isBlank()) {
                        setStyle(cellStyle);
                    }
                    setAlignment(alignment != null ? alignment : Pos.CENTER_LEFT);
                }
            }
        });
    }

    /**
     * Gọi API ở luồng nền, trả kết quả về luồng JavaFX qua onSuccess;
     * Tự động lấy và hiển thị đúng thông báo (message) do backend trả về nếu có.
     * Nếu xảy ra lỗi, hiển thị đúng mã/nội dung lỗi từ backend.
     */
    public static <T> void runAsync(Supplier<T> apiCall, Consumer<T> onSuccess) {
        new Thread(() -> {
            try {
                ApiClient.clearLastMessage();
                T result = apiCall.get();
                String serverMsg = ApiClient.getLastMessage();
                Platform.runLater(() -> {
                    if (serverMsg != null && !serverMsg.isBlank()) {
                        success(serverMsg);
                    }
                    if (onSuccess != null) {
                        onSuccess.accept(result);
                    }
                });
            } catch (ApiClient.ApiException ex) {
                Platform.runLater(() -> error(ex.getMessage()));
            } catch (Exception ex) {
                Platform.runLater(() -> error("Lỗi không xác định: " + ex.getMessage()));
            }
        }).start();
    }

    /**
     * Dùng cho các action không trả dữ liệu (ví dụ delete) nhưng vẫn cần chạy nền + callback khi xong.
     * Tự động hiển thị đúng thông báo thành công từ backend nếu có.
     */
    public static void runAsyncVoid(Runnable apiCall, Runnable onSuccess) {
        new Thread(() -> {
            try {
                ApiClient.clearLastMessage();
                apiCall.run();
                String serverMsg = ApiClient.getLastMessage();
                Platform.runLater(() -> {
                    if (serverMsg != null && !serverMsg.isBlank()) {
                        success(serverMsg);
                    }
                    if (onSuccess != null) {
                        onSuccess.run();
                    }
                });
            } catch (ApiClient.ApiException ex) {
                Platform.runLater(() -> error(ex.getMessage()));
            } catch (Exception ex) {
                Platform.runLater(() -> error("Lỗi không xác định: " + ex.getMessage()));
            }
        }).start();
    }

    public static String money(BigDecimal v) {
        if (v == null) return "0 ₫";
        return String.format("%,.0f ₫", v);
    }

    /**
     * Bọc nội dung form trong ScrollPane dọc để không bị tràn/cắt nút xác nhận
     * trên các màn hình có chiều cao hạn chế.
     */
    public static ScrollPane setScrollableContent(Dialog<?> dialog, Region content, double capHeight) {
        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sp.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        sp.setStyle("-fx-background: transparent; -fx-background-color: transparent; -fx-border-color: transparent;");

        double screenW = Screen.getPrimary().getVisualBounds().getWidth();
        double screenH = Screen.getPrimary().getVisualBounds().getHeight();
        double maxH = Math.max(380, Math.min(capHeight, screenH - 180));
        sp.setPrefHeight(maxH);
        sp.setMaxHeight(maxH);
        if (content.getPrefWidth() > 0) {
            double vpW = Math.min(content.getPrefWidth() + 18, screenW - 80);
            sp.setPrefViewportWidth(vpW);
            dialog.getDialogPane().setPrefWidth(vpW + 48);
        }

        dialog.setResizable(true);
        dialog.getDialogPane().setContent(sp);
        dialog.getDialogPane().setMaxHeight(screenH - 40);
        dialog.getDialogPane().setMaxWidth(screenW - 40);
        return sp;
    }

    /**
     * Đồng bộ giá trị người dùng gõ tay trong ô DatePicker trước khi đọc getValue().
     */
    public static LocalDate commitAndGetDate(DatePicker dp) {
        if (dp == null) {
            return null;
        }
        String text = dp.getEditor() != null ? dp.getEditor().getText() : null;
        if (text == null || text.isBlank()) {
            dp.setValue(null);
            return null;
        }
        LocalDate parsed = parseFlexibleDate(text);
        if (parsed != null) {
            dp.setValue(parsed);
        }
        return dp.getValue();
    }

    /**
     * Tạo khung trường nhập liệu gồm nhãn rõ nét phía trên và control phía dưới.
     */
    public static VBox labeledField(String label, Node field) {
        Label l = new Label(label);
        l.getStyleClass().add("form-label");
        return new VBox(5, l, field);
    }

    /**
     * Tạo khung card nhóm trường nhập liệu có viền màu nhấn nổi bật dùng thống nhất trong các modal.
     */
    public static VBox createSectionCard(String title, String accentHex) {
        VBox card = new VBox(10);
        card.setStyle("-fx-background-color: #111827; -fx-padding: 13 15; -fx-background-radius: 10; "
                + "-fx-border-color: " + accentHex + "88; -fx-border-width: 1.3; -fx-border-radius: 10;");
        if (title != null && !title.isBlank()) {
            Label secTitle = new Label(title);
            secTitle.setStyle("-fx-font-size: 12px; -fx-font-weight: 800; -fx-text-fill: " + accentHex
                    + "; -fx-letter-spacing: 0.4px;");
            card.getChildren().add(secTitle);
        }
        return card;
    }

    /**
     * Tạo hàng tiêu đề đầu form modal gồm tiêu đề màu nổi và badge ngữ cảnh.
     */
    public static HBox createDialogTopBanner(String titleText, String badgeText, String badgeColorHex) {
        Label title = new Label(titleText);
        title.setStyle("-fx-font-size: 16.5px; -fx-font-weight: 800; -fx-text-fill: #F59E0B;");
        title.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getChildren().add(title);

        if (badgeText != null && !badgeText.isBlank()) {
            Label badge = new Label(badgeText);
            badge.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
            badge.setStyle("-fx-background-color: " + badgeColorHex + "22; -fx-text-fill: " + badgeColorHex
                    + "; -fx-border-color: " + badgeColorHex + "66; -fx-border-radius: 6; -fx-background-radius: 6; "
                    + "-fx-padding: 3 10; -fx-font-size: 11.5px; -fx-font-weight: 800;");
            row.getChildren().add(badge);
        }
        return row;
    }

    /**
     * Việt hóa và gán style nổi bật cho nút OK / Cancel mặc định của Dialog.
     */
    public static void styleDialogButtons(Dialog<?> dialog, String okLabel, String cancelLabel) {
        if (dialog == null || dialog.getDialogPane() == null) {
            return;
        }
        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        if (okBtn != null) {
            if (okLabel != null && !okLabel.isBlank()) {
                okBtn.setText(okLabel);
            }
            okBtn.getStyleClass().add("btn-gold");
            okBtn.setMinWidth(Region.USE_PREF_SIZE);
        }
        Button cancelBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL);
        if (cancelBtn != null) {
            if (cancelLabel != null && !cancelLabel.isBlank()) {
                cancelBtn.setText(cancelLabel);
            }
            cancelBtn.setMinWidth(Region.USE_PREF_SIZE);
        }
    }

    /**
     * Định dạng DatePicker theo chuẩn Việt Nam dd/MM/yyyy và hỗ trợ nhập tay linh hoạt.
     */
    public static void applyVnDateFormat(DatePicker... pickers) {
        if (pickers == null) {
            return;
        }
        DateTimeFormatter vnDate = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        for (DatePicker dp : pickers) {
            if (dp == null) {
                continue;
            }
            dp.setPromptText("dd/MM/yyyy");
            dp.setConverter(new StringConverter<>() {
                @Override
                public String toString(LocalDate date) {
                    return date != null ? vnDate.format(date) : "";
                }

                @Override
                public LocalDate fromString(String text) {
                    if (text == null || text.isBlank()) {
                        return null;
                    }
                    LocalDate parsed = parseFlexibleDate(text);
                    return parsed != null ? parsed : dp.getValue();
                }
            });
        }
    }

    public static final long MAX_IMAGE_SIZE_BYTES = 10 * 1024 * 1024L;

    public static final class ImageUploadField {
        private final VBox container;
        private final String[] retainedUrl;
        private final File[] selectedFile;

        private ImageUploadField(VBox container, String[] retainedUrl, File[] selectedFile) {
            this.container = container;
            this.retainedUrl = retainedUrl;
            this.selectedFile = selectedFile;
        }

        public VBox getContainer() {
            return container;
        }

        public String resolveFinalImagePath(Function<File, String> uploader) {
            if (selectedFile[0] != null) {
                return uploader.apply(selectedFile[0]);
            }
            return retainedUrl[0];
        }
    }

    public static String resolveImageUrl(String rawPath) {
        if (rawPath == null || rawPath.isBlank()) {
            return null;
        }
        String p = rawPath.trim();
        if (p.startsWith("http://") || p.startsWith("https://") || p.startsWith("file:/")) {
            return p;
        }
        File f = new File(p);
        if (f.exists() && f.isFile()) {
            return f.toURI().toString();
        }
        String normalized = p.startsWith("/") ? p : "/" + p;
        return ApiClient.BASE_URL + normalized;
    }

    public static Node createImageThumbnail(String imagePath, double width, double height,
            String emptyText, String previewTitle, String emptyTooltip) {
        StackPane box = new StackPane();
        box.setMinSize(width, height);
        box.setPrefSize(width, height);
        box.setMaxSize(width, height);
        box.setStyle(
                "-fx-background-color: #0F172A; -fx-border-color: rgba(148, 163, 184, 0.28); " +
                        "-fx-border-radius: 6; -fx-background-radius: 6;");

        String resolvedUrl = resolveImageUrl(imagePath);
        if (resolvedUrl == null) {
            Label empty = new Label(emptyText);
            empty.setWrapText(true);
            empty.setAlignment(Pos.CENTER);
            empty.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 11px; -fx-text-alignment: center; -fx-padding: 4;");
            box.getChildren().add(empty);
            if (emptyTooltip != null && !emptyTooltip.isBlank()) {
                Tooltip.install(box, new Tooltip(emptyTooltip));
            }
            return box;
        }

        ImageView iv = new ImageView();
        iv.setFitWidth(Math.max(20, width - 4));
        iv.setFitHeight(Math.max(20, height - 4));
        iv.setPreserveRatio(true);
        iv.setSmooth(true);

        Label placeholder = new Label("...");
        placeholder.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 10px;");
        box.getChildren().add(placeholder);

        Image image = new Image(resolvedUrl, Math.max(width * 2, 160), Math.max(height * 2, 120), true, true, true);
        image.errorProperty().addListener((obs, o, isErr) -> {
            if (isErr) {
                Platform.runLater(() -> {
                    Label err = new Label("Lỗi");
                    err.setStyle("-fx-text-fill: #EF4444; -fx-font-size: 10px;");
                    box.getChildren().setAll(err);
                });
            }
        });
        image.progressProperty().addListener((obs, o, p) -> {
            if (p.doubleValue() >= 1.0 && !image.isError()) {
                Platform.runLater(() -> {
                    iv.setImage(image);
                    box.getChildren().setAll(iv);
                });
            }
        });
        if (image.getProgress() >= 1.0 && !image.isError()) {
            iv.setImage(image);
            box.getChildren().setAll(iv);
        } else if (image.isError()) {
            Label err = new Label("Lỗi");
            err.setStyle("-fx-text-fill: #EF4444; -fx-font-size: 10px;");
            box.getChildren().setAll(err);
        }

        box.setStyle(box.getStyle() + " -fx-cursor: hand;");
        Tooltip.install(box, new Tooltip("Bấm để xem ảnh lớn"));
        box.setOnMouseClicked(e -> {
            e.consume();
            showImagePreviewModal(previewTitle, resolvedUrl);
        });
        return box;
    }

    public static void showImagePreviewModal(String title, String resolvedUrl) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle(title != null && !title.isBlank() ? title : "Xem ảnh");

        VBox root = new VBox(14);
        root.setPadding(new Insets(20));
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: #0F172A;");

        Label lbl = new Label(title != null && !title.isBlank() ? title : "Hình ảnh");
        lbl.setStyle("-fx-font-size: 15px; -fx-font-weight: 700; -fx-text-fill: #F8FAFC;");

        StackPane imgFrame = new StackPane();
        imgFrame.setPrefSize(560, 420);
        imgFrame.setStyle(
                "-fx-background-color: #1E293B; -fx-border-color: rgba(148, 163, 184, 0.25); " +
                        "-fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 10;");

        Image fullImg = new Image(resolvedUrl, true);
        ImageView iv = new ImageView(fullImg);
        iv.setFitWidth(530);
        iv.setFitHeight(390);
        iv.setPreserveRatio(true);
        iv.setSmooth(true);
        imgFrame.getChildren().add(iv);

        fullImg.errorProperty().addListener((obs, o, isErr) -> {
            if (isErr) {
                Platform.runLater(() -> {
                    Label errLbl = new Label("Không tải được ảnh từ đường dẫn:\n" + resolvedUrl);
                    errLbl.setStyle("-fx-text-fill: #F87171; -fx-font-size: 13px; -fx-text-alignment: center;");
                    errLbl.setWrapText(true);
                    imgFrame.getChildren().setAll(errLbl);
                });
            }
        });

        Button closeBtn = new Button("Đóng");
        closeBtn.setStyle(
                "-fx-background-color: #F59E0B; -fx-text-fill: #0F172A; -fx-font-weight: 700; " +
                        "-fx-padding: 8 24; -fx-background-radius: 8; -fx-cursor: hand;");
        closeBtn.setOnAction(e -> stage.close());

        root.getChildren().addAll(lbl, imgFrame, closeBtn);
        stage.setScene(new Scene(root));
        stage.showAndWait();
    }

    public static ImageUploadField createImageUploadField(String fieldLabel, String initialImagePath,
            String previewTitle, String emptyText) {
        final String[] retainedUrl = new String[] {
                initialImagePath != null && !initialImagePath.isBlank() ? initialImagePath.trim() : null
        };
        final File[] selectedFile = new File[] { null };

        StackPane previewPane = new StackPane();
        previewPane.setMinSize(96, 68);
        previewPane.setPrefSize(96, 68);
        previewPane.setMaxSize(96, 68);
        previewPane.setStyle(
                "-fx-background-color: #0F172A; -fx-border-color: rgba(148, 163, 184, 0.35); " +
                        "-fx-border-radius: 8; -fx-background-radius: 8;");

        Label statusLabel = new Label(retainedUrl[0] != null ? "Đang dùng ảnh hiện tại" : "Chưa có ảnh — tải lên (≤ 10MB)");
        statusLabel.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 11.5px;");
        statusLabel.setWrapText(true);
        statusLabel.setMaxWidth(240);

        Button pickBtn = new Button(retainedUrl[0] != null ? "Đổi ảnh" : "Chọn ảnh");
        pickBtn.getStyleClass().add("btn-secondary");
        pickBtn.setStyle("-fx-padding: 6 12; -fx-font-size: 12px; -fx-font-weight: 600;");

        Button clearBtn = new Button("Xóa ảnh");
        clearBtn.getStyleClass().add("btn-danger");
        clearBtn.setStyle("-fx-padding: 6 12; -fx-font-size: 12px; -fx-font-weight: 600;");
        clearBtn.setDisable(retainedUrl[0] == null);

        Runnable refreshPreview = () -> {
            if (selectedFile[0] != null) {
                Image img = new Image(selectedFile[0].toURI().toString(), 180, 130, true, true, true);
                ImageView iv = new ImageView(img);
                iv.setFitWidth(90);
                iv.setFitHeight(62);
                iv.setPreserveRatio(true);
                previewPane.getChildren().setAll(iv);
                previewPane.setOnMouseClicked(e -> showImagePreviewModal(previewTitle, selectedFile[0].toURI().toString()));
                statusLabel.setText("Đã chọn: " + selectedFile[0].getName());
                clearBtn.setText("Bỏ chọn");
                clearBtn.setDisable(false);
                return;
            }
            if (retainedUrl[0] != null) {
                Node thumb = createImageThumbnail(retainedUrl[0], 92, 64, emptyText, previewTitle, null);
                previewPane.getChildren().setAll(thumb);
                previewPane.setOnMouseClicked(null);
                statusLabel.setText("Đang dùng ảnh hiện tại");
                clearBtn.setText("Xóa ảnh");
                clearBtn.setDisable(false);
                return;
            }
            Label empty = new Label(emptyText);
            empty.setStyle("-fx-text-fill: #64748B; -fx-font-size: 11px;");
            previewPane.getChildren().setAll(empty);
            previewPane.setOnMouseClicked(null);
            clearBtn.setText("Xóa ảnh");
            clearBtn.setDisable(true);
        };
        refreshPreview.run();

        HBox btnRow = new HBox(8, pickBtn, clearBtn);
        btnRow.setAlignment(Pos.CENTER_LEFT);

        VBox rightCol = new VBox(6, btnRow, statusLabel);
        rightCol.setAlignment(Pos.CENTER_LEFT);

        HBox rowBox = new HBox(12, previewPane, rightCol);
        rowBox.setAlignment(Pos.CENTER_LEFT);

        pickBtn.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Chọn file ảnh");
            fc.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("Tệp hình ảnh", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.webp", "*.bmp"));
            Stage owner = pickBtn.getScene() != null && pickBtn.getScene().getWindow() instanceof Stage s ? s : null;
            File chosen = fc.showOpenDialog(owner);
            if (chosen != null) {
                if (chosen.length() > MAX_IMAGE_SIZE_BYTES) {
                    error("Dung lượng ảnh không được vượt quá 10MB.");
                    return;
                }
                selectedFile[0] = chosen;
                refreshPreview.run();
            }
        });

        clearBtn.setOnAction(e -> {
            if (selectedFile[0] != null) {
                selectedFile[0] = null;
                statusLabel.setText(retainedUrl[0] != null ? "Giữ nguyên ảnh hiện tại" : "Chưa có ảnh — tải lên (≤ 10MB)");
            } else {
                retainedUrl[0] = null;
                statusLabel.setText("Ảnh sẽ bị xóa khi lưu");
            }
            refreshPreview.run();
        });

        VBox wrapper = new VBox(6);
        if (fieldLabel != null && !fieldLabel.isBlank()) {
            Label lbl = new Label(fieldLabel);
            lbl.getStyleClass().add("form-label");
            wrapper.getChildren().addAll(lbl, rowBox);
        } else {
            wrapper.getChildren().add(rowBox);
        }
        return new ImageUploadField(wrapper, retainedUrl, selectedFile);
    }

    public static final class PmsBilling {
        public final LocalDate startDate;
        public final LocalDate endDate;
        public final long nights;
        public final BigDecimal nightlyRate;
        public final BigDecimal roomFee;
        public final BigDecimal surchargeFee;
        public final String stayFormulaText;
        public final String surchargeDetailText;

        private PmsBilling(LocalDate startDate, LocalDate endDate, long nights,
                BigDecimal nightlyRate, BigDecimal roomFee, BigDecimal surchargeFee,
                String stayFormulaText, String surchargeDetailText) {
            this.startDate = startDate;
            this.endDate = endDate;
            this.nights = nights;
            this.nightlyRate = nightlyRate;
            this.roomFee = roomFee;
            this.surchargeFee = surchargeFee;
            this.stayFormulaText = stayFormulaText;
            this.surchargeDetailText = surchargeDetailText;
        }
    }

    public static LocalDate parseFlexibleDate(String s) {
        if (s == null || s.isBlank() || "—".equals(s.trim())) {
            return null;
        }
        String clean = s.trim();
        if (clean.contains(" ")) {
            String[] parts = clean.split("\\s+");
            for (String p : parts) {
                if (p.contains("/") || p.contains("-")) {
                    clean = p;
                    break;
                }
            }
        } else if (clean.contains("T")) {
            clean = clean.substring(0, clean.indexOf('T'));
        }
        try {
            if (clean.contains("/")) {
                String[] p = clean.split("/");
                if (p.length == 3) {
                    return LocalDate.of(Integer.parseInt(p[2]), Integer.parseInt(p[1]), Integer.parseInt(p[0]));
                }
            }
            return LocalDate.parse(clean);
        } catch (Exception ignored) {
            return null;
        }
    }

    public static LocalDateTime parseFlexibleDateTime(String s) {
        if (s == null || s.isBlank() || "—".equals(s.trim())) {
            return null;
        }
        String clean = s.trim();
        try {
            if (clean.contains(" ") && clean.contains("/")) {
                String[] parts = clean.split("\\s+");
                if (parts.length >= 2) {
                    LocalTime t = LocalTime.parse(parts[0].length() == 5 ? parts[0] + ":00" : parts[0]);
                    LocalDate d = parseFlexibleDate(parts[1]);
                    if (d != null) {
                        return LocalDateTime.of(d, t);
                    }
                }
            }
            if (clean.contains("T")) {
                return LocalDateTime.parse(clean.length() > 19 ? clean.substring(0, 19) : clean);
            }
        } catch (Exception ignored) {
        }
        LocalDate d = parseFlexibleDate(clean);
        return d != null ? d.atTime(14, 0) : null;
    }

    /**
     * Tính tiền phòng theo chuẩn PMS khách sạn (14:00 nhận / 12:00 trả):
     * - Ngày bắt đầu = Ngày nhận thực tế (nếu có), ngược lại Ngày nhận dự kiến.
     * - Ngày kết thúc = Ngày trả thực tế (nếu đã trả) hoặc hôm nay (nếu trả sớm/quá hạn) hoặc Dự kiến trả.
     * - Phụ thu nhận sớm (< 14:00): <06:00 +100%, 06:00-09:00 +50%, 09:00-14:00 +30%.
     * - Phụ thu trả muộn (> 12:00): 12:01-15:00 +30%, 15:01-18:00 +50%, >18:00 +100%.
     */
    public static PmsBilling computePmsBilling(Booking b, boolean checkoutToday, boolean applyTimeSurcharges) {
        LocalDate today = LocalDate.now();
        LocalDateTime actualInDt = b != null ? parseFlexibleDateTime(b.actualCheckIn) : null;
        LocalDate plannedIn = b != null ? parseFlexibleDate(b.checkIn) : null;
        LocalDate startDate = actualInDt != null ? actualInDt.toLocalDate() : (plannedIn != null ? plannedIn : today);

        LocalDateTime actualOutDt = b != null ? parseFlexibleDateTime(b.actualCheckOut) : null;
        LocalDate plannedOut = b != null ? parseFlexibleDate(b.checkOutPlanned) : null;
        LocalDate endDate;
        if (actualOutDt != null) {
            endDate = actualOutDt.toLocalDate();
        } else if (checkoutToday) {
            endDate = today;
        } else if (plannedOut == null) {
            endDate = today;
        } else {
            endDate = today.isAfter(plannedOut) ? today : plannedOut;
        }

        long nights = Math.max(1L, ChronoUnit.DAYS.between(startDate, endDate));
        BigDecimal nightlyRate = BigDecimal.ZERO;
        if (b != null && b.room != null) {
            if (b.room.roomType != null && b.room.roomType.basePrice != null) {
                nightlyRate = b.room.roomType.basePrice;
            } else if (b.room.basePrice != null) {
                nightlyRate = b.room.basePrice;
            }
        }

        BigDecimal roomFee = nightlyRate.multiply(BigDecimal.valueOf(nights));
        DateTimeFormatter vnDate = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        String stayFormula = startDate.format(vnDate) + " → " + endDate.format(vnDate)
                + " (" + nights + " đêm × " + money(nightlyRate) + " = " + money(roomFee) + ")";

        BigDecimal surcharge = BigDecimal.ZERO;
        List<String> notes = new ArrayList<>();

        if (applyTimeSurcharges && nightlyRate.compareTo(BigDecimal.ZERO) > 0) {
            // 1. Phụ thu nhận phòng sớm (< 14:00)
            if (actualInDt != null) {
                LocalTime inTime = actualInDt.toLocalTime();
                BigDecimal earlyPct = BigDecimal.ZERO;
                String earlyDesc = null;
                if (inTime.isBefore(LocalTime.of(6, 0))) {
                    earlyPct = new BigDecimal("1.00");
                    earlyDesc = "Nhận sớm " + inTime.format(DateTimeFormatter.ofPattern("HH:mm")) + " (<06:00): +100%";
                } else if (inTime.isBefore(LocalTime.of(9, 0))) {
                    earlyPct = new BigDecimal("0.50");
                    earlyDesc = "Nhận sớm " + inTime.format(DateTimeFormatter.ofPattern("HH:mm")) + " (06:00–09:00): +50%";
                } else if (inTime.isBefore(LocalTime.of(14, 0))) {
                    earlyPct = new BigDecimal("0.30");
                    earlyDesc = "Nhận sớm " + inTime.format(DateTimeFormatter.ofPattern("HH:mm")) + " (09:00–14:00): +30%";
                }
                if (earlyPct.compareTo(BigDecimal.ZERO) > 0) {
                    BigDecimal amt = nightlyRate.multiply(earlyPct).setScale(0, RoundingMode.HALF_UP);
                    surcharge = surcharge.add(amt);
                    notes.add(earlyDesc + " (" + money(amt) + ")");
                }
            }

            // 2. Phụ thu trả phòng muộn (> 12:00) khi đã trả thực tế hoặc đang checkout lúc này
            LocalTime outTime = null;
            if (actualOutDt != null) {
                outTime = actualOutDt.toLocalTime();
            } else if (checkoutToday && endDate.equals(today)) {
                outTime = LocalTime.now();
            }
            if (outTime != null && endDate.isAfter(startDate)) {
                BigDecimal latePct = BigDecimal.ZERO;
                String lateDesc = null;
                if (outTime.isAfter(LocalTime.of(18, 0))) {
                    latePct = new BigDecimal("1.00");
                    lateDesc = "Trả muộn " + outTime.format(DateTimeFormatter.ofPattern("HH:mm")) + " (>18:00): +100%";
                } else if (outTime.isAfter(LocalTime.of(15, 0))) {
                    latePct = new BigDecimal("0.50");
                    lateDesc = "Trả muộn " + outTime.format(DateTimeFormatter.ofPattern("HH:mm")) + " (15:00–18:00): +50%";
                } else if (outTime.isAfter(LocalTime.of(12, 0))) {
                    latePct = new BigDecimal("0.30");
                    lateDesc = "Trả muộn " + outTime.format(DateTimeFormatter.ofPattern("HH:mm")) + " (12:00–15:00): +30%";
                }
                if (latePct.compareTo(BigDecimal.ZERO) > 0) {
                    BigDecimal amt = nightlyRate.multiply(latePct).setScale(0, RoundingMode.HALF_UP);
                    surcharge = surcharge.add(amt);
                    notes.add(lateDesc + " (" + money(amt) + ")");
                }
            }
        }

        String surchargeDetail = notes.isEmpty()
                ? "Chuẩn giờ quy định (14:00 nhận / 12:00 trả): không phát sinh phụ thu"
                : String.join(" + ", notes);

        return new PmsBilling(startDate, endDate, nights, nightlyRate, roomFee, surcharge, stayFormula, surchargeDetail);
    }
}

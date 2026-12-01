package com.lotusstay.javafx.ui;

import com.lotusstay.javafx.net.ApiClient;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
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

import java.io.File;
import java.math.BigDecimal;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class Util {

    public static void applyTheme(Alert a) {
        try {
            DialogPane pane = a.getDialogPane();
            if (pane != null && Util.class.getResource("/com/lotusstay/javafx/theme.css") != null) {
                pane.getStylesheets().add(
                        Util.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());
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

        double screenH = Screen.getPrimary().getVisualBounds().getHeight();
        double maxH = Math.max(380, Math.min(capHeight, screenH - 180));
        sp.setPrefHeight(maxH);
        sp.setMaxHeight(maxH);

        dialog.setResizable(true);
        dialog.getDialogPane().setContent(sp);
        dialog.getDialogPane().setMaxHeight(screenH - 40);
        return sp;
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
            empty.setStyle("-fx-text-fill: #64748B; -fx-font-size: 11px;");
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
}

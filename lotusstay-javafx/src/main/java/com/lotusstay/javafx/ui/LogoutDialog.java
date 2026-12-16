package com.lotusstay.javafx.ui;

import com.lotusstay.javafx.MainApp;
import com.lotusstay.javafx.model.DashboardStats;
import com.lotusstay.javafx.net.ApiService;
import com.lotusstay.javafx.net.Session;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.Optional;

/**
 * Form xác nhận đăng xuất gọn nhẹ theo giao diện Dark Luxury LotusStay:
 * hỏi xác nhận đăng xuất, hiển thị số hóa đơn chưa thanh toán hiện tại (nếu có)
 * và 2 nút Đăng xuất / Hủy bỏ.
 */
public class LogoutDialog {

    public static void show() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Xác nhận đăng xuất");
        if (MainApp.primaryStage != null) {
            dialog.initOwner(MainApp.primaryStage);
        }

        DialogPane pane = dialog.getDialogPane();
        if (LogoutDialog.class.getResource("/com/lotusstay/javafx/theme.css") != null) {
            pane.getStylesheets().add(
                    LogoutDialog.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());
        }
        pane.setStyle("-fx-background-color: #111722;");
        pane.setMinWidth(480);
        pane.setPrefWidth(500);

        String rawName = Session.getFullName();
        String fullName = (rawName != null && !rawName.isBlank()) ? rawName.trim() : "Nhân viên";
        String username = Session.getUsername() != null && !Session.getUsername().isBlank()
                ? Session.getUsername().trim()
                : "";
        String roleText = resolveRoleLabel(Session.getRole());

        String headerAccount = username.isEmpty() ? fullName : fullName + " (@" + username + ")";

        VBox content = new VBox(12);
        content.setPadding(new Insets(18, 22, 16, 22));
        content.setStyle("-fx-background-color: #111722;");

        HBox topRow = Util.createDialogTopBanner("Xác nhận đăng xuất", roleText, resolveRoleColor(Session.getRole()));

        Label questionLbl = new Label("Bạn có muốn đăng xuất khỏi tài khoản " + headerAccount + " không?");
        questionLbl.setWrapText(true);
        questionLbl.setMinHeight(Region.USE_PREF_SIZE);
        questionLbl.setStyle("-fx-font-size: 13.5px; -fx-text-fill: #E2E8F0; -fx-line-spacing: 3;");

        Label invoiceLbl = new Label("Đang kiểm tra hóa đơn chưa thanh toán...");
        invoiceLbl.setWrapText(true);
        invoiceLbl.setMinHeight(Region.USE_PREF_SIZE);
        invoiceLbl.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #94A3B8; -fx-font-weight: 600;");

        HBox invoiceBox = new HBox(invoiceLbl);
        invoiceBox.setAlignment(Pos.CENTER_LEFT);
        invoiceBox.setStyle("-fx-background-color: #0E1523; -fx-border-color: #232D3F; -fx-border-width: 1; "
                + "-fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 10 12;");

        content.getChildren().addAll(topRow, questionLbl, invoiceBox);
        pane.setContent(content);

        ButtonType logoutBtnType = new ButtonType("Đăng xuất", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelBtnType = new ButtonType("Hủy bỏ", ButtonBar.ButtonData.CANCEL_CLOSE);
        pane.getButtonTypes().setAll(logoutBtnType, cancelBtnType);

        Node okNode = pane.lookupButton(logoutBtnType);
        if (okNode instanceof Button b) {
            b.setDefaultButton(true);
            b.setMinWidth(Region.USE_PREF_SIZE);
        }
        Node cancelNode = pane.lookupButton(cancelBtnType);
        if (cancelNode instanceof Button b) {
            b.setCancelButton(true);
            b.setMinWidth(Region.USE_PREF_SIZE);
        }

        // Kiểm tra nhanh số hóa đơn chưa thanh toán (không chặn thao tác đăng xuất)
        Thread loader = new Thread(() -> {
            try {
                DashboardStats stats = ApiService.dashboard();
                Platform.runLater(() -> {
                    if (stats == null) {
                        invoiceBox.setVisible(false);
                        invoiceBox.setManaged(false);
                        return;
                    }
                    if (stats.unpaidInvoicesCount > 0) {
                        invoiceLbl.setText("Hiện còn " + stats.unpaidInvoicesCount
                                + " hóa đơn chưa thanh toán (tổng " + Util.money(stats.pendingReceivables) + ").");
                        invoiceLbl.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #FCD34D; -fx-font-weight: 700;");
                        invoiceBox.setStyle("-fx-background-color: rgba(245, 158, 11, 0.10); "
                                + "-fx-border-color: rgba(245, 158, 11, 0.45); -fx-border-width: 1; "
                                + "-fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 10 12;");
                    } else {
                        invoiceLbl.setText("Hiện không còn hóa đơn chưa thanh toán.");
                        invoiceLbl.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #34D399; -fx-font-weight: 600;");
                        invoiceBox.setStyle("-fx-background-color: rgba(16, 185, 129, 0.08); "
                                + "-fx-border-color: rgba(16, 185, 129, 0.35); -fx-border-width: 1; "
                                + "-fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 10 12;");
                    }
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    invoiceBox.setVisible(false);
                    invoiceBox.setManaged(false);
                });
            }
        });
        loader.setDaemon(true);
        loader.start();

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == logoutBtnType) {
            performSignOutToLogin();
        }
    }

    private static void performSignOutToLogin() {
        Session.clear();
        if (MainApp.primaryStage == null) {
            return;
        }
        Scene loginScene = new Scene(LoginView.build(), 1100, 700);
        loginScene.setFill(Color.web("#0A0D14"));
        if (MainApp.class.getResource("/com/lotusstay/javafx/theme.css") != null) {
            loginScene.getStylesheets().add(
                    MainApp.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());
        }
        MainApp.primaryStage.setMaximized(false);
        MainApp.primaryStage.setScene(loginScene);
        MainApp.primaryStage.centerOnScreen();
    }

    private static String resolveRoleLabel(String role) {
        if (role == null) {
            return "Quản trị viên";
        }
        return switch (role) {
            case "ADMIN" -> "Quản trị viên";
            case "MANAGER" -> "Quản lý";
            case "RECEPTION" -> "Lễ tân";
            default -> role;
        };
    }

    private static String resolveRoleColor(String role) {
        if (role == null) {
            return "#F59E0B";
        }
        return switch (role) {
            case "ADMIN" -> "#F59E0B";
            case "MANAGER" -> "#38BDF8";
            case "RECEPTION" -> "#10B981";
            default -> "#94A3B8";
        };
    }
}

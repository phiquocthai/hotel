package com.lotusstay.javafx.ui;

import com.lotusstay.javafx.model.Staff;
import com.lotusstay.javafx.net.ApiClient;
import com.lotusstay.javafx.net.ApiService;
import com.lotusstay.javafx.net.Session;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import java.io.File;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Giao diện Quản lý Nhân sự & Tài khoản (tích hợp chung).
 * Hiển thị chức vụ (Admin, Quản lý, Lễ tân) chuẩn theo thiết kế.
 */
public class StaffView {

    private static final int DEFAULT_PAGE_SIZE = 10;

    public static BorderPane build() {
        final Runnable[] reloadPageRef = new Runnable[1];
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: transparent;");

        VBox card = new VBox(16);
        card.getStyleClass().add("panel");
        VBox.setVgrow(card, Priority.ALWAYS);

        // Header info
        HBox headerRow = new HBox(12);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("Quản lý nhân sự & Tài khoản");
        title.getStyleClass().add("section-title");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: 700;");

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        headerRow.getChildren().addAll(title, topSpacer);

        // Data collection
        ObservableList<Staff> masterData = FXCollections.observableArrayList();
        ObservableList<Staff> filteredData = FXCollections.observableArrayList();

        // ── TOP TOOLBAR ───────────────────────────────────────────────────────
        TextField searchField = new TextField();
        searchField.setPromptText("🔍  Tìm theo STT, họ tên, email, SĐT...");
        searchField.setPrefWidth(340);
        searchField.setMinWidth(270);
        searchField.setPrefHeight(38);

        ComboBox<String> roleFilter = new ComboBox<>();
        roleFilter.getItems().addAll("Tất cả vai trò", "Quản trị viên", "Quản lý", "Lễ tân");
        roleFilter.setValue("Tất cả vai trò");
        roleFilter.setPrefHeight(38);
        roleFilter.setMinWidth(170);
        roleFilter.setPrefWidth(170);

        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("Tất cả trạng thái", "Đang hoạt động", "Đã khóa");
        statusFilter.setValue("Tất cả trạng thái");
        statusFilter.setPrefHeight(38);
        statusFilter.setMinWidth(180);
        statusFilter.setPrefWidth(180);

        Button searchBtn = new Button("Tìm kiếm");
        searchBtn.getStyleClass().add("btn-outline");
        searchBtn.setGraphic(IconUtils.icon("search", 13, javafx.scene.paint.Color.web("#94A3B8")));
        searchBtn.setPrefHeight(38);
        searchBtn.setMinWidth(Region.USE_PREF_SIZE);
        searchBtn.setPrefWidth(115);

        Button refreshBtn = new Button("Làm mới");
        refreshBtn.getStyleClass().add("btn-outline");
        refreshBtn.setGraphic(IconUtils.icon("refresh", 13, javafx.scene.paint.Color.web("#94A3B8")));
        refreshBtn.setPrefHeight(38);
        refreshBtn.setMinWidth(Region.USE_PREF_SIZE);
        refreshBtn.setPrefWidth(105);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addBtn = new Button("Thêm nhân viên");
        addBtn.getStyleClass().add("btn-gold");
        addBtn.setGraphic(IconUtils.icon("plus", 14, javafx.scene.paint.Color.web("#0A0D14")));
        addBtn.setPrefHeight(38);
        addBtn.setMinWidth(Region.USE_PREF_SIZE);

        ComboBox<String> sortOrder = new ComboBox<>();
        sortOrder.getItems().addAll("STT tăng dần", "STT giảm dần");
        sortOrder.setValue("STT tăng dần");

        HBox toolbar = new HBox(12, searchField, roleFilter, statusFilter, searchBtn, refreshBtn, spacer, addBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        // ── TABLE VIEW ────────────────────────────────────────────────────────
        TableView<Staff> table = new TableView<>();
        table.getStyleClass().add("table-view");
        table.setItems(filteredData);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setPlaceholder(new Label("Không tìm thấy nhân viên nào phù hợp."));

        TableColumn<Staff, String> idCol = new TableColumn<>();
        idCol.setMinWidth(82);
        idCol.setPrefWidth(88);
        Label idHeader = new Label("STT ▲");
        idHeader.setStyle("-fx-font-weight: 800; -fx-cursor: hand; -fx-text-fill: #FFFFFF; -fx-font-size: 13px;");
        idCol.setGraphic(idHeader);
        idCol.setSortable(false);

        idHeader.setOnMouseClicked(e -> {
            if ("STT tăng dần".equals(sortOrder.getValue())) {
                sortOrder.setValue("STT giảm dần");
            } else {
                sortOrder.setValue("STT tăng dần");
            }
        });
        sortOrder.valueProperty().addListener((obs, oldV, newV) -> {
            idHeader.setText("STT " + ("STT giảm dần".equals(newV) ? "▼" : "▲"));
            if (reloadPageRef[0] != null)
                reloadPageRef[0].run();
        });

        TableColumn<Staff, String> userCol = new TableColumn<>("Tên đăng nhập");
        userCol.setMinWidth(130);
        userCol.setPrefWidth(145);
        userCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().username != null ? "@" + d.getValue().username : "—"));
        userCol.setStyle("-fx-font-weight: 700; -fx-text-fill: #38BDF8; -fx-font-size: 13.5px;");

        TableColumn<Staff, String> nameCol = new TableColumn<>("Họ và tên");
        nameCol.setMinWidth(160);
        nameCol.setPrefWidth(180);
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().fullName != null ? d.getValue().fullName : "—"));
        nameCol.setStyle("-fx-font-weight: 800; -fx-font-size: 13.5px;");

        // Cột Vai trò (Entity field: role)
        TableColumn<Staff, String> roleCol = new TableColumn<>("Vai trò");
        roleCol.setMinWidth(130);
        roleCol.setPrefWidth(145);
        roleCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRoleDisplay()));
        roleCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    setText(item);
                    if ("Quản trị viên".equals(item)) {
                        setStyle("-fx-font-weight: 800; -fx-text-fill: #F59E0B; -fx-font-size: 13px;");
                    } else if ("Quản lý".equals(item)) {
                        setStyle("-fx-font-weight: 800; -fx-text-fill: #A78BFA; -fx-font-size: 13px;");
                    } else {
                        setStyle("-fx-font-weight: 800; -fx-text-fill: #38BDF8; -fx-font-size: 13px;");
                    }
                    setAlignment(Pos.CENTER_LEFT);
                }
            }
        });

        TableColumn<Staff, String> phoneCol = new TableColumn<>("SĐT");
        phoneCol.setMinWidth(115);
        phoneCol.setPrefWidth(125);
        phoneCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().phone != null ? d.getValue().phone : "—"));
        phoneCol.setStyle("-fx-font-weight: 600; -fx-font-size: 13.5px;");

        TableColumn<Staff, String> emailCol = new TableColumn<>("Email");
        emailCol.setMinWidth(200);
        emailCol.setPrefWidth(220);
        emailCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().email != null ? d.getValue().email : "—"));
        emailCol.setStyle("-fx-font-size: 13.5px;");

        TableColumn<Staff, String> statusCol = new TableColumn<>("Trạng thái");
        statusCol.setMinWidth(135);
        statusCol.setPrefWidth(145);
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().status));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    boolean active = "ACTIVE".equalsIgnoreCase(item);
                    Label badge = new Label(active ? "Hoạt động" : "Đã khóa");
                    badge.getStyleClass().addAll("badge", active ? "badge-trong" : "badge-bao_tri");
                    badge.setStyle("-fx-font-size: 12px; -fx-font-weight: 800; -fx-padding: 4 12;");
                    setGraphic(badge);
                    setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                    setAlignment(Pos.CENTER_LEFT);
                }
            }
        });
        TableColumn<Staff, String> avatarCol = new TableColumn<>("Ảnh");
        avatarCol.setMinWidth(65);
        avatarCol.setPrefWidth(70);
        avatarCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().profileImage));
        avatarCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    setText(null);
                } else {
                    Staff staff = getTableView().getItems().get(getIndex());
                    String name = staff != null ? staff.fullName : null;
                    setGraphic(createAvatarNode(item, name, 36));
                    setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                    setAlignment(Pos.CENTER);
                }
            }
        });

        TableColumn<Staff, Void> actionCol = new TableColumn<>("Thao tác");
        actionCol.setMinWidth(230);
        actionCol.setPrefWidth(240);

        // Đã thêm cột avatarCol (Ảnh) vào đầu danh sách sau idCol
        table.getColumns().addAll(idCol, avatarCol, userCol, nameCol, roleCol, phoneCol, emailCol, statusCol,
                actionCol);

        // ── Thanh phân trang Footer ───────────────────────────────────────
        HBox paginationBar = new HBox(16);
        paginationBar.setAlignment(Pos.CENTER_LEFT);
        paginationBar.setPadding(new Insets(12, 0, 4, 0));

        Label recordInfoLabel = new Label("Hiển thị 0 nhân viên");
        recordInfoLabel.setStyle(
                "-fx-font-family: 'Inter', sans-serif; -fx-font-size: 13px; -fx-text-fill: #94A3B8; -fx-font-weight: 600;");

        Label sizeLabel = new Label("Số bản ghi / trang:");
        sizeLabel.setStyle(
                "-fx-font-family: 'Inter', sans-serif; -fx-font-size: 12.5px; -fx-text-fill: #94A3B8; -fx-font-weight: 500;");

        ComboBox<Integer> pageSizeCombo = new ComboBox<>(FXCollections.observableArrayList(5, 10, 15, 20));
        pageSizeCombo.setValue(DEFAULT_PAGE_SIZE);
        pageSizeCombo.setStyle(
                "-fx-background-color: #1E293B; -fx-border-color: rgba(148, 163, 184, 0.3); " +
                        "-fx-border-radius: 6; -fx-background-radius: 6; -fx-pref-height: 28px; -fx-font-size: 12px; -fx-cursor: hand;");

        HBox leftPagingBox = new HBox(16, recordInfoLabel, sizeLabel, pageSizeCombo);
        leftPagingBox.setAlignment(Pos.CENTER_LEFT);

        Region pagSpacer = new Region();
        HBox.setHgrow(pagSpacer, Priority.ALWAYS);

        HBox pageButtonsBox = new HBox(6);
        pageButtonsBox.setAlignment(Pos.CENTER_RIGHT);

        paginationBar.getChildren().addAll(leftPagingBox, pagSpacer, pageButtonsBox);

        // State phân trang & hàm load từ Backend
        int[] currentPage = new int[] { 1 };
        int[] currentPageSize = new int[] { DEFAULT_PAGE_SIZE };
        Util.setupSequentialSttColumn(
                idCol,
                () -> currentPage[0],
                () -> currentPageSize[0],
                "-fx-font-weight: 800; -fx-alignment: CENTER_LEFT; -fx-font-size: 13.5px; -fx-text-fill: #FFFFFF;",
                Pos.CENTER_LEFT);

        // ── BACKEND SEARCH & PAGING LOGIC (Truy vấn theo yêu cầu người dùng) ──
        @SuppressWarnings("unchecked")
        java.util.function.Consumer<Integer>[] loadPageHolder = new java.util.function.Consumer[1];
        reloadPageRef[0] = () -> loadPageHolder[0].accept(1);
        loadPageHolder[0] = targetPage -> {
            currentPage[0] = Math.max(1, targetPage);
            String q = searchField.getText() == null ? "" : searchField.getText().trim();
            String rVal = roleFilter.getValue();
            String sVal = statusFilter.getValue();

            final Boolean activeParam = "Đang hoạt động".equals(sVal) ? Boolean.TRUE
                    : "Đã khóa".equals(sVal) ? Boolean.FALSE : null;

            String sDir = "STT giảm dần".equals(sortOrder.getValue()) ? "desc" : "asc";
            Util.runAsync(() -> ApiService.staffPage(currentPage[0], currentPageSize[0], q, rVal, activeParam, sDir),
                    page -> {
                        int totalPages = Math.max(1, page.totalPages);
                        long totalElements = page.totalElements;
                        if (totalElements > 0 && currentPage[0] > totalPages) {
                            loadPageHolder[0].accept(totalPages);
                            return;
                        }
                        currentPage[0] = Math.max(1, page.pageNo);
                        filteredData.setAll(page.getContent() != null ? page.getContent() : List.of());
                        table.scrollTo(0);

                        if (totalElements == 0) {
                            recordInfoLabel.setText("Hiển thị 0 nhân viên");
                        } else {
                            int from = (page.pageNo - 1) * page.pageSize + 1;
                            int to = (int) Math.min((long) page.pageNo * page.pageSize, totalElements);
                            recordInfoLabel.setText(
                                    "Hiển thị " + from + " – " + to + " trên tổng " + totalElements + " nhân viên");
                        }

                        renderPageButtons(pageButtonsBox, currentPage[0], totalPages,
                                newPage -> loadPageHolder[0].accept(newPage));
                    });
        };

        Runnable loadCurrentPage = () -> loadPageHolder[0].accept(currentPage[0]);
        Runnable doSearch = () -> loadPageHolder[0].accept(1);
        Runnable reload = loadCurrentPage;

        // Chỉ truy vấn khi người dùng bấm nút Tìm kiếm hoặc gõ Enter
        searchBtn.setOnAction(e -> doSearch.run());
        searchField.setOnAction(e -> doSearch.run());
        refreshBtn.setOnAction(e -> {
            searchField.clear();
            roleFilter.setValue("Tất cả vai trò");
            statusFilter.setValue("Tất cả trạng thái");
            sortOrder.setValue("STT tăng dần");
            doSearch.run();
        });

        pageSizeCombo.setOnAction(e -> {
            Integer selectedSize = pageSizeCombo.getValue();
            if (selectedSize != null && selectedSize != currentPageSize[0]) {
                currentPageSize[0] = selectedSize;
                doSearch.run();
            }
        });

        // ── ACTIONS ───────────────────────────────────────────────────────────
        actionCol.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = new Button("Sửa");
            private final Button lockBtn = new Button("Khóa");
            private final Button delBtn = new Button("Xóa");
            private final HBox box = new HBox(6, editBtn, lockBtn, delBtn);

            {
                editBtn.getStyleClass().add("btn-action-edit");
                editBtn.setGraphic(IconUtils.icon("edit", 11, javafx.scene.paint.Color.WHITE));
                editBtn.setGraphicTextGap(5);
                editBtn.setMinWidth(68);
                editBtn.setStyle("-fx-padding: 4 9; -fx-font-size: 12px; -fx-font-weight: 600; -fx-min-width: 68px;");

                lockBtn.getStyleClass().add("btn-outline");
                lockBtn.setGraphic(IconUtils.icon("lock", 11, javafx.scene.paint.Color.web("#F59E0B")));
                lockBtn.setGraphicTextGap(5);
                lockBtn.setMinWidth(68);
                lockBtn.setStyle("-fx-padding: 4 9; -fx-font-size: 12px; -fx-font-weight: 600; -fx-min-width: 68px;");

                delBtn.getStyleClass().add("btn-danger");
                delBtn.setGraphic(IconUtils.icon("trash", 11, javafx.scene.paint.Color.WHITE));
                delBtn.setGraphicTextGap(5);
                delBtn.setMinWidth(68);
                delBtn.setStyle("-fx-padding: 4 9; -fx-font-size: 12px; -fx-font-weight: 600; -fx-min-width: 68px;");
                box.setAlignment(Pos.CENTER_LEFT);
                setAlignment(Pos.CENTER_LEFT);

                editBtn.setOnAction(e -> {
                    Staff s = getTableView().getItems().get(getIndex());
                    openEditDialog(s, reload);
                });

                lockBtn.setOnAction(e -> {
                    Staff s = getTableView().getItems().get(getIndex());
                    boolean isActive = "ACTIVE".equalsIgnoreCase(s.status);
                    String name = (s.fullName != null && !s.fullName.isBlank()) ? s.fullName : s.username;
                    String account = (s.username != null && !s.username.isBlank()) ? "@" + s.username
                            : "nhân viên #" + s.id;
                    if (isActive) {
                        Util.confirm(
                                "Xác nhận khóa nhân viên",
                                "Xác nhận khóa tài khoản " + account + "?",
                                "Bạn có chắc chắn muốn khóa tài khoản nhân viên \"" + name + "\" (" + account
                                        + ") không?\n"
                                        + "Nhân viên bị khóa sẽ bị đăng xuất và không thể truy cập hệ thống.",
                                "Xác nhận khóa",
                                "Hủy bỏ",
                                () -> Util.runAsync(() -> ApiService.toggleStaffStatus(s.id), res -> reload.run()));
                    } else {
                        Util.confirm(
                                "Xác nhận mở khóa nhân viên",
                                "Xác nhận mở khóa tài khoản " + account + "?",
                                "Bạn có chắc chắn muốn mở khóa tài khoản nhân viên \"" + name + "\" (" + account
                                        + ") không?\n"
                                        + "Nhân viên sẽ được khôi phục quyền đăng nhập hệ thống.",
                                "Xác nhận mở khóa",
                                "Hủy bỏ",
                                () -> Util.runAsync(() -> ApiService.toggleStaffStatus(s.id), res -> reload.run()));
                    }
                });

                delBtn.setOnAction(e -> {
                    Staff s = getTableView().getItems().get(getIndex());
                    Util.confirmDelete(
                            "Xác nhận xóa nhân viên",
                            "Xác nhận xóa nhân viên @" + s.username + "?",
                            "Bạn có chắc chắn muốn xóa tài khoản nhân viên @" + s.username + " (" + s.fullName
                                    + ") không?\nTài khoản bị xóa sẽ bị khóa và không thể đăng nhập hệ thống.",
                            () -> Util.runAsyncVoid(() -> ApiService.deleteStaff(s.id), reload));
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Staff s = getTableView().getItems().get(getIndex());
                    boolean active = "ACTIVE".equalsIgnoreCase(s.status);
                    lockBtn.setText(active ? "Khóa" : "Mở");
                    lockBtn.setGraphic(
                            IconUtils.icon(active ? "lock" : "unlock", 11, javafx.scene.paint.Color.web("#F59E0B")));

                    // Nếu người đăng nhập là Manager (không phải Admin) và tài khoản mục tiêu là
                    // Admin:
                    // Vô hiệu hóa nút Sửa, Khóa, Xóa để bảo vệ an toàn cho tài khoản Admin
                    boolean isTargetAdmin = "ADMIN".equalsIgnoreCase(s.role)
                            || "Quản trị viên".equalsIgnoreCase(s.role);
                    boolean isSelf = (Session.getUserId() != null
                            && java.util.Objects.equals(s.id, Session.getUserId()))
                            || (Session.getUsername() != null && Session.getUsername().equalsIgnoreCase(s.username));
                    boolean canModify = Session.isAdmin() || !isTargetAdmin;
                    editBtn.setDisable(!canModify);
                    lockBtn.setDisable(!canModify || isSelf);
                    delBtn.setDisable(!canModify || isSelf);

                    setGraphic(box);
                }
            }
        });

        addBtn.setOnAction(e -> openAddDialog(reload));

        // Initial load
        reload.run();

        card.getChildren().addAll(headerRow, toolbar, table, paginationBar);
        root.setCenter(card);
        return root;
    }

    // ── DIALOG THÊM / SỬA NHÂN VIÊN (CHUẨN CARD HIỆN ĐẠI) ────────────────────
    private static void openAddDialog(Runnable reload) {
        openStaffDialog(null, reload);
    }

    private static void openEditDialog(Staff staff, Runnable reload) {
        openStaffDialog(staff, reload);
    }

    private static void openStaffDialog(Staff existing, Runnable reload) {
        boolean isEdit = existing != null;
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Cập nhật thông tin nhân viên" : "Thêm nhân viên & Tài khoản mới");
        dialog.getDialogPane().getStylesheets().add(
                StaffView.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());
        dialog.getDialogPane().setStyle("-fx-background-color: #0A0D14;");

        HBox banner = Util.createDialogTopBanner(
                isEdit ? "Cập nhật hồ sơ nhân viên" : "Thêm nhân viên & Tài khoản mới",
                isEdit && existing.username != null ? "@" + existing.username : "Nhân sự LotusStay",
                "#38BDF8");

        TextField username = new TextField(isEdit && existing.username != null ? existing.username : "");
        username.setPromptText("Tên đăng nhập (VD: letan04)");
        username.setStyle("-fx-font-weight: 700; -fx-text-fill: #38BDF8;");

        PasswordField password = new PasswordField();
        password.setPromptText(isEdit
                ? "Để trống nếu giữ nguyên mật khẩu cũ (tối thiểu 6 ký tự)"
                : "Mặc định: 123456 nếu để trống");
        TextField passwordVisible = new TextField();
        passwordVisible.setPromptText(password.getPromptText());
        passwordVisible.setVisible(false);
        passwordVisible.setManaged(false);
        passwordVisible.textProperty().bindBidirectional(password.textProperty());

        ToggleButton showPassBtn = new ToggleButton("Hiện");
        showPassBtn.getStyleClass().add("btn-outline");
        showPassBtn.setMinWidth(Region.USE_PREF_SIZE);
        showPassBtn.setStyle("-fx-font-size: 11.5px; -fx-padding: 6 12; -fx-cursor: hand;");
        showPassBtn.setOnAction(e -> {
            boolean show = showPassBtn.isSelected();
            showPassBtn.setText(show ? "Ẩn" : "Hiện");
            passwordVisible.setVisible(show);
            passwordVisible.setManaged(show);
            password.setVisible(!show);
            password.setManaged(!show);
        });
        HBox.setHgrow(password, Priority.ALWAYS);
        HBox.setHgrow(passwordVisible, Priority.ALWAYS);
        HBox passwordInputRow = new HBox(8, password, passwordVisible, showPassBtn);
        passwordInputRow.setAlignment(Pos.CENTER_LEFT);

        TextField fullName = new TextField(isEdit && existing.fullName != null ? existing.fullName : "");
        fullName.setPromptText("Họ và tên nhân viên (*)");

        TextField email = new TextField(isEdit && existing.email != null ? existing.email : "");
        email.setPromptText("VD: letan04@hotel.vn");

        TextField phone = new TextField(isEdit && existing.phone != null ? existing.phone : "");
        phone.setPromptText("VD: 0901 234 567");

        ComboBox<String> roleBox = new ComboBox<>();
        if (Session.isAdmin()) {
            roleBox.getItems().addAll("Quản trị viên (ADMIN)", "Quản lý (MANAGER)", "Lễ tân (RECEPTION)");
        } else {
            roleBox.getItems().addAll("Quản lý (MANAGER)", "Lễ tân (RECEPTION)");
        }
        roleBox.setValue(isEdit ? roleToBoxValue(existing.role) : "Lễ tân (RECEPTION)");
        roleBox.setMaxWidth(Double.MAX_VALUE);

        // Card 1: Tài khoản đăng nhập & Vai trò
        VBox accountCard = Util.createSectionCard("1. TÀI KHOẢN ĐĂNG NHẬP & PHÂN QUYỀN", "#38BDF8");
        if (isEdit) {
            VBox userBox = Util.labeledField("Tên đăng nhập (*)", username);
            VBox roleFieldBox = Util.labeledField("Vai trò hệ thống (*)", roleBox);
            HBox.setHgrow(userBox, Priority.ALWAYS);
            HBox.setHgrow(roleFieldBox, Priority.ALWAYS);
            accountCard.getChildren().add(new HBox(12, userBox, roleFieldBox));
            if (Session.isAdmin()) {
                Label resetHint = new Label(
                        "🔑 Admin có thể nhập mật khẩu mới bên dưới để cấp lại khi nhân viên/quản lý quên mật khẩu.");
                resetHint.setWrapText(true);
                resetHint.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #94A3B8;");
                accountCard.getChildren().addAll(
                        Util.labeledField("Đặt lại mật khẩu mới (tùy chọn)", passwordInputRow),
                        resetHint);
            }
        } else {
            VBox userBox = Util.labeledField("Tên đăng nhập (*)", username);
            VBox passBox = Util.labeledField("Mật khẩu khởi tạo", passwordInputRow);
            HBox.setHgrow(userBox, Priority.ALWAYS);
            HBox.setHgrow(passBox, Priority.ALWAYS);
            accountCard.getChildren().addAll(
                    new HBox(12, userBox, passBox),
                    Util.labeledField("Vai trò hệ thống (*)", roleBox));
        }

        // Card 2: Thông tin cá nhân & liên hệ
        VBox personalCard = Util.createSectionCard("2. THÔNG TIN CÁ NHÂN & LIÊN HỆ", "#10B981");
        VBox emailBox = Util.labeledField("Email công việc", email);
        VBox phoneBox = Util.labeledField("Số điện thoại", phone);
        HBox.setHgrow(emailBox, Priority.ALWAYS);
        HBox.setHgrow(phoneBox, Priority.ALWAYS);
        personalCard.getChildren().addAll(
                Util.labeledField("Họ và tên (*)", fullName),
                new HBox(12, emailBox, phoneBox));

        // Card 3: Ảnh đại diện
        File[] chosenImage = new File[1];
        StackPane previewBox = new StackPane();
        previewBox.getChildren().add(isEdit
                ? createAvatarNode(existing.profileImage, existing.fullName, 64)
                : createInitialsAvatar(null, 64));

        Button chooseImgBtn = new Button(isEdit ? "Đổi ảnh (PNG, JPG)" : "Chọn ảnh (PNG, JPG)");
        chooseImgBtn.getStyleClass().add("btn-outline");
        chooseImgBtn.setStyle("-fx-font-size: 12px; -fx-padding: 6 14;");

        Button clearImgBtn = new Button(isEdit ? "Khôi phục" : "Bỏ chọn");
        clearImgBtn.getStyleClass().add("btn-danger");
        clearImgBtn.setStyle("-fx-font-size: 12px; -fx-padding: 6 12;");
        clearImgBtn.setVisible(false);
        clearImgBtn.setManaged(false);

        Label imgHint = new Label("Hỗ trợ định dạng PNG, JPG, JPEG, WEBP");
        imgHint.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #94A3B8;");

        chooseImgBtn.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle(isEdit ? "Chọn ảnh đại diện mới" : "Chọn ảnh đại diện nhân viên");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                    "File ảnh (*.png, *.jpg, *.jpeg, *.gif, *.webp)",
                    "*.png", "*.jpg", "*.jpeg", "*.gif", "*.webp", "*.PNG", "*.JPG", "*.JPEG"));
            File f = fc.showOpenDialog(dialog.getDialogPane().getScene().getWindow());
            if (f != null) {
                chosenImage[0] = f;
                ImageView iv = new ImageView(new Image(f.toURI().toString(), 64, 64, true, true));
                iv.setFitWidth(64);
                iv.setFitHeight(64);
                javafx.scene.shape.Rectangle clip = new javafx.scene.shape.Rectangle(64, 64);
                clip.setArcWidth(12);
                clip.setArcHeight(12);
                iv.setClip(clip);
                previewBox.getChildren().setAll(iv);
                clearImgBtn.setVisible(true);
                clearImgBtn.setManaged(true);
            }
        });
        clearImgBtn.setOnAction(e -> {
            chosenImage[0] = null;
            previewBox.getChildren().setAll(isEdit
                    ? createAvatarNode(existing.profileImage, existing.fullName, 64)
                    : createInitialsAvatar(null, 64));
            clearImgBtn.setVisible(false);
            clearImgBtn.setManaged(false);
        });

        HBox imgBtnRow = new HBox(8, chooseImgBtn, clearImgBtn);
        imgBtnRow.setAlignment(Pos.CENTER_LEFT);
        HBox imgRow = new HBox(14, previewBox, new VBox(6, imgBtnRow, imgHint));
        imgRow.setAlignment(Pos.CENTER_LEFT);

        VBox avatarCard = Util.createSectionCard("3. ẢNH ĐẠI DIỆN NHÂN VIÊN", "#A78BFA");
        avatarCard.getChildren().add(imgRow);

        VBox form = new VBox(12, banner, accountCard, personalCard, avatarCard);
        form.setPadding(new Insets(16, 20, 14, 20));
        form.setPrefWidth(540);

        Util.setScrollableContent(dialog, form, 590);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);
        Util.styleDialogButtons(dialog, isEdit ? "Lưu thay đổi" : "Thêm nhân viên", "Hủy bỏ");

        boolean isSelfEdit = isEdit && ((Session.getUserId() != null
                && java.util.Objects.equals(existing.id, Session.getUserId()))
                || (Session.getUsername() != null && Session.getUsername().equalsIgnoreCase(existing.username)));
        if (isSelfEdit) {
            roleBox.setDisable(true);
        }

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        if (okBtn != null) {
            okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
                String u = username.getText().trim();
                String fn = fullName.getText().trim();
                String em = email.getText().trim();
                String ph = phone.getText().trim();
                String p = password.getText().trim();

                if (u.isEmpty() || fn.isEmpty()) {
                    Util.error("Vui lòng nhập đầy đủ Tên đăng nhập và Họ tên.");
                    ev.consume();
                    return;
                }
                if (u.length() > 30) {
                    Util.error("Tên đăng nhập không được vượt quá 30 ký tự.");
                    ev.consume();
                    return;
                }
                if (fn.length() > 30) {
                    Util.error("Họ và tên không được vượt quá 30 ký tự.");
                    ev.consume();
                    return;
                }
                if (!em.isEmpty() && !em.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
                    Util.error("Định dạng email không hợp lệ.");
                    ev.consume();
                    return;
                }
                if (!ph.isEmpty() && !ph.matches("^\\d{10}$")) {
                    Util.error("Số điện thoại phải gồm đúng 10 chữ số (hoặc để trống).");
                    ev.consume();
                    return;
                }
                if (!p.isEmpty() && p.length() < 6) {
                    Util.error("Mật khẩu phải từ 6 ký tự trở lên.");
                    ev.consume();
                }
            });
        }

        dialog.setResultConverter(bt -> {
            if (bt == ButtonType.OK) {
                String u = username.getText().trim();
                String fn = fullName.getText().trim();
                String em = email.getText().trim();
                String ph = phone.getText().trim();
                String role = roleFromDisplay(roleBox.getValue());
                String jt = roleDisplay(role);

                if (isEdit) {
                    String rawPass = password.getText() != null ? password.getText().trim() : "";
                    String newPass = (Session.isAdmin() && !rawPass.isEmpty()) ? rawPass : null;
                    if (chosenImage[0] != null) {
                        Util.runAsync(() -> {
                            String imgUrl = ApiService.uploadStaffImage(chosenImage[0]);
                            return ApiService.updateStaff(existing.id, u, newPass, fn, em, ph, jt, role, null, imgUrl,
                                    null);
                        }, s -> reload.run());
                    } else {
                        Util.runAsync(
                                () -> ApiService.updateStaff(existing.id, u, newPass, fn, em, ph, jt, role, null,
                                        existing.profileImage, null),
                                s -> reload.run());
                    }
                } else {
                    String p = password.getText().trim();
                    if (chosenImage[0] != null) {
                        Util.runAsync(() -> {
                            String imgUrl = ApiService.uploadStaffImage(chosenImage[0]);
                            return ApiService.createStaff(u, p, fn, em, ph, jt, role, null, imgUrl);
                        }, s -> reload.run());
                    } else {
                        Util.runAsync(() -> ApiService.createStaff(u, p, fn, em, ph, jt, role, null, null),
                                s -> reload.run());
                    }
                }
            }
            return null;
        });
        dialog.showAndWait();
    }

    private static String roleDisplay(String role) {
        if (role == null)
            return "Nhân viên";
        return switch (role.toUpperCase()) {
            case "ADMIN" -> "Admin";
            case "MANAGER" -> "Quản lý";
            case "RECEPTION" -> "Lễ tân";
            default -> role;
        };
    }

    private static String roleFromDisplay(String boxVal) {
        if (boxVal == null)
            return "RECEPTION";
        if (boxVal.contains("ADMIN"))
            return "ADMIN";
        if (boxVal.contains("MANAGER"))
            return "MANAGER";
        return "RECEPTION";
    }

    private static String roleToBoxValue(String role) {
        if (role == null)
            return "Lễ tân (RECEPTION)";
        return switch (role.toUpperCase()) {
            case "ADMIN" -> "Quản trị viên (ADMIN)";
            case "MANAGER" -> "Quản lý (MANAGER)";
            default -> "Lễ tân (RECEPTION)";
        };
    }

    // ── Pagination helpers ────────────────────────────────────────────────
    private static void renderPageButtons(HBox box, int cur, int total, java.util.function.Consumer<Integer> onSelect) {
        box.getChildren().clear();

        Button prev = new Button("‹");
        prev.setStyle(pageButtonStyle(false));
        prev.setDisable(cur <= 1);
        prev.setOnAction(e -> onSelect.accept(cur - 1));
        box.getChildren().add(prev);

        if (total <= 7) {
            for (int i = 1; i <= total; i++) {
                box.getChildren().add(createNumBtn(i, i == cur, onSelect));
            }
        } else {
            if (cur <= 4) {
                for (int i = 1; i <= 4; i++) {
                    box.getChildren().add(createNumBtn(i, i == cur, onSelect));
                }
                box.getChildren().add(createEllipsis());
                box.getChildren().add(createNumBtn(total, total == cur, onSelect));
            } else if (cur >= total - 3) {
                box.getChildren().add(createNumBtn(1, 1 == cur, onSelect));
                box.getChildren().add(createEllipsis());
                for (int i = total - 3; i <= total; i++) {
                    box.getChildren().add(createNumBtn(i, i == cur, onSelect));
                }
            } else {
                box.getChildren().add(createNumBtn(1, 1 == cur, onSelect));
                box.getChildren().add(createEllipsis());
                box.getChildren().add(createNumBtn(cur - 1, false, onSelect));
                box.getChildren().add(createNumBtn(cur, true, onSelect));
                box.getChildren().add(createNumBtn(cur + 1, false, onSelect));
                box.getChildren().add(createEllipsis());
                box.getChildren().add(createNumBtn(total, false, onSelect));
            }
        }

        Button next = new Button("›");
        next.setStyle(pageButtonStyle(false));
        next.setDisable(cur >= total);
        next.setOnAction(e -> onSelect.accept(cur + 1));
        box.getChildren().add(next);
    }

    private static Button createNumBtn(int page, boolean active, java.util.function.Consumer<Integer> onSelect) {
        Button b = new Button(String.valueOf(page));
        b.setStyle(pageButtonStyle(active));
        b.setOnAction(e -> {
            if (!active)
                onSelect.accept(page);
        });
        return b;
    }

    private static Label createEllipsis() {
        Label l = new Label("…");
        l.setStyle("-fx-text-fill: #64748B; -fx-padding: 0 4; -fx-font-weight: 700;");
        return l;
    }

    private static String pageButtonStyle(boolean active) {
        if (active) {
            return "-fx-background-color: #D97706; -fx-text-fill: #FFFFFF; " +
                    "-fx-font-weight: 700; -fx-min-width: 30px; -fx-min-height: 30px; " +
                    "-fx-background-radius: 6; -fx-font-size: 12px; -fx-cursor: hand;";
        }
        return "-fx-background-color: #1E293B; -fx-text-fill: #94A3B8; " +
                "-fx-border-color: rgba(148, 163, 184, 0.25); -fx-border-radius: 6; " +
                "-fx-background-radius: 6; -fx-min-width: 30px; -fx-min-height: 30px; " +
                "-fx-font-size: 12px; -fx-cursor: hand;";
    }

    // ── Helper hiển thị ảnh đại diện / Avatar chữ cái ────────────────
    private static Node createAvatarNode(String pathOrUrl, String nameFallback, double size) {
        if (pathOrUrl == null || pathOrUrl.isBlank()) {
            return createInitialsAvatar(nameFallback, size);
        }
        try {
            String fullUrl = pathOrUrl.trim();
            if (fullUrl.startsWith("http://") || fullUrl.startsWith("https://")) {
                // Đã là URL đầy đủ
            } else if (fullUrl.startsWith("/")) {
                fullUrl = ApiClient.BASE_URL + fullUrl;
            } else {
                File local = new File(fullUrl);
                if (local.exists()) {
                    fullUrl = local.toURI().toString();
                } else {
                    fullUrl = ApiClient.BASE_URL + "/" + fullUrl;
                }
            }

            Image img = new Image(fullUrl, size * 2, size * 2, true, true, true);
            ImageView iv = new ImageView(img);
            iv.setFitWidth(size);
            iv.setFitHeight(size);
            iv.setPreserveRatio(false);

            javafx.scene.shape.Rectangle clip = new javafx.scene.shape.Rectangle(size, size);
            double arc = size >= 50 ? 12 : 8;
            clip.setArcWidth(arc);
            clip.setArcHeight(arc);
            iv.setClip(clip);

            StackPane container = new StackPane(iv);
            container.setMinSize(size, size);
            container.setPrefSize(size, size);
            container.setMaxSize(size, size);
            container.setStyle(
                    "-fx-background-color: #1E293B; -fx-border-color: #334155; -fx-border-width: 1; -fx-border-radius: "
                            + (int) arc + "; -fx-background-radius: " + (int) arc + ";");

            img.errorProperty().addListener((obs, oldVal, isError) -> {
                if (Boolean.TRUE.equals(isError)) {
                    javafx.application.Platform.runLater(() -> {
                        container.getChildren().setAll(createInitialsAvatar(nameFallback, size));
                    });
                }
            });

            return container;
        } catch (Exception e) {
            return createInitialsAvatar(nameFallback, size);
        }
    }

    private static Node createAvatarNode(String pathOrUrl, double size) {
        return createAvatarNode(pathOrUrl, null, size);
    }

    private static StackPane createInitialsAvatar(String name, double size) {
        StackPane placeholder = new StackPane();
        placeholder.setMinSize(size, size);
        placeholder.setPrefSize(size, size);
        placeholder.setMaxSize(size, size);

        String initial = "👤";
        if (name != null && !name.isBlank()) {
            String[] parts = name.trim().split("\\s+");
            String last = parts[parts.length - 1];
            if (!last.isEmpty()) {
                initial = last.substring(0, 1).toUpperCase();
            }
        }

        Label lbl = new Label(initial);
        double fSize = Math.max(11, size * 0.42);
        lbl.setStyle("-fx-font-size: " + (int) fSize + "px; -fx-font-weight: 800; -fx-text-fill: #E2E8F0;");

        placeholder.getChildren().add(lbl);
        double arc = size >= 50 ? 12 : 8;
        placeholder.setStyle(
                "-fx-background-color: #1E293B; -fx-border-color: #334155; -fx-border-width: 1.2; -fx-border-radius: "
                        + (int) arc + "; -fx-background-radius: " + (int) arc + ";");
        return placeholder;
    }
}

package com.lotusstay.javafx.ui;

import com.lotusstay.javafx.model.PaymentMethodItem;
import com.lotusstay.javafx.net.ApiClient;
import com.lotusstay.javafx.net.ApiService;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.List;

public class PaymentMethodsView {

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

        Label title = new Label("Danh mục phương thức thanh toán");
        title.getStyleClass().add("section-title");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: 700;");

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        headerRow.getChildren().addAll(title, topSpacer);

        // Data collection
        ObservableList<PaymentMethodItem> tableData = FXCollections.observableArrayList();

        // Toolbar
        TextField search = new TextField();
        search.setPromptText("🔍 Tìm theo STT, tên phương thức, ngân hàng, STK...");
        search.setPrefWidth(420);
        search.setMinWidth(360);
        search.setPrefHeight(38);

        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("Tất cả trạng thái", "Đang sử dụng", "Tạm dừng");
        statusFilter.setValue("Tất cả trạng thái");
        statusFilter.setMinWidth(180);
        statusFilter.setPrefWidth(180);
        statusFilter.setPrefHeight(38);

        Button searchBtn = new Button("Tìm kiếm");
        searchBtn.getStyleClass().add("btn-outline");
        searchBtn.setGraphic(IconUtils.icon("search", 13, Color.web("#94A3B8")));
        searchBtn.setMinWidth(Region.USE_PREF_SIZE);

        Button refreshBtn = new Button("Làm mới");
        refreshBtn.getStyleClass().add("btn-outline");
        refreshBtn.setGraphic(IconUtils.icon("refresh", 13, Color.web("#94A3B8")));
        refreshBtn.setMinWidth(Region.USE_PREF_SIZE);

        Button addBtn = new Button("Thêm phương thức");
        addBtn.getStyleClass().add("btn-gold");
        addBtn.setGraphic(IconUtils.icon("plus", 14, Color.web("#0A0D14")));
        addBtn.setMinWidth(Region.USE_PREF_SIZE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        ComboBox<String> sortOrder = new ComboBox<>();
        sortOrder.getItems().addAll("STT tăng dần", "STT giảm dần");
        sortOrder.setValue("STT tăng dần");

        HBox toolbar = new HBox(10, search, statusFilter, searchBtn, refreshBtn, spacer, addBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        // Table
        TableView<PaymentMethodItem> table = new TableView<>();
        table.getStyleClass().add("table-view");
        table.setItems(tableData);
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setPlaceholder(new Label("Chưa có phương thức thanh toán nào trong hệ thống."));

        // Pagination Bar
        int[] currentPage = new int[] { 1 };
        int[] currentPageSize = new int[] { PaginationHelper.DEFAULT_PAGE_SIZE };
        PaginationHelper.PaginationBar paginationBar = new PaginationHelper.PaginationBar("phương thức thanh toán");

        final Runnable[] loadPageRef = new Runnable[1];
        reloadPageRef[0] = () -> {
            currentPage[0] = 1;
            loadPageRef[0].run();
        };
        loadPageRef[0] = () -> {
            String q = search.getText() == null ? "" : search.getText().trim();
            String stVal = statusFilter.getValue();
            Boolean active = null;
            if ("Đang sử dụng".equals(stVal)) {
                active = true;
            } else if ("Tạm dừng".equals(stVal)) {
                active = false;
            }

            final Boolean fActive = active;
            String sDir = "STT giảm dần".equals(sortOrder.getValue()) ? "desc" : "asc";
            Util.runAsync(() -> ApiService.paymentMethodsPage(currentPage[0], currentPageSize[0], q, fActive, sDir),
                    page -> {
                        long totalElements = page.totalElements;
                        currentPage[0] = Math.max(1, page.pageNo);
                        tableData.setAll(page.getContent() != null ? page.getContent() : List.of());
                        table.scrollTo(0);

                        paginationBar.update(currentPage[0], currentPageSize[0], totalElements, newPage -> {
                            currentPage[0] = newPage;
                            loadPageRef[0].run();
                        });
                    });
        };
        Runnable reload = () -> loadPageRef[0].run();
        Runnable doSearch = () -> {
            currentPage[0] = 1;
            reload.run();
        };

        searchBtn.setOnAction(e -> doSearch.run());
        search.setOnAction(e -> doSearch.run());

        paginationBar.getPageSizeCombo().setOnAction(e -> {
            Integer selectedSize = paginationBar.getPageSizeCombo().getValue();
            if (selectedSize != null && selectedSize != currentPageSize[0]) {
                currentPageSize[0] = selectedSize;
                currentPage[0] = 1;
                reload.run();
            }
        });

        refreshBtn.setOnAction(e -> {
            search.clear();
            statusFilter.setValue("Tất cả trạng thái");
            doSearch.run();
        });

        // 1. Cột STT
        TableColumn<PaymentMethodItem, String> idCol = new TableColumn<>();
        idCol.setMinWidth(82);
        idCol.setPrefWidth(88);
        Label idHeader = new Label("STT ▲");
        idHeader.setStyle("-fx-font-weight: 800; -fx-cursor: hand; -fx-text-fill: #FFFFFF; -fx-font-size: 13px;");
        idCol.setGraphic(idHeader);
        idCol.setSortable(false);
        Util.setupSequentialSttColumn(
                idCol,
                () -> currentPage[0],
                () -> currentPageSize[0],
                "-fx-font-weight: 800; -fx-alignment: CENTER_LEFT; -fx-font-size: 13.5px; -fx-text-fill: #FFFFFF;",
                Pos.CENTER_LEFT);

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

        // 2. Cột Ảnh QR
        TableColumn<PaymentMethodItem, Node> qrCol = new TableColumn<>("Ảnh QR");
        qrCol.setMinWidth(105);
        qrCol.setPrefWidth(115);
        qrCol.setCellValueFactory(d -> {
            PaymentMethodItem pm = d.getValue();
            if (isCashMethod(pm.name)) {
                return new SimpleObjectProperty<>(createEmptyQrNode());
            }
            return new SimpleObjectProperty<>(
                    createQrThumbnailNode(pm.qrImage, 36, () -> showQrPreviewModal(pm)));
        });
        qrCol.setStyle("-fx-alignment: CENTER;");

        // 3. Cột Tên phương thức
        TableColumn<PaymentMethodItem, String> nameCol = new TableColumn<>("Tên phương thức");
        nameCol.setMinWidth(245);
        nameCol.setPrefWidth(270);
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().name));
        nameCol.setStyle("-fx-font-weight: 800; -fx-font-size: 13px;");

        // 4. Cột Ngân hàng liên kết
        TableColumn<PaymentMethodItem, String> bankCol = new TableColumn<>("Ngân hàng");
        bankCol.setMinWidth(140);
        bankCol.setPrefWidth(155);
        bankCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().bankName != null && !d.getValue().bankName.isBlank() ? d.getValue().bankName : "—"));
        bankCol.setStyle("-fx-font-weight: 700; -fx-text-fill: #38BDF8; -fx-font-size: 12.5px;");

        // 5. Cột Số tài khoản
        TableColumn<PaymentMethodItem, String> accNumCol = new TableColumn<>("Số tài khoản");
        accNumCol.setMinWidth(150);
        accNumCol.setPrefWidth(165);
        accNumCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().accountNumber != null && !d.getValue().accountNumber.isBlank() ? d.getValue().accountNumber
                        : "—"));
        accNumCol.setStyle("-fx-font-weight: 800; -fx-text-fill: #F59E0B; -fx-font-size: 12.5px;");

        // 6. Cột Chủ tài khoản
        TableColumn<PaymentMethodItem, String> holderCol = new TableColumn<>("Chủ tài khoản");
        holderCol.setMinWidth(170);
        holderCol.setPrefWidth(190);
        holderCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().accountHolderName != null && !d.getValue().accountHolderName.isBlank()
                        ? d.getValue().accountHolderName
                        : "—"));
        holderCol.setStyle("-fx-font-weight: 600; -fx-text-fill: #CBD5E1; -fx-font-size: 12px;");

        // 7. Cột Ghi chú
        TableColumn<PaymentMethodItem, String> noteCol = new TableColumn<>("Ghi chú");
        noteCol.setMinWidth(175);
        noteCol.setPrefWidth(205);
        noteCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().note != null && !d.getValue().note.isBlank() ? d.getValue().note : "—"));
        noteCol.setStyle("-fx-font-size: 12px; -fx-text-fill: #94A3B8;");

        // 8. Cột Ngày tạo
        TableColumn<PaymentMethodItem, String> createdCol = new TableColumn<>("Ngày tạo");
        createdCol.setMinWidth(165);
        createdCol.setPrefWidth(175);
        createdCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().formattedCreatedAt()));
        createdCol.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #CBD5E1; -fx-alignment: CENTER_LEFT;");

        // 9. Cột Ngày sửa
        TableColumn<PaymentMethodItem, String> modifiedCol = new TableColumn<>("Ngày sửa");
        modifiedCol.setMinWidth(165);
        modifiedCol.setPrefWidth(175);
        modifiedCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().formattedModifiedAt()));
        modifiedCol.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #CBD5E1; -fx-alignment: CENTER_LEFT;");

        // 10. Cột Trạng thái
        TableColumn<PaymentMethodItem, String> statusCol = new TableColumn<>("Trạng thái");
        statusCol.setMinWidth(160);
        statusCol.setPrefWidth(175);
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().statusDisplay()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    PaymentMethodItem pm = getTableView().getItems().get(getIndex());
                    Label badge = new Label(item);
                    badge.getStyleClass().addAll("badge", pm.badgeClass());
                    badge.setMinWidth(Region.USE_PREF_SIZE);
                    badge.setStyle("-fx-font-size: 12px; -fx-font-weight: 800; -fx-padding: 4 12;");
                    setGraphic(badge);
                    setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                    setAlignment(Pos.CENTER_LEFT);
                }
            }
        });

        // 11. Cột Thao tác
        TableColumn<PaymentMethodItem, Void> actionCol = new TableColumn<>("Thao tác");
        actionCol.setMinWidth(170);
        actionCol.setPrefWidth(180);
        actionCol.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = new Button("Sửa");
            private final Button delBtn = new Button("Xóa");
            private final HBox box = new HBox(8, editBtn, delBtn);

            {
                editBtn.getStyleClass().add("btn-action-edit");
                editBtn.setGraphic(IconUtils.icon("edit", 12, Color.WHITE));
                editBtn.setGraphicTextGap(6);
                editBtn.setMinWidth(68);
                editBtn.setStyle("-fx-padding: 4 11; -fx-font-size: 12px; -fx-font-weight: 600; -fx-min-width: 68px;");

                delBtn.getStyleClass().add("btn-danger");
                delBtn.setGraphic(IconUtils.icon("trash", 12, Color.WHITE));
                delBtn.setGraphicTextGap(6);
                delBtn.setMinWidth(68);
                delBtn.setStyle("-fx-padding: 4 11; -fx-font-size: 12px; -fx-font-weight: 600; -fx-min-width: 68px;");

                box.setAlignment(Pos.CENTER_LEFT);
                setAlignment(Pos.CENTER_LEFT);

                editBtn.setOnAction(e -> {
                    PaymentMethodItem pm = getTableView().getItems().get(getIndex());
                    openPaymentMethodDialog(pm, reload);
                });

                delBtn.setOnAction(e -> {
                    PaymentMethodItem pm = getTableView().getItems().get(getIndex());
                    Util.confirmDelete(
                            "Xác nhận xóa phương thức thanh toán",
                            "Xác nhận xóa phương thức \"" + pm.name + "\"?",
                            "Bạn có chắc chắn muốn xóa phương thức thanh toán \"" + pm.name
                                    + "\" không?\nHành động này sẽ ngưng sử dụng phương thức thanh toán này.",
                            () -> Util.runAsyncVoid(() -> ApiService.deletePaymentMethod(pm.id), reload));
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        table.getColumns().addAll(idCol, qrCol, nameCol, bankCol, accNumCol, holderCol, noteCol, createdCol,
                modifiedCol, statusCol, actionCol);

        // Reload logic
        reload.run();

        addBtn.setOnAction(e -> openPaymentMethodDialog(null, reload));

        card.getChildren().addAll(headerRow, toolbar, table, paginationBar);
        root.setCenter(card);
        return root;
    }

    private static void openPaymentMethodDialog(PaymentMethodItem existing, Runnable reload) {
        boolean isEdit = existing != null;
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Cập nhật phương thức thanh toán" : "Thêm mới phương thức thanh toán");
        dialog.getDialogPane().getStylesheets().add(
                PaymentMethodsView.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());
        dialog.getDialogPane().setStyle("-fx-background-color: #0A0D14;");

        HBox banner = Util.createDialogTopBanner(
                isEdit ? "Cập nhật phương thức thanh toán" : "Thêm mới phương thức thanh toán",
                "Kênh thanh toán",
                "#10B981");

        TextField name = new TextField(isEdit ? existing.name : "");
        name.setPromptText("Tên phương thức (VD: Chuyển khoản Vietcombank, Tiền mặt)");

        TextField bankName = new TextField(isEdit && existing.bankName != null ? existing.bankName : "");
        bankName.setPromptText("VD: Vietcombank, MB Bank, Techcombank");

        TextField accNum = new TextField(isEdit && existing.accountNumber != null ? existing.accountNumber : "");
        accNum.setPromptText("VD: 1029384756");
        accNum.setStyle("-fx-font-weight: 800; -fx-text-fill: #FBBF24;");

        TextField holder = new TextField(
                isEdit && existing.accountHolderName != null ? existing.accountHolderName : "");
        holder.setPromptText("VD: KHACH SAN LOTUSSTAY");

        TextField note = new TextField(isEdit && existing.note != null ? existing.note : "");
        note.setPromptText("Ghi chú (VD: Tài khoản nhận tiền phòng và dịch vụ)");

        // ── Upload / Chọn ảnh mã QR ──
        File[] chosenQrFile = new File[1];
        boolean[] qrRemoved = new boolean[1];
        StackPane qrPreviewBox = new StackPane();
        qrPreviewBox.getChildren().add(createQrThumbnailNode(isEdit ? existing.qrImage : null, 68, null));

        Button chooseQrBtn = new Button(
                isEdit && existing.qrImage != null && !existing.qrImage.isBlank() ? "Đổi ảnh QR" : "Chọn ảnh QR");
        chooseQrBtn.getStyleClass().add("btn-outline");
        chooseQrBtn.setStyle("-fx-font-size: 12px; -fx-padding: 5 12;");

        Button clearQrBtn = new Button("Bỏ chọn");
        clearQrBtn.getStyleClass().add("btn-danger");
        clearQrBtn.setStyle("-fx-font-size: 12px; -fx-padding: 5 10;");
        clearQrBtn.setVisible(isEdit && existing.qrImage != null && !existing.qrImage.isBlank());

        chooseQrBtn.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Chọn file ảnh mã QR thanh toán");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                    "File ảnh (*.png, *.jpg, *.jpeg, *.webp)",
                    "*.png", "*.jpg", "*.jpeg", "*.webp", "*.PNG", "*.JPG", "*.JPEG"));
            File f = fc.showOpenDialog(dialog.getDialogPane().getScene().getWindow());
            if (f != null) {
                chosenQrFile[0] = f;
                qrRemoved[0] = false;
                ImageView iv = new ImageView(new Image(f.toURI().toString(), 68, 68, true, true));
                iv.setFitWidth(68);
                iv.setFitHeight(68);
                javafx.scene.shape.Rectangle clip = new javafx.scene.shape.Rectangle(68, 68);
                clip.setArcWidth(8);
                clip.setArcHeight(8);
                iv.setClip(clip);
                qrPreviewBox.getChildren().setAll(iv);
                clearQrBtn.setText("Bỏ chọn");
                clearQrBtn.setVisible(true);
            }
        });

        clearQrBtn.setOnAction(e -> {
            chosenQrFile[0] = null;
            qrRemoved[0] = true;
            qrPreviewBox.getChildren().setAll(createQrThumbnailNode(null, 68, null));
            clearQrBtn.setVisible(false);
        });

        HBox qrRow = new HBox(12, qrPreviewBox, new VBox(8, chooseQrBtn, clearQrBtn));
        qrRow.setAlignment(Pos.CENTER_LEFT);

        CheckBox activeCb = new CheckBox("Kích hoạt sử dụng phương thức này");
        activeCb.setSelected(!isEdit || (existing.active != null && existing.active));
        activeCb.setStyle("-fx-text-fill: #F1F5F9; -fx-font-weight: 700;");

        VBox generalCard = Util.createSectionCard("1. THÔNG TIN PHƯƠNG THỨC", "#10B981");
        generalCard.getChildren().addAll(
                labeledBox("Tên phương thức thanh toán (*)", name),
                labeledBox("Ghi chú phương thức", note),
                activeCb);

        HBox bankRow = new HBox(12,
                wrapFlex(labeledBox("Ngân hàng liên kết", bankName)),
                wrapFlex(labeledBox("Số tài khoản", accNum)));
        VBox holderBox = labeledBox("Tên chủ tài khoản thụ hưởng", holder);
        VBox qrBox = labeledBox("Mã QR thanh toán (Tải lên ảnh)", qrRow);

        VBox bankCard = Util.createSectionCard("2. TÀI KHOẢN NGÂN HÀNG & MÃ QR", "#38BDF8");
        bankCard.getChildren().addAll(bankRow, holderBox, qrBox);

        // Tiền mặt: không cần mã QR và không cần thông tin ngân hàng
        Runnable updateCashVisibility = () -> {
            boolean isCash = isCashMethod(name.getText());
            bankCard.setVisible(!isCash);
            bankCard.setManaged(!isCash);
        };
        name.textProperty().addListener((obs, oldVal, newVal) -> updateCashVisibility.run());
        updateCashVisibility.run();

        VBox form = new VBox(12, banner, generalCard, bankCard);
        form.setPadding(new Insets(16, 20, 14, 20));
        form.setPrefWidth(540);

        Util.setScrollableContent(dialog, form, 540);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);
        Util.styleDialogButtons(dialog, isEdit ? "Lưu thay đổi" : "Thêm phương thức", "Hủy bỏ");

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        if (okBtn != null) {
            okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
                if (name.getText().trim().isBlank()) {
                    Util.error("Tên phương thức thanh toán không được để trống.");
                    ev.consume();
                }
            });
        }

        dialog.setResultConverter(bt -> {
            if (bt == ButtonType.OK) {
                String nameVal = name.getText().trim();
                boolean isCash = isCashMethod(nameVal);
                String bankVal = isCash ? "" : bankName.getText().trim();
                String accVal = isCash ? "" : accNum.getText().trim();
                String holderVal = isCash ? "" : holder.getText().trim().toUpperCase();
                String noteVal = note.getText().trim();
                boolean act = activeCb.isSelected();

                Util.runAsync(() -> {
                    String finalQr = (isEdit && !isCash) ? existing.qrImage : null;
                    if (!isCash) {
                        if (chosenQrFile[0] != null) {
                            String uploadedUrl = ApiService.uploadPaymentMethodQr(chosenQrFile[0]);
                            if (uploadedUrl != null) {
                                finalQr = uploadedUrl;
                            }
                        } else if (qrRemoved[0]) {
                            finalQr = "";
                        }
                    } else {
                        finalQr = "";
                    }

                    if (isEdit) {
                        return ApiService.updatePaymentMethod(existing.id, nameVal, bankVal, accVal, holderVal, finalQr,
                                noteVal, act);
                    } else {
                        return ApiService.createPaymentMethod(nameVal, bankVal, accVal, holderVal, finalQr, noteVal,
                                act);
                    }
                }, pm -> reload.run());
            }
            return null;
        });
        dialog.showAndWait();
    }

    public static boolean isCashMethod(String name) {
        if (name == null)
            return false;
        String n = name.trim().toLowerCase();
        return n.contains("tiền mặt") || n.contains("tien mat") || n.contains("cash");
    }

    private static Node createEmptyQrNode() {
        Label lbl = new Label("—");
        lbl.setStyle("-fx-text-fill: #64748B; -fx-font-size: 13px; -fx-font-weight: 700;");
        StackPane sp = new StackPane(lbl);
        sp.setAlignment(Pos.CENTER);
        return sp;
    }

    private static Node createQrThumbnailNode(String pathOrUrl, double size, Runnable onClick) {
        if (pathOrUrl == null || pathOrUrl.isBlank()) {
            StackPane placeholder = new StackPane();
            placeholder.setMinSize(size, size);
            placeholder.setPrefSize(size, size);
            placeholder.setMaxSize(size, size);
            placeholder.setStyle(
                    "-fx-background-color: #1E293B; -fx-border-color: #334155; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8;");
            Label lbl = new Label("—");
            lbl.setStyle("-fx-text-fill: #64748B; -fx-font-size: 13px; -fx-font-weight: 700;");
            placeholder.getChildren().add(lbl);
            return placeholder;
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
            clip.setArcWidth(8);
            clip.setArcHeight(8);
            iv.setClip(clip);

            StackPane container = new StackPane(iv);
            container.setMinSize(size, size);
            container.setPrefSize(size, size);
            container.setMaxSize(size, size);
            container.setStyle(
                    "-fx-background-color: #FFFFFF; -fx-border-color: #475569; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8; -fx-cursor: hand;");

            Tooltip.install(container, new Tooltip("Nhấp để xem ảnh mã QR kích thước lớn"));
            if (onClick != null) {
                container.setOnMouseClicked(e -> onClick.run());
            }

            img.errorProperty().addListener((obs, oldVal, isError) -> {
                if (Boolean.TRUE.equals(isError)) {
                    javafx.application.Platform.runLater(() -> {
                        container.setStyle(
                                "-fx-background-color: #1E293B; -fx-border-color: #334155; -fx-border-width: 1; -fx-border-radius: 8; -fx-background-radius: 8;");
                        Label errLbl = new Label("QR");
                        errLbl.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 11px; -fx-font-weight: 700;");
                        container.getChildren().setAll(errLbl);
                    });
                }
            });

            return container;
        } catch (Exception e) {
            StackPane placeholder = new StackPane(new Label("—"));
            placeholder.setMinSize(size, size);
            placeholder.setPrefSize(size, size);
            return placeholder;
        }
    }

    private static void showQrPreviewModal(PaymentMethodItem pm) {
        if (pm.qrImage == null || pm.qrImage.isBlank())
            return;

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Mã QR Thanh Toán — " + pm.name);
        dialog.getDialogPane().getStylesheets().add(
                PaymentMethodsView.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());

        String fullUrl = pm.qrImage.trim();
        if (fullUrl.startsWith("http://") || fullUrl.startsWith("https://")) {
            // full URL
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

        Image img = new Image(fullUrl, 320, 320, true, true, true);
        ImageView iv = new ImageView(img);
        iv.setFitWidth(240);
        iv.setFitHeight(240);
        iv.setPreserveRatio(true);

        StackPane qrBox = new StackPane(iv);
        qrBox.setStyle(
                "-fx-background-color: #FFFFFF; -fx-padding: 16; -fx-background-radius: 12; -fx-border-color: #E2E8F0; -fx-border-radius: 12; -fx-border-width: 2;");
        qrBox.setAlignment(Pos.CENTER);

        VBox content = new VBox(12);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(20));

        Label title = new Label(pm.name);
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: 800; -fx-text-fill: #F59E0B;");

        String bankText = (pm.bankName != null ? pm.bankName : "") +
                (pm.accountNumber != null && !pm.accountNumber.isBlank() ? " • STK: " + pm.accountNumber : "");
        Label bankInfo = new Label(bankText);
        bankInfo.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #38BDF8;");

        Label holderInfo = new Label(
                pm.accountHolderName != null && !pm.accountHolderName.isBlank() ? "Chủ TK: " + pm.accountHolderName
                        : "");
        holderInfo.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #E2E8F0;");

        content.getChildren().addAll(title, qrBox, bankInfo, holderInfo);

        if (pm.note != null && !pm.note.isBlank()) {
            Label noteLbl = new Label("Ghi chú: " + pm.note);
            noteLbl.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #94A3B8; -fx-font-style: italic;");
            noteLbl.setWrapText(true);
            noteLbl.setMaxWidth(300);
            content.getChildren().add(noteLbl);
        }

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    private static VBox labeledBox(String label, javafx.scene.Node field) {
        Label l = new Label(label);
        l.getStyleClass().add("form-label");
        return new VBox(4, l, field);
    }

    private static VBox wrapFlex(VBox box) {
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }
}

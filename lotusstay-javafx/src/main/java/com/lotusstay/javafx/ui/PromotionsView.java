package com.lotusstay.javafx.ui;

import com.lotusstay.javafx.model.Promotion;
import com.lotusstay.javafx.net.ApiService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

public class PromotionsView {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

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

        Label title = new Label("Quản lý chương trình khuyến mãi & Voucher");
        title.getStyleClass().add("section-title");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: 700;");

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        headerRow.getChildren().addAll(title, topSpacer);

        // Data collection
        ObservableList<Promotion> masterData = FXCollections.observableArrayList();
        ObservableList<Promotion> pagedData = FXCollections.observableArrayList();

        // Toolbar
        TextField search = new TextField();
        search.setPromptText("🔍 Tìm STT, mã voucher, tên chương trình...");
        search.setPrefWidth(310);
        search.setMinWidth(220);
        search.setPrefHeight(38);

        ComboBox<String> typeFilter = new ComboBox<>();
        typeFilter.getItems().addAll("Tất cả hình thức", "Phần trăm (%)", "Số tiền (VNĐ)");
        typeFilter.setValue("Tất cả hình thức");
        typeFilter.setMinWidth(155);
        typeFilter.setPrefWidth(165);
        typeFilter.setPrefHeight(38);

        ComboBox<String> statusFilter = new ComboBox<>();
        statusFilter.getItems().addAll("Tất cả trạng thái", "Đang áp dụng", "Sắp diễn ra", "Đã hết hạn", "Tạm ngưng");
        statusFilter.setValue("Tất cả trạng thái");
        statusFilter.setMinWidth(155);
        statusFilter.setPrefWidth(165);
        statusFilter.setPrefHeight(38);

        Button searchBtn = new Button("Tìm kiếm");
        searchBtn.getStyleClass().add("btn-outline");
        searchBtn.setGraphic(IconUtils.icon("search", 13, Color.web("#94A3B8")));
        searchBtn.setMinWidth(Region.USE_PREF_SIZE);

        Button refreshBtn = new Button("Làm mới");
        refreshBtn.getStyleClass().add("btn-outline");
        refreshBtn.setGraphic(IconUtils.icon("refresh", 13, Color.web("#94A3B8")));
        refreshBtn.setMinWidth(Region.USE_PREF_SIZE);

        Button addBtn = new Button("Thêm khuyến mãi");
        addBtn.getStyleClass().add("btn-gold");
        addBtn.setGraphic(IconUtils.icon("plus", 14, Color.web("#0A0D14")));
        addBtn.setMinWidth(Region.USE_PREF_SIZE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        ComboBox<String> sortOrder = new ComboBox<>();
        sortOrder.getItems().addAll("STT tăng dần", "STT giảm dần");
        sortOrder.setValue("STT tăng dần");

        HBox toolbar = new HBox(8, search, typeFilter, statusFilter, searchBtn, refreshBtn, spacer, addBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        // Table
        TableView<Promotion> table = new TableView<>();
        table.getStyleClass().add("table-view");
        table.setItems(pagedData);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setPlaceholder(new Label("Chưa có chương trình khuyến mãi nào trong hệ thống."));

        // ── Pagination Bar & Logic ────────────────────────────────────────────
        int[] currentPage = new int[]{1};
        int[] currentPageSize = new int[]{PaginationHelper.DEFAULT_PAGE_SIZE};
        PaginationHelper.PaginationBar paginationBar = new PaginationHelper.PaginationBar("khuyến mãi");

        final Runnable[] loadPageRef = new Runnable[1];
        reloadPageRef[0] = () -> { currentPage[0] = 1; loadPageRef[0].run(); };
        loadPageRef[0] = () -> {
            String q = search.getText() == null ? "" : search.getText().trim();
            String typeVal = typeFilter.getValue();
            String discType = null;
            if ("Phần trăm (%)".equals(typeVal)) {
                discType = "PHAN_TRAM";
            } else if ("Số tiền (VNĐ)".equals(typeVal)) {
                discType = "SO_TIEN";
            }

            String stVal = statusFilter.getValue();
            Boolean active = null;
            String statusParam = null;
            if ("Đang áp dụng".equals(stVal)) {
                statusParam = "DANG_AP_DUNG";
            } else if ("Đã hết hạn".equals(stVal)) {
                statusParam = "DA_HET_HAN";
            } else if ("Sắp diễn ra".equals(stVal)) {
                statusParam = "SAP_DIEN_RA";
            } else if ("Tạm ngưng".equals(stVal)) {
                statusParam = "TAM_NGUNG";
            }

            final String fDiscType = discType;
            final Boolean fActive = active;
            final String fStatus = statusParam;

            String sDir = "STT giảm dần".equals(sortOrder.getValue()) ? "desc" : "asc";
            Util.runAsync(() -> ApiService.promotionsPage(currentPage[0], currentPageSize[0], q, fDiscType, fActive, fStatus, sDir), page -> {
                int totalPages = Math.max(1, page.totalPages);
                long totalElements = page.totalElements;
                currentPage[0] = Math.max(1, page.pageNo);
                pagedData.setAll(page.getContent() != null ? page.getContent() : List.of());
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

        // Bắt buộc ấn nút Tìm kiếm hoặc Enter mới truy vấn xuống backend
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

        TableColumn<Promotion, String> idCol = new TableColumn<>();
        idCol.setMinWidth(68);
        idCol.setPrefWidth(74);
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
            if (reloadPageRef[0] != null) reloadPageRef[0].run();
        });

        TableColumn<Promotion, String> codeCol = new TableColumn<>("Mã voucher");
        codeCol.setMinWidth(185);
        codeCol.setPrefWidth(200);
        codeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().code != null ? d.getValue().code : "—"));
        codeCol.setStyle("-fx-font-weight: 800; -fx-text-fill: #F59E0B; -fx-font-size: 13.5px;");

        TableColumn<Promotion, String> nameCol = new TableColumn<>("Tên chương trình");
        nameCol.setMinWidth(220);
        nameCol.setPrefWidth(240);
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().name));
        nameCol.setStyle("-fx-font-weight: 800; -fx-font-size: 13.5px;");

        TableColumn<Promotion, String> typeCol = new TableColumn<>("Hình thức");
        typeCol.setMinWidth(120);
        typeCol.setPrefWidth(130);
        typeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().discountTypeDisplay()));
        typeCol.setStyle("-fx-font-weight: 600; -fx-text-fill: #CBD5E1;");

        TableColumn<Promotion, String> valCol = new TableColumn<>("Mức giảm");
        valCol.setMinWidth(120);
        valCol.setPrefWidth(130);
        valCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().discountValueDisplay()));
        valCol.setStyle("-fx-font-weight: 800; -fx-text-fill: #10B981; -fx-font-size: 13.5px;");

        TableColumn<Promotion, String> startCol = new TableColumn<>("Ngày bắt đầu");
        startCol.setMinWidth(125);
        startCol.setPrefWidth(135);
        startCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().startDate != null ? d.getValue().startDate.format(DATE_FMT) : "—"));
        startCol.setStyle("-fx-font-size: 13.5px;");

        TableColumn<Promotion, String> endCol = new TableColumn<>("Ngày kết thúc");
        endCol.setMinWidth(125);
        endCol.setPrefWidth(135);
        endCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().endDate != null ? d.getValue().endDate.format(DATE_FMT) : "—"));
        endCol.setStyle("-fx-font-size: 13.5px;");

        TableColumn<Promotion, String> statusCol = new TableColumn<>("Trạng thái");
        statusCol.setMinWidth(158);
        statusCol.setPrefWidth(168);
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().statusDisplay()));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    Promotion p = getTableView().getItems().get(getIndex());
                    Label badge = new Label(item);
                    badge.getStyleClass().addAll("badge", p.badgeClass());
                    badge.setMinWidth(Region.USE_PREF_SIZE);
                    badge.setStyle("-fx-font-size: 12px; -fx-font-weight: 800; -fx-padding: 4 12;");
                    setGraphic(badge);
                    setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                    setAlignment(Pos.CENTER_LEFT);
                }
            }
        });

        TableColumn<Promotion, Void> actionCol = new TableColumn<>("Thao tác");
        actionCol.setMinWidth(180);
        actionCol.setPrefWidth(190);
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
                    Promotion p = getTableView().getItems().get(getIndex());
                    openPromotionDialog(p, reload);
                });

                delBtn.setOnAction(e -> {
                    Promotion p = getTableView().getItems().get(getIndex());
                    Util.confirmDelete(
                            "Xác nhận xóa khuyến mãi",
                            "Xác nhận xóa khuyến mãi \"" + p.name + "\" (" + p.code + ")?",
                            "Bạn có chắc chắn muốn xóa khuyến mãi \"" + p.name + "\" (" + p.code + ") không?\nHành động này sẽ ngưng áp dụng chương trình khuyến mãi.",
                            () -> Util.runAsyncVoid(() -> ApiService.deletePromotion(p.id), reload)
                    );
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        table.getColumns().addAll(idCol, codeCol, nameCol, typeCol, valCol, startCol, endCol, statusCol, actionCol);

        // Reload logic
        reload.run();

        refreshBtn.setOnAction(e -> {
            search.clear();
            typeFilter.setValue("Tất cả hình thức");
            statusFilter.setValue("Tất cả trạng thái");
            doSearch.run();
        });

        addBtn.setOnAction(e -> openPromotionDialog(null, reload));

        card.getChildren().addAll(headerRow, toolbar, table, paginationBar);
        root.setCenter(card);
        return root;
    }

    private static void openPromotionDialog(Promotion existing, Runnable reload) {
        boolean isEdit = existing != null;
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Cập nhật chương trình khuyến mãi" : "Thêm mới chương trình khuyến mãi");
        dialog.getDialogPane().getStylesheets().add(
                PromotionsView.class.getResource("/com/lotusstay/javafx/theme.css").toExternalForm());
        dialog.getDialogPane().setStyle("-fx-background-color: #0A0D14;");

        HBox banner = Util.createDialogTopBanner(
                isEdit ? "Cập nhật chương trình khuyến mãi" : "Thêm mới chương trình khuyến mãi",
                "Danh mục Khuyến mãi",
                "#F59E0B");

        TextField code = new TextField(isEdit ? existing.code : "");
        code.setPromptText("Mã voucher áp dụng (VD: SUMMER2026, VIP15)");
        code.setStyle("-fx-font-weight: 800; -fx-text-fill: #FBBF24;");

        TextField name = new TextField(isEdit ? existing.name : "");
        name.setPromptText("Tên chương trình khuyến mãi (VD: Chào hè rực rỡ)");

        VBox infoCard = Util.createSectionCard("1. THÔNG TIN VOUCHER & CHƯƠNG TRÌNH", "#F59E0B");
        infoCard.getChildren().addAll(
                labeledBox("Mã voucher (*)", code),
                labeledBox("Tên chương trình khuyến mãi (*)", name));

        ComboBox<String> discountTypeBox = new ComboBox<>();
        discountTypeBox.getItems().addAll("Phần trăm (%)", "Số tiền (VNĐ)");
        discountTypeBox.setValue(isEdit && "SO_TIEN".equalsIgnoreCase(existing.discountType) ? "Số tiền (VNĐ)" : "Phần trăm (%)");
        discountTypeBox.setMaxWidth(Double.MAX_VALUE);

        TextField discountValue = new TextField(isEdit && existing.discountValue != null ? existing.discountValue.stripTrailingZeros().toPlainString() : "10");
        discountValue.setPromptText("VD: 10 (%) hoặc 100000 (VNĐ)");
        discountValue.setStyle("-fx-font-weight: 800; -fx-text-fill: #34D399;");

        DatePicker startDate = new DatePicker(isEdit && existing.startDate != null ? existing.startDate : LocalDate.now());
        DatePicker endDate = new DatePicker(isEdit && existing.endDate != null ? existing.endDate : LocalDate.now().plusMonths(1));
        Util.applyVnDateFormat(startDate, endDate);
        startDate.setMaxWidth(Double.MAX_VALUE);
        endDate.setMaxWidth(Double.MAX_VALUE);

        CheckBox activeCb = new CheckBox("Kích hoạt áp dụng ngay");
        activeCb.setSelected(!isEdit || (existing.active != null && existing.active));
        activeCb.setStyle("-fx-text-fill: #F1F5F9; -fx-font-weight: 700;");

        Label promoPreviewLbl = new Label();
        promoPreviewLbl.setWrapText(true);
        promoPreviewLbl.setStyle("-fx-text-fill: #34D399; -fx-font-size: 12.5px; -fx-font-weight: 700;");
        Runnable updatePreview = () -> {
            String raw = discountValue.getText() != null ? discountValue.getText().trim().replaceAll("[^0-9.]", "") : "";
            String amtText = "—";
            try {
                if (!raw.isEmpty()) {
                    BigDecimal bd = new BigDecimal(raw);
                    amtText = "Số tiền (VNĐ)".equals(discountTypeBox.getValue())
                            ? Util.money(bd)
                            : bd.stripTrailingZeros().toPlainString() + "%";
                }
            } catch (Exception ignored) {}
            String d1 = startDate.getValue() != null ? startDate.getValue().format(DATE_FMT) : "—";
            String d2 = endDate.getValue() != null ? endDate.getValue().format(DATE_FMT) : "—";
            promoPreviewLbl.setText("Ưu đãi: Giảm " + amtText + " · Hiệu lực: " + d1 + " → " + d2);
        };
        discountValue.textProperty().addListener((o, ov, nv) -> updatePreview.run());
        discountTypeBox.setOnAction(e -> updatePreview.run());
        startDate.setOnAction(e -> updatePreview.run());
        endDate.setOnAction(e -> updatePreview.run());
        updatePreview.run();

        VBox ruleCard = Util.createSectionCard("2. MỨC GIẢM & THỜI GIAN ÁP DỤNG", "#38BDF8");
        ruleCard.getChildren().addAll(
                new HBox(12,
                        wrapFlex(labeledBox("Hình thức giảm (*)", discountTypeBox)),
                        wrapFlex(labeledBox("Mức giảm (*)", discountValue))
                ),
                new HBox(12,
                        wrapFlex(labeledBox("Ngày bắt đầu (*)", startDate)),
                        wrapFlex(labeledBox("Ngày kết thúc (*)", endDate))
                ),
                promoPreviewLbl,
                activeCb);

        VBox form = new VBox(12, banner, infoCard, ruleCard);
        form.setPadding(new Insets(16, 20, 14, 20));
        form.setPrefWidth(520);

        Util.setScrollableContent(dialog, form, 540);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);
        Util.styleDialogButtons(dialog, isEdit ? "Lưu thay đổi" : "Thêm khuyến mãi", "Hủy bỏ");

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        if (okBtn != null) {
            okBtn.addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
                String codeVal = code.getText().trim().toUpperCase();
                if (codeVal.isBlank()) {
                    Util.error("Mã voucher không được để trống.");
                    ev.consume();
                    return;
                }
                String nameVal = name.getText().trim();
                if (nameVal.isBlank()) {
                    Util.error("Tên chương trình khuyến mãi không được để trống.");
                    ev.consume();
                    return;
                }
                BigDecimal val;
                try {
                    val = new BigDecimal(discountValue.getText().trim().replaceAll("[^0-9.]", ""));
                    if (val.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException();
                } catch (Exception ex) {
                    Util.error("Mức giảm phải là số dương hợp lệ.");
                    ev.consume();
                    return;
                }
                String typeVal = "Số tiền (VNĐ)".equals(discountTypeBox.getValue()) ? "SO_TIEN" : "PHAN_TRAM";
                if ("PHAN_TRAM".equals(typeVal) && val.compareTo(BigDecimal.valueOf(100)) > 0) {
                    Util.error("Giảm theo phần trăm không được vượt quá 100%.");
                    ev.consume();
                    return;
                }
                LocalDate startVal = startDate.getValue();
                LocalDate endVal = endDate.getValue();
                if (startVal == null || endVal == null) {
                    Util.error("Vui lòng chọn ngày bắt đầu và kết thúc.");
                    ev.consume();
                    return;
                }
                if (endVal.isBefore(startVal)) {
                    Util.error("Ngày kết thúc không được trước ngày bắt đầu.");
                    ev.consume();
                }
            });
        }

        dialog.setResultConverter(bt -> {
            if (bt == ButtonType.OK) {
                String codeVal = code.getText().trim().toUpperCase();
                String nameVal = name.getText().trim();
                BigDecimal val = new BigDecimal(discountValue.getText().trim().replaceAll("[^0-9.]", ""));
                String typeVal = "Số tiền (VNĐ)".equals(discountTypeBox.getValue()) ? "SO_TIEN" : "PHAN_TRAM";
                LocalDate startVal = startDate.getValue();
                LocalDate endVal = endDate.getValue();
                boolean act = activeCb.isSelected();

                if (isEdit) {
                    Util.runAsync(() -> ApiService.updatePromotion(existing.id, codeVal, nameVal, typeVal, val, startVal, endVal, act),
                            p -> reload.run());
                } else {
                    Util.runAsync(() -> ApiService.createPromotion(codeVal, nameVal, typeVal, val, startVal, endVal, act),
                            p -> reload.run());
                }
            }
            return null;
        });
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

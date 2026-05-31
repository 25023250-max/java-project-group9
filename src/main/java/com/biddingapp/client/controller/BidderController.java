package com.biddingapp.client.controller;

import com.biddingapp.client.helper.ModernUI;

import com.biddingapp.client.view.Launcher;

import com.biddingapp.model.Auction;
import com.biddingapp.model.Bid;
import com.biddingapp.model.Category;
import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.Notification;
import com.biddingapp.model.Order;
import com.biddingapp.model.User;
import com.biddingapp.model.Wallet;
import com.biddingapp.model.WalletTransaction;
import com.biddingapp.service.AuctionService;
import com.biddingapp.client.state.ClientStateStore;
import com.biddingapp.service.DomainMapper;
import com.biddingapp.service.NotificationService;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public class BidderController {
    @FXML private BorderPane root;

    private final ClientStateStore store = ClientStateStore.getInstance();
    private final AuctionService auctionService = new AuctionService();
    private final NotificationService notificationService = new NotificationService();

    private final Button btnDashboard = new Button("Tổng quan");
    private final Button btnMarket = new Button("Sàn đấu giá");
    private final Button btnBidHistory = new Button("Lịch sử bid");
    private final Button btnWins = new Button("Sản phẩm của bạn");
    private final Button btnWallet = new Button("Ví tiền");
    private final Button btnNotifications = new Button("Thông báo");

    private TableView<Auction> marketTable;
    private TableView<Bid> bidHistoryTable;
    private TableView<Order> winsTable;
    private TableView<WalletTransaction> walletTable;
    private VBox detailPanel;
    private ScrollPane marketScroll;
    private ScrollPane detailScroll;
    private TilePane marketGrid;
    private TilePane ownedProductsGrid;
    private VBox ownedProductDetail;
    private String selectedAuctionId;
    private String renderedDetailAuctionId;
    private String selectedOrderId;
    private TextField txtBidAmount;
    private TextField txtAutoBidAmount;
    private TextField txtSearch;
    private ComboBox<String> cbCategoryFilter;
    private ComboBox<String> cbStatusFilter;
    private ComboBox<String> cbSort;
    private Timeline timer;
    private boolean dashboardVisible;
    private boolean walletVisible;
    private final Set<String> endingSoonNotified = new HashSet<>();
    private final Set<String> finishedAuctionNotified = new HashSet<>();

    @FXML
    public void initialize() {
        root.setLeft(ModernUI.sidebar("AUCTION PRO BIDDER", displayName("bidder"), "Người mua",
                btnDashboard, btnMarket, btnBidHistory, btnWins, btnWallet, btnNotifications));

        btnDashboard.setOnAction(event -> showDashboard());
        btnMarket.setOnAction(event -> showMarket());
        btnBidHistory.setOnAction(event -> showBidHistory());
        btnWins.setOnAction(event -> showWins());
        btnWallet.setOnAction(event -> showWallet());
        btnNotifications.setOnAction(event -> showNotificationsModern());

        if (Launcher.socketClient != null) {
            Launcher.socketClient.setController(this);
        }

        showDashboard();
        timer = new Timeline(new KeyFrame(Duration.seconds(1), event -> refreshRealtimeTick()));
        timer.setCycleCount(Timeline.INDEFINITE);
        timer.play();
    }

    private void showDashboard() {
        walletVisible = false;
        resetTransientViews();
        dashboardVisible = true;
        ModernUI.setActive(btnDashboard, btnDashboard, btnMarket, btnBidHistory, btnWins, btnWallet, btnNotifications);
        auctionService.refreshAuctionStatuses();

        Wallet wallet = wallet();
        long joining = bidderAuctions().stream().filter(a -> a.getStatus() == DomainEnums.AuctionStatus.ACTIVE).count();
        long leading = bidderAuctions().stream()
                .filter(a -> currentUserId().equals(a.getLeadingBidderId()) && a.getStatus() == DomainEnums.AuctionStatus.ACTIVE)
                .count();
        long won = bidderOrders().size();
        long spent = wallet.getTotalSpent();
        long watching = store.auctions().stream().filter(a -> a.getStatus() == DomainEnums.AuctionStatus.ACTIVE).count();

        HBox stats1 = new HBox(14,
                ModernUI.statCard("B", "Số dư khả dụng", ModernUI.money(wallet.getBalance()), "Sẵn sàng bid", "tone-green"),
                ModernUI.statCard("H", "Đang tạm giữ", ModernUI.money(wallet.getFrozenBalance()), "Chờ phiên/đơn hàng", "tone-amber"),
                ModernUI.statCard("A", "Đang tham gia", String.valueOf(joining), "Phiên có bid của bạn", "tone-blue"),
                ModernUI.statCard("L", "Đang dẫn đầu", String.valueOf(leading), "Có khả năng thắng", "tone-cyan"));
        HBox stats2 = new HBox(14,
                ModernUI.statCard("W", "Đã thắng", String.valueOf(won), "Sản phẩm cần xử lý", "tone-purple"),
                ModernUI.statCard("S", "Tổng đã chi", ModernUI.money(spent), "Lịch sử thanh toán", "tone-red"),
                ModernUI.statCard("F", "Đang theo dõi", String.valueOf(watching), "Tất cả phiên active", "tone-blue"));

        TableView<Auction> endingSoon = auctionTable("Chưa có phiên sắp kết thúc", "Các phiên hot sẽ hiển thị tại đây.");
        if (stats1.getChildren().size() > 1) {
            stats1.getChildren().remove(1);
        }
        endingSoon.setItems(FXCollections.observableArrayList(store.auctions().stream()
                .filter(a -> a.getStatus() == DomainEnums.AuctionStatus.ACTIVE)
                .sorted(Comparator.comparing((Auction auction) -> timeOrMin(auction.getEndTime())))
                .limit(6)
                .toList()));

        TableView<Auction> hot = auctionTable("Chưa có sản phẩm hot", "Sản phẩm nhiều bid sẽ hiển thị tại đây.");
        hot.setItems(FXCollections.observableArrayList(store.auctions().stream()
                .filter(a -> a.getStatus() == DomainEnums.AuctionStatus.ACTIVE)
                .sorted(Comparator.comparingLong((Auction a) -> store.bidCount(a.getId())).reversed())
                .limit(6)
                .toList()));

        HBox tables = new HBox(14, ModernUI.section("Phiên sắp kết thúc", endingSoon),
                ModernUI.section("Sản phẩm đang hot", hot));
        HBox.setHgrow(tables.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(tables.getChildren().get(1), Priority.ALWAYS);

        LineChart<String, Number> priceChart = new LineChart<>(ModernUI.categoryAxis(), ModernUI.numberAxis());
        priceChart.setLegendVisible(true);
        priceChart.setAnimated(false);
        priceChart.setPrefHeight(260);
        priceChart.getData().add(priceByAuctionSeries(store.auctions()));

        BarChart<String, Number> bidChart = new BarChart<>(ModernUI.categoryAxis(), ModernUI.numberAxis());
        bidChart.setLegendVisible(true);
        bidChart.setAnimated(false);
        bidChart.setPrefHeight(260);
        bidChart.getData().add(bidsByAuctionSeries(store.auctions()));

        HBox charts = new HBox(14, ModernUI.section("Giá hiện tại theo phiên", priceChart),
                ModernUI.section("Lượt bid theo phiên", bidChart));
        HBox.setHgrow(charts.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(charts.getChildren().get(1), Priority.ALWAYS);

        VBox content = new VBox(16, stats1, stats2, charts, tables);
        root.setCenter(wrap(ModernUI.page("Tổng quan người mua", "Tổng quan ví tiền, bid và sản phẩm đang theo dõi.", content)));
    }

    private void showMarket() {
        dashboardVisible = false;
        walletVisible = false;
        bidHistoryTable = null;
        winsTable = null;
        walletTable = null;
        ownedProductsGrid = null;
        ModernUI.setActive(btnMarket, btnDashboard, btnMarket, btnBidHistory, btnWins, btnWallet, btnNotifications);

        txtSearch = new TextField();
        txtSearch.setPromptText("Tìm sản phẩm, seller...");
        cbCategoryFilter = new ComboBox<>();
        cbCategoryFilter.getItems().add("Tất cả danh mục");
        cbCategoryFilter.getItems().addAll(store.categories().stream().map(Category::getName).toList());
        cbCategoryFilter.getSelectionModel().selectFirst();
        cbStatusFilter = new ComboBox<>(FXCollections.observableArrayList("Tất cả trạng thái", "ACTIVE", "APPROVED", "AWAITING_PAYMENT", "ENDED"));
        cbStatusFilter.getSelectionModel().selectFirst();
        cbSort = new ComboBox<>(FXCollections.observableArrayList("Mới nhất", "Gần kết thúc", "Nhiều bid nhất", "Giá cao", "Giá thấp"));
        cbSort.getSelectionModel().selectFirst();
        Button refresh = ModernUI.secondaryButton("Tải lại");
        refresh.setOnAction(event -> refreshMarket());

        HBox filters = new HBox(10, txtSearch, cbCategoryFilter, cbStatusFilter, cbSort, refresh);
        filters.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(txtSearch, Priority.ALWAYS);
        txtSearch.textProperty().addListener((obs, oldValue, newValue) -> refreshMarket());
        cbCategoryFilter.setOnAction(event -> refreshMarket());
        cbStatusFilter.setOnAction(event -> refreshMarket());
        cbSort.setOnAction(event -> refreshMarket());

        marketTable = null;
        marketGrid = new TilePane();
        marketGrid.getStyleClass().add("auction-grid");
        marketGrid.setHgap(18);
        marketGrid.setVgap(18);
        marketGrid.setPrefColumns(3);
        marketGrid.setTileAlignment(Pos.TOP_LEFT);

        marketScroll = ModernUI.scroll(marketGrid);
        marketScroll.setFitToHeight(true);

        detailPanel = new VBox(12);
        detailPanel.getStyleClass().add("card");
        detailPanel.setMinWidth(460);
        detailPanel.setPrefWidth(500);
        detailPanel.setMaxWidth(560);
        detailScroll = ModernUI.scroll(detailPanel);
        detailScroll.setFitToHeight(false);
        detailScroll.setMinWidth(480);
        detailScroll.setPrefWidth(520);
        detailScroll.setMaxWidth(580);
        updateAuctionDetail(null);

        VBox marketArea = new VBox(12, filters, marketScroll);
        marketArea.setMinWidth(520);
        VBox.setVgrow(marketScroll, Priority.ALWAYS);
        HBox layout = new HBox(14, marketArea, detailScroll);
        HBox.setHgrow(layout.getChildren().get(0), Priority.ALWAYS);
        refreshMarket();
        root.setCenter(wrap(ModernUI.page("Sàn đấu giá", "Tìm kiếm, theo dõi và đặt giá sản phẩm đang hoạt động.", layout)));
    }

    private void showBidHistory() {
        dashboardVisible = false;
        walletVisible = false;
        marketGrid = null;
        marketTable = null;
        winsTable = null;
        ownedProductsGrid = null;
        walletTable = null;
        ModernUI.setActive(btnBidHistory, btnDashboard, btnMarket, btnBidHistory, btnWins, btnWallet, btnNotifications);
        bidHistoryTable = new TableView<>();
        ModernUI.setupTable(bidHistoryTable, "Chưa có lịch sử bid", "Bid thành công sẽ được ghi lại tại đây.");
        bidHistoryTable.getColumns().addAll(
                ModernUI.column("Sản phẩm", 240, b -> productName(auction(b.getAuctionId()))),
                ModernUI.column("Giá đã bid", 140, b -> ModernUI.money(b.getAmount())),
                ModernUI.column("Thời gian", 130, b -> ModernUI.dateTime(b.getCreatedAt())),
                ModernUI.column("Người dẫn đầu", 150, b -> leaderName(auction(b.getAuctionId()))),
                ModernUI.badgeColumn("Trạng thái", 150, this::bidStatus),
                ModernUI.column("Giá hiện tại", 140, b -> {
                    Auction auction = auction(b.getAuctionId());
                    return auction == null ? "--" : ModernUI.money(auction.getCurrentPrice());
                }),
                ModernUI.column("Còn lại", 120, b -> {
                    Auction auction = auction(b.getAuctionId());
                    return auction == null ? "--" : ModernUI.auctionTimeLeft(auction);
                }));
        Button reload = ModernUI.secondaryButton("Cập nhật");
        reload.setOnAction(event -> {
            requestServerReload();
            refreshBidHistory();
        });
        refreshBidHistory();
        VBox content = new VBox(14, bidHistoryStats(), new HBox(10, reload),
                ModernUI.section("Dòng lệnh đấu giá", bidHistoryTable));
        root.setCenter(wrap(ModernUI.page("Lịch sử bid", "Theo dõi các sản phẩm đã tham gia và trạng thái dẫn đầu.", content)));
    }

    private void showWins() {
        dashboardVisible = false;
        walletVisible = false;
        marketGrid = null;
        marketTable = null;
        bidHistoryTable = null;
        walletTable = null;
        ModernUI.setActive(btnWins, btnDashboard, btnMarket, btnBidHistory, btnWins, btnWallet, btnNotifications);
        winsTable = null;
        ownedProductsGrid = new TilePane();
        ownedProductsGrid.getStyleClass().add("auction-grid");
        ownedProductsGrid.setHgap(18);
        ownedProductsGrid.setVgap(18);
        ownedProductsGrid.setPrefColumns(3);
        ownedProductsGrid.setTileAlignment(Pos.TOP_LEFT);
        ScrollPane gridScroll = ModernUI.scroll(ownedProductsGrid);
        gridScroll.setFitToHeight(true);

        ownedProductDetail = new VBox(12);
        ownedProductDetail.getStyleClass().add("card");
        ownedProductDetail.setPrefWidth(380);
        updateWinDetail(null);
        refreshWins();

        HBox layout = new HBox(14, gridScroll, ownedProductDetail);
        HBox.setHgrow(layout.getChildren().get(0), Priority.ALWAYS);
        root.setCenter(wrap(ModernUI.page("Sản phẩm của bạn", "Các sản phẩm đã thắng, thanh toán và theo dõi giao dịch với người bán.", layout)));
    }

    private void showWallet() {
        dashboardVisible = false;
        walletVisible = true;
        marketGrid = null;
        marketTable = null;
        bidHistoryTable = null;
        winsTable = null;
        ownedProductsGrid = null;
        ModernUI.setActive(btnWallet, btnDashboard, btnMarket, btnBidHistory, btnWins, btnWallet, btnNotifications);
        Wallet wallet = wallet();
        HBox stats = new HBox(14,
                ModernUI.statCard("B", "Số dư khả dụng", ModernUI.money(wallet.getBalance()), "Có thể đặt bid", "tone-green"),
                ModernUI.statCard("H", "Đang tạm giữ", ModernUI.money(wallet.getFrozenBalance()), "Bid/đơn hàng", "tone-amber"),
                ModernUI.statCard("D", "Tổng đã nạp", ModernUI.money(wallet.getTotalDeposit()), "Lịch sử nạp", "tone-blue"),
                ModernUI.statCard("S", "Tổng đã chi", ModernUI.money(wallet.getTotalSpent()), "Đơn đã thanh toán", "tone-purple"));

        Button deposit = ModernUI.primaryButton("Nạp tiền");
        if (stats.getChildren().size() > 1) {
            stats.getChildren().remove(1);
        }
        deposit.setOnAction(event -> onDeposit());
        Button withdraw = ModernUI.secondaryButton("Rút tiền");
        withdraw.setOnAction(event -> onWithdraw());
        HBox actions = new HBox(10, deposit, withdraw);

        walletTable = new TableView<>();
        ModernUI.setupTable(walletTable, "Chưa có giao dịch ví", "Nạp tiền, rút tiền, bid và thanh toán sẽ tạo lịch sử.");
        walletTable.getColumns().addAll(
                ModernUI.column("Loại", 180, tx -> ModernUI.walletTypeText(tx.getType())),
                ModernUI.column("Số tiền", 170, tx -> ModernUI.money(tx.getAmount())),
                ModernUI.column("Mô tả", 420, WalletTransaction::getDescription),
                ModernUI.column("Thời gian", 160, tx -> ModernUI.dateTime(tx.getCreatedAt())));
        refreshWallet();

        VBox content = new VBox(16, stats, actions, ModernUI.section("Lịch sử giao dịch ví", walletTable));
        root.setCenter(wrap(ModernUI.page("Ví tiền", "Quản lý số dư hiện tại, nạp/rút và lịch sử giao dịch.", content)));
    }

    private void showNotifications() {
        dashboardVisible = false;
        walletVisible = false;
        resetTransientViews();
        ModernUI.setActive(btnNotifications, btnDashboard, btnMarket, btnBidHistory, btnWins, btnWallet, btnNotifications);
        ListView<String> list = new ListView<>();
        list.getItems().setAll(notificationService.forUser(currentUserId()).stream()
                .map(n -> ModernUI.dateTime(n.getCreatedAt()) + " - " + n.getTitle() + ": " + n.getContent())
                .toList());
        root.setCenter(wrap(ModernUI.page("Thông báo", "Bid thành công, bị vượt giá, thắng/thua phiên và giao hàng.",
                ModernUI.section("Hộp thư người mua", list))));
    }

    private void showNotificationsModern() {
        dashboardVisible = false;
        walletVisible = false;
        resetTransientViews();
        ModernUI.setActive(btnNotifications, btnDashboard, btnMarket, btnBidHistory, btnWins, btnWallet, btnNotifications);
        List<Notification> notifications = notificationService.forUser(currentUserId());
        VBox cards = new VBox(10);
        if (notifications.isEmpty()) {
            cards.getChildren().add(notificationCard("SYSTEM", "Chua co thong bao",
                    "Cac cap nhat dau gia se xuat hien tai day.", "Cap nhat he thong"));
        } else {
            notifications.forEach(notification -> cards.getChildren().add(notificationCard(notification)));
        }
        HBox summary = new HBox(14,
                ModernUI.statCard("S", "Thanh cong", String.valueOf(countNotifications(notifications, DomainEnums.NotificationType.AUCTION)), "Thang dau gia / giao dich", "tone-green"),
                ModernUI.statCard("W", "Canh bao", String.valueOf(countNotifications(notifications, DomainEnums.NotificationType.BID)), "Bi vuot gia / sap ket thuc", "tone-amber"),
                ModernUI.statCard("U", "He thong", String.valueOf(countNotifications(notifications, DomainEnums.NotificationType.SYSTEM)), "San pham, don hang", "tone-blue"));
        root.setCenter(wrap(ModernUI.page("Thong bao", "Phan loai theo thanh cong, canh bao va cap nhat he thong.",
                new VBox(14, summary, ModernUI.section("Hop thu realtime", cards)))));
    }

    private long countNotifications(List<Notification> notifications, DomainEnums.NotificationType type) {
        return notifications.stream().filter(notification -> notification.getType() == type).count();
    }

    private VBox notificationCard(Notification notification) {
        String category = switch (notification.getType()) {
            case BID -> "Canh bao";
            case AUCTION, PAYMENT, SHIPPING -> "Thanh cong";
            default -> "Cap nhat he thong";
        };
        return notificationCard(notification.getType().name(), notification.getTitle(), notification.getContent(),
                category + " - " + ModernUI.dateTime(notification.getCreatedAt()));
    }

    private VBox notificationCard(String icon, String title, String content, String category) {
        VBox card = new VBox(6);
        card.getStyleClass().add("auction-card");
        Label header = new Label(icon + "  " + category);
        header.getStyleClass().add("muted");
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("auction-card-title");
        titleLabel.setWrapText(true);
        Label contentLabel = new Label(content);
        contentLabel.setWrapText(true);
        card.getChildren().addAll(header, titleLabel, contentLabel);
        return card;
    }

    private TableView<Auction> auctionTable(String emptyTitle, String emptyDescription) {
        TableView<Auction> table = new TableView<>();
        ModernUI.setupTable(table, emptyTitle, emptyDescription);
        table.getColumns().addAll(
                ModernUI.column("Sản phẩm", 240, this::productName),
                ModernUI.column("Người bán", 150, a -> {
                    com.biddingapp.model.Product product = product(a);
                    return product == null ? "--" : userName(product.getSellerId());
                }),
                ModernUI.column("Giá hiện tại", 140, a -> ModernUI.money(a.getCurrentPrice())),
                ModernUI.column("Dẫn đầu", 150, this::leaderName),
                ModernUI.column("Còn lại", 120, ModernUI::auctionTimeLeft),
                ModernUI.column("Bid", 70, a -> String.valueOf(store.bidCount(a.getId()))),
                ModernUI.badgeColumn("Trạng thái", 145, a -> ModernUI.statusText(a.getStatus())));
        return table;
    }

    private void updateAuctionDetail(Auction auction) {
        boolean sameAuction = auction != null && Objects.equals(auction.getId(), renderedDetailAuctionId);
        double detailPosition = sameAuction && detailScroll != null ? detailScroll.getVvalue() : 0;
        detailPanel.getChildren().clear();
        Label title = new Label("Chi tiết sản phẩm");
        title.getStyleClass().add("section-title");
        if (auction == null) {
            renderedDetailAuctionId = null;
            detailPanel.getChildren().addAll(title, ModernUI.imageBox("Chọn"), new Label("Chọn một sản phẩm để xem chi tiết và đặt giá."));
            restoreDetailScroll(0);
            return;
        }
        renderedDetailAuctionId = auction.getId();
        com.biddingapp.model.Product product = product(auction);
        if (product == null) {
            detailPanel.getChildren().addAll(title, ModernUI.imageBox("Không còn dữ liệu"),
                    new Label("Sản phẩm này đã bị xóa hoặc chưa đồng bộ đầy đủ."));
            restoreDetailScroll(0);
            return;
        }
        ListView<String> bidHistory = new ListView<>();
        bidHistory.getItems().setAll(store.bids().stream()
                .filter(b -> Objects.equals(b.getAuctionId(), auction.getId()))
                .sorted(Comparator.comparing((Bid bid) -> timeOrMin(bid.getCreatedAt())).reversed())
                .limit(5)
                .map(b -> userName(b.getBidderId()) + " - " + ModernUI.money(b.getAmount()) + " - " + ModernUI.dateTime(b.getCreatedAt()))
                .toList());
        compactBidHistoryList(bidHistory);

        // --- Manual bid ---
        txtBidAmount = new TextField();
        txtBidAmount.setPromptText("Tối thiểu " + ModernUI.money(auction.getCurrentPrice() + auction.getMinStep()));
        txtBidAmount.setEditable(true);
        txtBidAmount.setDisable(false);
        txtBidAmount.setFocusTraversable(true);
        Button bid = ModernUI.primaryButton("Gửi giá bid");
        bid.setDisable(auction.getStatus() != DomainEnums.AuctionStatus.ACTIVE);
        bid.setOnAction(event -> placeBid(auction));
        HBox bidActions = new HBox(10, txtBidAmount, bid);
        HBox.setHgrow(txtBidAmount, Priority.ALWAYS);

        // --- Auto-bid (nổi bật, dễ tìm) ---
        txtAutoBidAmount = new TextField();
        txtAutoBidAmount.setPromptText("Nhập giá tối đa cho auto-bid...");
        txtAutoBidAmount.setFocusTraversable(true);
        txtAutoBidAmount.setStyle("-fx-font-size: 13px;");
        Button autoBid = ModernUI.primaryButton("⚡ Bật Auto-Bid");
        autoBid.setDisable(auction.getStatus() != DomainEnums.AuctionStatus.ACTIVE);
        autoBid.setOnAction(event -> enableAutoBid(auction));
        HBox autoBidRow = new HBox(10, txtAutoBidAmount, autoBid);
        HBox.setHgrow(txtAutoBidAmount, Priority.ALWAYS);
        autoBidRow.setAlignment(Pos.CENTER_LEFT);

        Label autoBidTitle = new Label("⚡ Auto-Bid (Tự động trả giá)");
        autoBidTitle.getStyleClass().add("section-title");
        autoBidTitle.setStyle("-fx-text-fill: #f59e0b; -fx-font-size: 13px; -fx-font-weight: bold;");
        Label autoBidHint = new Label("Hệ thống sẽ tự động bid thay bạn đến mức giá tối đa này.");
        autoBidHint.getStyleClass().add("muted");
        autoBidHint.setWrapText(true);
        VBox autoBidCard = new VBox(8, autoBidTitle, autoBidHint, autoBidRow);
        autoBidCard.setStyle("-fx-background-color: #1e1a14; -fx-border-color: #f59e0b; -fx-border-width: 1px; " +
                "-fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 12px;");

        // --- Buy Now ---
        Button buyNow = ModernUI.primaryButton("Mua ngay");
        boolean canBuyNow = product.getBuyNowPrice() != null && product.getBuyNowPrice() > 0
                && auction.getStatus() == DomainEnums.AuctionStatus.ACTIVE;
        buyNow.setDisable(!canBuyNow);
        buyNow.setOnAction(event -> buyNow(auction));
        Button follow = ModernUI.secondaryButton("Theo dõi sản phẩm");
        follow.setOnAction(event -> showInfo("Theo dõi", "Đã thêm " + product.getName() + " vào danh sách theo dõi."));

        // --- Thông tin sản phẩm ---
        Label chartLabel = new Label("Biểu đồ bid của sản phẩm");
        chartLabel.getStyleClass().add("section-title");
        detailPanel.getChildren().addAll(title, ModernUI.imageBox(product.getImage()),
                new Label(product.getName()),
                new Label("Mô tả: " + product.getDescription()),
                new Label("Loại domain: " + domainItemCategory(product, auction)),
                new Label("Tình trạng: " + product.getCondition()),
                new Label("Người bán: " + userName(product.getSellerId())
                        + " (" + domainUserRole(product.getSellerId()) + ")"),
                new Label("Giá khởi điểm: " + ModernUI.money(auction.getStartPrice())),
                new Label("Giá hiện tại: " + ModernUI.money(auction.getCurrentPrice())),
                new Label("Bước giá: " + ModernUI.money(auction.getMinStep())),
                new Label("Người dẫn đầu: " + leaderName(auction)),
                new Label("Còn lại: " + ModernUI.auctionTimeLeft(auction)),
                new Label("Tổng bid: " + store.bidCount(auction.getId())),
                chartLabel, bidTrendChart(auction));

        // --- Đặt giá thủ công ---
        Label bidSectionLabel = new Label("Đặt giá");
        bidSectionLabel.getStyleClass().add("section-title");
        detailPanel.getChildren().addAll(bidSectionLabel, bidActions);

        // --- Auto-bid nổi bật ---
        detailPanel.getChildren().add(autoBidCard);

        // --- Lịch sử bid ---
        Label historyLabel = new Label("Lịch sử bid gần nhất");
        historyLabel.getStyleClass().add("section-title");
        detailPanel.getChildren().addAll(historyLabel, bidHistory, follow);

        // --- Mua ngay (nếu có) ---
        if (product.getBuyNowPrice() != null && product.getBuyNowPrice() > 0) {
            Label buyNowLabel = new Label("Mua ngay: " + ModernUI.money(product.getBuyNowPrice()));
            detailPanel.getChildren().addAll(buyNowLabel, buyNow);
        }
        restoreDetailScroll(detailPosition);
    }

    private void updateWinDetail(Order order) {
        ownedProductDetail.getChildren().clear();
        Label title = new Label("Chi tiết chiến thắng");
        title.getStyleClass().add("section-title");
        if (order == null) {
            ownedProductDetail.getChildren().addAll(title, ModernUI.imageBox("Chưa có đơn"), new Label("Chưa có sản phẩm đã thắng hoặc thanh toán."));
            return;
        }
        Auction auction = store.auctionById(order.getAuctionId()).orElse(null);
        if (auction == null || product(auction) == null) {
            ownedProductDetail.getChildren().addAll(title, ModernUI.imageBox("Không còn dữ liệu"),
                    new Label("Sản phẩm này đã bị xóa hoặc chưa đồng bộ đầy đủ."));
            return;
        }
        User seller = store.userById(order.getSellerId()).orElse(null);
        User buyer = store.userById(order.getBuyerId()).orElse(null);
        Button pay = ModernUI.primaryButton("Thanh toán");
        pay.setDisable(order.getOrderStatus() != DomainEnums.OrderStatus.AWAITING_PAYMENT);
        pay.setOnAction(event -> {
            requestOrderAction(order, "PAY");
        });
        Button received = ModernUI.secondaryButton("Xác nhận đã nhận hàng");
        received.setDisable(order.getPaymentStatus() != DomainEnums.PaymentStatus.PAID);
        received.setOnAction(event -> {
            requestOrderAction(order, "RECEIVED");
        });
        Button cancelOrder = ModernUI.dangerButton("\uD83D\uDEAB Hủy đơn / Không tiếp tục mua");
        cancelOrder.setDisable(
                order.getOrderStatus() == DomainEnums.OrderStatus.COMPLETED
                        || order.getOrderStatus() == DomainEnums.OrderStatus.CANCELLED);
        cancelOrder.setOnAction(event -> {
            javafx.scene.control.Alert confirm = new javafx.scene.control.Alert(
                    javafx.scene.control.Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Xác nhận hủy đơn");
            confirm.setHeaderText("Bạn có chắc muốn hủy đơn hàng này?");
            confirm.setContentText(
                    "Sau khi hủy, sản phẩm sẽ không thể giao hàng và \n"
                    + "seller sẽ được thông báo. Hành động này không thể hoàn tác.");
            confirm.showAndWait().ifPresent(response -> {
                if (response == javafx.scene.control.ButtonType.OK) {
                    requestOrderAction(order, "CANCEL");
                }
            });
        });
        ownedProductDetail.getChildren().addAll(title,
                ModernUI.imageBox(imageToken(auction)),
                new Label("Sản phẩm: " + orderProductName(order)),
                new Label("Giá thắng: " + ModernUI.money(order.getFinalPrice())),
                new Label("Người bán: " + (seller == null ? "--" : seller.getFullName())),
                new Label("Email người bán: " + (seller == null ? "--" : seller.getEmail())),
                new Label("SĐT người bán: " + (seller == null ? "--" : seller.getPhone())),
                new Label("Địa chỉ người bán: " + (seller == null ? "--" : seller.getAddress())),
                new Label("Người mua: " + (buyer == null ? "--" : buyer.getFullName())),
                new Label("SĐT người mua: " + (buyer == null ? "--" : buyer.getPhone())),
                new Label("Thanh toán: " + ModernUI.statusText(order.getPaymentStatus())),
                new Label("Giao hàng: " + ModernUI.statusText(order.getShippingStatus())),
                new Label("Đơn hàng: " + ModernUI.statusText(order.getOrderStatus())),
                pay, received, cancelOrder);
    }

    private void placeBid(Auction auction) {
        try {
            long amount = Long.parseLong(txtBidAmount.getText().replaceAll("[^0-9]", ""));
            if (Launcher.socketClient == null || !Launcher.socketClient.isConnected()) {
                throw new IllegalStateException("Chua ket noi server dau gia.");
            }
            Launcher.socketClient.sendCommand("BID_REQUEST", "auctionId", auction.getId(), "amount", amount);
            txtBidAmount.clear();
            selectedAuctionId = auction.getId();
            showInfo("Da gui yeu cau", "May chu dang xu ly gia dat cho " + productName(auction) + ".");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void enableAutoBid(Auction auction) {
        try {
            String clean = txtAutoBidAmount.getText() == null ? "" : txtAutoBidAmount.getText().replaceAll("[^0-9]", "");
            if (clean.isBlank()) {
                throw new IllegalArgumentException("Nhap gia toi da cho auto-bid.");
            }
            long maxAmount = Long.parseLong(clean);
            long minimum = auction.getCurrentPrice() + auction.getMinStep();
            if (maxAmount < minimum) {
                throw new IllegalArgumentException("Auto-bid toi da phai tu " + ModernUI.money(minimum) + " tro len.");
            }
            if (Launcher.socketClient == null || !Launcher.socketClient.isConnected()) {
                throw new IllegalStateException("Chua ket noi server dau gia.");
            }
            Launcher.socketClient.sendCommand("AUTO_BID", "auctionId", auction.getId(), "maxAmount", maxAmount);
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void buyNow(Auction auction) {
        com.biddingapp.model.Product product = product(auction);
        if (product == null) {
            showError("San pham nay da bi xoa hoac chua dong bo du lieu.");
            return;
        }
        if (product.getBuyNowPrice() == null || product.getBuyNowPrice() <= 0) {
            showError("San pham nay chua co gia mua ngay.");
            return;
        }
        try {
            long amount = product.getBuyNowPrice();
            if (Launcher.socketClient == null || !Launcher.socketClient.isConnected()) {
                throw new IllegalStateException("Chua ket noi server dau gia.");
            }
            Launcher.socketClient.sendCommand("BID_REQUEST", "auctionId", auction.getId(), "amount", amount);
            selectedAuctionId = auction.getId();
            showInfo("Da gui yeu cau", "May chu dang xu ly mua ngay " + productName(auction) + ".");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void requestOrderAction(Order order, String action) {
        if (Launcher.socketClient == null || !Launcher.socketClient.isConnected()) {
            showError("Chua ket noi server dau gia.");
            return;
        }
        Launcher.socketClient.sendCommand("ORDER_ACTION", "orderId", order.getId(), "action", action);
        showInfo("Da gui yeu cau", "May chu dang xu ly don hang.");
    }

    private void refreshMarket() {
        if (marketGrid == null) {
            return;
        }
        auctionService.refreshAuctionStatuses();
        String query = txtSearch == null ? "" : txtSearch.getText().toLowerCase(Locale.ROOT).trim();
        String category = cbCategoryFilter == null ? "Tất cả danh mục" : cbCategoryFilter.getValue();
        String status = cbStatusFilter == null ? "Tất cả trạng thái" : cbStatusFilter.getValue();
        String sort = cbSort == null ? "Mới nhất" : cbSort.getValue();

        List<Auction> items = store.auctions().stream()
                .filter(a -> a.getStatus() == DomainEnums.AuctionStatus.ACTIVE || a.getStatus() == DomainEnums.AuctionStatus.APPROVED)
                .filter(a -> {
                    com.biddingapp.model.Product product = product(a);
                    if (product == null) {
                        return false;
                    }
                    return query.isBlank()
                            || product.getName().toLowerCase(Locale.ROOT).contains(query)
                            || userName(product.getSellerId()).toLowerCase(Locale.ROOT).contains(query);
                })
                .filter(a -> category == null || category.equals("Tất cả danh mục") || categoryName(product(a)).equals(category))
                .filter(a -> status == null || status.equals("Tất cả trạng thái") || a.getStatus().name().equals(status))
                .sorted(comparator(sort))
                .toList();

        Auction selected = selectedAuctionId == null ? null : items.stream()
                .filter(a -> Objects.equals(a.getId(), selectedAuctionId))
                .findFirst()
                .orElse(null);
        if (selected == null) {
            selectedAuctionId = null;
        }
        double marketPosition = marketScroll == null ? 0 : marketScroll.getVvalue();
        renderMarketCards(items);
        restoreMarketScroll(marketPosition);
        boolean bidFocused = txtBidAmount != null && txtBidAmount.isFocused();
        boolean autoBidFocused = txtAutoBidAmount != null && txtAutoBidAmount.isFocused();
        if (selected == null || (!bidFocused && !autoBidFocused)) {
            updateAuctionDetail(selected);
        }
    }

    private void renderMarketCards(List<Auction> auctions) {
        marketGrid.getChildren().clear();
        if (auctions.isEmpty()) {
            VBox empty = new VBox(8);
            empty.getStyleClass().add("empty-state");
            empty.setAlignment(Pos.CENTER);
            empty.setPrefWidth(760);
            Label title = new Label("Chưa có sản phẩm phù hợp");
            title.getStyleClass().add("empty-title");
            Label description = new Label("Thử đổi bộ lọc hoặc tải lại sàn đấu giá.");
            description.getStyleClass().add("muted");
            empty.getChildren().addAll(title, description);
            marketGrid.getChildren().add(empty);
            return;
        }
        auctions.forEach(auction -> marketGrid.getChildren().add(auctionCard(auction)));
    }

    private VBox auctionCard(Auction auction) {
        com.biddingapp.model.Product product = product(auction);
        if (product == null) {
            VBox card = new VBox(10);
            card.getStyleClass().add("auction-card");
            card.setPrefWidth(300);
            card.setMinHeight(180);
            Label text = new Label("Sản phẩm đã bị xóa hoặc chưa đồng bộ.");
            text.setWrapText(true);
            card.getChildren().addAll(ModernUI.imageBox("Không còn dữ liệu"), text);
            return card;
        }
        VBox card = new VBox(10);
        card.getStyleClass().add("auction-card");
        if (Objects.equals(auction.getId(), selectedAuctionId)) {
            card.getStyleClass().add("auction-card-selected");
        }
        card.setPrefWidth(300);
        card.setMinHeight(330);
        card.setOnMouseClicked(event -> {
            selectedAuctionId = auction.getId();
            renderMarketCards(filteredMarketItems());
            updateAuctionDetail(auction);
        });

        Label name = new Label(product.getName());
        name.getStyleClass().add("auction-card-title");
        name.setWrapText(true);
        name.setMinHeight(42);

        Label status = new Label(ModernUI.statusText(auction.getStatus()));
        status.getStyleClass().addAll("badge", auction.getStatus() == DomainEnums.AuctionStatus.ACTIVE ? "badge-success" : "badge-warning");

        HBox statusRow = new HBox(status);
        statusRow.setAlignment(Pos.CENTER_LEFT);

        HBox priceRow = new HBox(10,
                metric("Giá hiện tại", ModernUI.money(auction.getCurrentPrice())),
                metric("Bước giá", ModernUI.money(auction.getMinStep())));
        HBox.setHgrow(priceRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(priceRow.getChildren().get(1), Priority.ALWAYS);

        HBox metaRow = new HBox(10,
                metric("Còn lại", ModernUI.auctionTimeLeft(auction)),
                metric("Bid", String.valueOf(store.bidCount(auction.getId()))));
        HBox.setHgrow(metaRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(metaRow.getChildren().get(1), Priority.ALWAYS);

        HBox buyNowRow = null;
        if (product.getBuyNowPrice() != null && product.getBuyNowPrice() > 0) {
            buyNowRow = new HBox(metric("Gia mua ngay", ModernUI.money(product.getBuyNowPrice())));
            HBox.setHgrow(buyNowRow.getChildren().get(0), Priority.ALWAYS);
        }

        StackPane image = ModernUI.imageBox(product.getImage());
        image.setPrefSize(270, 170);
        image.setMinSize(270, 170);
        card.getChildren().addAll(image, name, statusRow, priceRow, metaRow);
        if (buyNowRow != null) {
            card.getChildren().add(buyNowRow);
        }
        return card;
    }

    private VBox metric(String label, String value) {
        VBox box = new VBox(3);
        box.getStyleClass().add("auction-metric");
        Label labelNode = new Label(label);
        labelNode.getStyleClass().add("muted");
        Label valueNode = new Label(value);
        valueNode.getStyleClass().add("auction-metric-value");
        valueNode.setWrapText(true);
        box.getChildren().addAll(labelNode, valueNode);
        return box;
    }

    private List<Auction> filteredMarketItems() {
        String query = txtSearch == null ? "" : txtSearch.getText().toLowerCase(Locale.ROOT).trim();
        String category = cbCategoryFilter == null ? "Tất cả danh mục" : cbCategoryFilter.getValue();
        String status = cbStatusFilter == null ? "Tất cả trạng thái" : cbStatusFilter.getValue();
        String sort = cbSort == null ? "Mới nhất" : cbSort.getValue();
        return store.auctions().stream()
                .filter(a -> a.getStatus() == DomainEnums.AuctionStatus.ACTIVE || a.getStatus() == DomainEnums.AuctionStatus.APPROVED)
                .filter(a -> {
                    com.biddingapp.model.Product product = product(a);
                    if (product == null) {
                        return false;
                    }
                    return query.isBlank()
                            || product.getName().toLowerCase(Locale.ROOT).contains(query)
                            || userName(product.getSellerId()).toLowerCase(Locale.ROOT).contains(query);
                })
                .filter(a -> category == null || category.equals("Tất cả danh mục") || categoryName(product(a)).equals(category))
                .filter(a -> status == null || status.equals("Tất cả trạng thái") || a.getStatus().name().equals(status))
                .sorted(comparator(sort))
                .toList();
    }

    private Comparator<Auction> comparator(String sort) {
        return switch (sort) {
            case "Gần kết thúc" -> Comparator.comparing((Auction auction) -> timeOrMin(auction.getEndTime()));
            case "Nhiều bid nhất" -> Comparator.comparingLong((Auction a) -> store.bidCount(a.getId())).reversed();
            case "Giá cao" -> Comparator.comparingLong(Auction::getCurrentPrice).reversed();
            case "Giá thấp" -> Comparator.comparingLong(Auction::getCurrentPrice);
            default -> Comparator.comparing((Auction auction) -> timeOrMin(auction.getCreatedAt())).reversed();
        };
    }

    private HBox bidHistoryStats() {
        List<Bid> items = bidHistoryItems();
        long total = items.size();
        long leading = items.stream()
                .map(bid -> store.auctionById(bid.getAuctionId()).orElse(null))
                .filter(auction -> auction != null && currentUserId().equals(auction.getLeadingBidderId()))
                .count();
        long finished = items.stream()
                .map(bid -> store.auctionById(bid.getAuctionId()).orElse(null))
                .filter(auction -> auction != null
                        && (auction.getStatus() == DomainEnums.AuctionStatus.ENDED
                        || auction.getStatus() == DomainEnums.AuctionStatus.AWAITING_PAYMENT
                        || auction.getStatus() == DomainEnums.AuctionStatus.COMPLETED))
                .count();
        long maxBid = items.stream().mapToLong(Bid::getAmount).max().orElse(0);
        HBox stats = new HBox(14,
                ModernUI.statCard("B", "Tong lenh bid", String.valueOf(total), "Tat ca lan da dat gia", "tone-blue"),
                ModernUI.statCard("L", "Dang dan dau", String.valueOf(leading), "Phien con loi the", "tone-green"),
                ModernUI.statCard("F", "Da ket thuc", String.valueOf(finished), "Phien da co ket qua", "tone-purple"),
                ModernUI.statCard("M", "Gia cao nhat", ModernUI.money(maxBid), "Muc bid lon nhat", "tone-amber"));
        stats.setAlignment(Pos.CENTER_LEFT);
        return stats;
    }

    private List<Bid> bidHistoryItems() {
        return store.bids().stream()
                .filter(b -> Objects.equals(b.getBidderId(), currentUserId()))
                .filter(b -> store.auctionById(b.getAuctionId()).isPresent())
                .sorted(Comparator.comparing((Bid bid) -> timeOrMin(bid.getCreatedAt())).reversed())
                .toList();
    }

    private void refreshBidHistory() {
        bidHistoryTable.setItems(FXCollections.observableArrayList(bidHistoryItems()));
        compactBidHistoryTable();
    }

    private void compactBidHistoryTable() {
        if (bidHistoryTable == null || bidHistoryTable.getItems() == null) {
            return;
        }
        int count = bidHistoryTable.getItems().size();
        int visibleRows = count == 0 ? 2 : Math.min(count, 6);
        double height = count == 0 ? 150 : 44 + visibleRows * bidHistoryTable.getFixedCellSize();
        bidHistoryTable.setMinHeight(height);
        bidHistoryTable.setPrefHeight(height);
        bidHistoryTable.setMaxHeight(height);
    }

    private void compactBidHistoryList(ListView<String> list) {
        int count = list.getItems().size();
        int visibleRows = count == 0 ? 1 : Math.min(count, 4);
        double rowHeight = 32;
        double height = count == 0 ? 64 : 8 + visibleRows * rowHeight;
        list.setFixedCellSize(rowHeight);
        list.setMinHeight(height);
        list.setPrefHeight(height);
        list.setMaxHeight(height);
    }

    private void requestServerReload() {
        if (Launcher.socketClient != null && Launcher.socketClient.isConnected()) {
            Launcher.socketClient.sendCommand("RELOAD");
        }
    }

    private void refreshWins() {
        if (winsTable != null) {
            winsTable.setItems(FXCollections.observableArrayList(bidderOrders()));
            return;
        }
        if (ownedProductsGrid == null) {
            return;
        }
        List<Order> orders = bidderOrders();
        Order selected = selectedOrderId == null ? null : orders.stream()
                .filter(order -> Objects.equals(order.getId(), selectedOrderId))
                .findFirst()
                .orElse(null);
        if (selected == null) {
            selectedOrderId = orders.isEmpty() ? null : orders.get(0).getId();
            selected = orders.isEmpty() ? null : orders.get(0);
        }

        ownedProductsGrid.getChildren().clear();
        if (orders.isEmpty()) {
            VBox empty = new VBox(8);
            empty.getStyleClass().add("empty-state");
            empty.setAlignment(Pos.CENTER);
            empty.setPrefWidth(760);
            Label title = new Label("Chưa có sản phẩm của bạn");
            title.getStyleClass().add("empty-title");
            Label description = new Label("Khi bạn thắng đấu giá, sản phẩm và giao dịch sẽ hiển thị tại đây.");
            description.getStyleClass().add("muted");
            empty.getChildren().addAll(title, description);
            ownedProductsGrid.getChildren().add(empty);
        } else {
            orders.forEach(order -> ownedProductsGrid.getChildren().add(ownedProductCard(order)));
        }
        updateWinDetail(selected);
    }

    private VBox ownedProductCard(Order order) {
        Auction auction = store.auctionById(order.getAuctionId()).orElse(null);
        VBox card = new VBox(10);
        card.getStyleClass().add("auction-card");
        if (Objects.equals(order.getId(), selectedOrderId)) {
            card.getStyleClass().add("auction-card-selected");
        }
        card.setPrefWidth(300);
        card.setMinHeight(342);
        card.setOnMouseClicked(event -> {
            selectedOrderId = order.getId();
            refreshWins();
        });

        StackPane image = ModernUI.imageBox(imageToken(auction));
        image.setPrefSize(270, 170);
        image.setMinSize(270, 170);

        Label name = new Label(orderProductName(order));
        name.getStyleClass().add("auction-card-title");
        name.setWrapText(true);
        name.setMinHeight(42);

        Label status = new Label(ModernUI.statusText(order.getOrderStatus()));
        status.getStyleClass().addAll("badge", order.getOrderStatus() == DomainEnums.OrderStatus.COMPLETED ? "badge-success" : "badge-warning");

        HBox priceRow = new HBox(10,
                metric("Giá thắng", ModernUI.money(order.getFinalPrice())),
                metric("Thanh toán", ModernUI.statusText(order.getPaymentStatus())));
        HBox.setHgrow(priceRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(priceRow.getChildren().get(1), Priority.ALWAYS);

        HBox metaRow = new HBox(10,
                metric("Người bán", userName(order.getSellerId())),
                metric("Giao hàng", ModernUI.statusText(order.getShippingStatus())));
        HBox.setHgrow(metaRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(metaRow.getChildren().get(1), Priority.ALWAYS);

        card.getChildren().addAll(image, name, status, priceRow, metaRow);
        return card;
    }

    private void refreshWallet() {
        walletTable.setItems(FXCollections.observableArrayList(store.walletTransactions().stream()
                .filter(tx -> Objects.equals(tx.getUserId(), currentUserId()))
                .sorted(Comparator.comparing((WalletTransaction tx) -> timeOrMin(tx.getCreatedAt())).reversed())
                .toList()));
    }

    private void refreshVisible() {
        auctionService.refreshAuctionStatuses();
        if (dashboardVisible) {
            double scroll = currentScrollValue();
            showDashboard();
            restoreScrollValue(scroll);
            return;
        }
        if (marketTable != null) marketTable.refresh();
        if (marketGrid != null) refreshMarket();
        if (bidHistoryTable != null) refreshBidHistory();
        if (winsTable != null) refreshWins();
        if (ownedProductsGrid != null) refreshWins();
        if (walletTable != null) refreshWallet();
    }

    private void refreshRealtimeTick() {
        auctionService.refreshAuctionStatuses();
        if (dashboardVisible) {
            return;
        }
        if (marketGrid != null) {
            refreshMarket();
        }
        if (ownedProductsGrid != null) {
            refreshWins();
        }
        if (marketTable != null) marketTable.refresh();
        if (bidHistoryTable != null) bidHistoryTable.refresh();
        if (winsTable != null) winsTable.refresh();
        if (walletTable != null) walletTable.refresh();
    }

    @FXML
    private void onDeposit() {
        TextInputDialog dialog = new TextInputDialog("1000000");
        dialog.setTitle("Nạp tiền");
        dialog.setHeaderText("Nạp tiền vào ví đấu giá");
        dialog.setContentText("Số tiền VND:");
        dialog.showAndWait().ifPresent(value -> {
            try {
                String clean = value.replaceAll("[^0-9]", "");
                if (Launcher.socketClient == null || !Launcher.socketClient.isConnected()) {
                    throw new IllegalStateException("Chua ket noi server dau gia.");
                }
                Launcher.socketClient.sendCommand("DEPOSIT_REQUEST", "amount", clean);
                showInfo("Đã gửi yêu cầu", "Máy chủ đang xử lý giao dịch nạp tiền.");
            } catch (Exception ex) {
                showError(ex.getMessage());
            }
        });
    }

    private void onWithdraw() {
        TextInputDialog dialog = new TextInputDialog("500000");
        dialog.setTitle("Rút tiền");
        dialog.setHeaderText("Rút tiền khỏi ví đấu giá");
        dialog.setContentText("Số tiền VND:");
        dialog.showAndWait().ifPresent(value -> {
            try {
                String clean = value.replaceAll("[^0-9]", "");
                if (Launcher.socketClient == null || !Launcher.socketClient.isConnected()) {
                    throw new IllegalStateException("Chua ket noi server dau gia.");
                }
                Launcher.socketClient.sendCommand("WITHDRAW_REQUEST", "amount", clean);
                showInfo("Đã gửi yêu cầu", "Máy chủ đang xử lý giao dịch rút tiền.");
            } catch (Exception ex) {
                showError(ex.getMessage());
            }
        });
    }

    private List<Auction> bidderAuctions() {
        return store.bids().stream()
                .filter(b -> Objects.equals(b.getBidderId(), currentUserId()))
                .map(b -> store.auctionById(b.getAuctionId()).orElse(null))
                .filter(auction -> auction != null)
                .distinct()
                .toList();
    }

    private List<Order> bidderOrders() {
        return store.orders().stream()
                .filter(o -> Objects.equals(o.getBuyerId(), currentUserId()))
                .sorted(Comparator.comparing((Order order) -> timeOrMin(order.getCreatedAt())).reversed())
                .toList();
    }

    private Wallet wallet() {
        return store.walletByUserId(currentUserId())
                .orElse(new Wallet("w-local-missing", currentUserId(), 0, 0, 0, 0, 0, LocalDateTime.now()));
    }

    private Auction auction(String auctionId) {
        return store.auctionById(auctionId).orElse(null);
    }

    private com.biddingapp.model.Product product(Auction auction) {
        return auction == null ? null : store.productById(auction.getProductId()).orElse(null);
    }

    private String productName(Auction auction) {
        com.biddingapp.model.Product product = product(auction);
        return product == null ? "--" : product.getName();
    }

    private String imageToken(Auction auction) {
        com.biddingapp.model.Product product = product(auction);
        return product == null ? "--" : product.getImage();
    }

    private String categoryName(com.biddingapp.model.Product product) {
        if (product == null) {
            return "--";
        }
        return store.categoryById(product.getCategoryId()).map(Category::getName).orElse("--");
    }

    private String domainItemCategory(com.biddingapp.model.Product product, Auction auction) {
        return DomainMapper.domainItemCategory(product, auction, categoryName(product));
    }

    private String domainUserRole(String userId) {
        return store.userById(userId)
                .map(user -> DomainMapper.domainRoleText(user,
                        store.walletByUserId(userId).map(Wallet::getBalance).orElse(0L)))
                .orElse("--");
    }

    private String leaderName(Auction auction) {
        if (auction == null) {
            return "--";
        }
        return auction.getLeadingBidderId() == null ? "--" : userName(auction.getLeadingBidderId());
    }

    private String userName(String userId) {
        return store.userById(userId).map(User::getFullName).orElse("--");
    }

    private boolean isCurrentBidderName(String name) {
        return name != null && userName(currentUserId()).equalsIgnoreCase(name.trim());
    }

    private String socketBidderOverride(String bidderName) {
        if (bidderName == null || bidderName.isBlank()) {
            return null;
        }
        String current = Launcher.currentUsername == null ? "" : Launcher.currentUsername.trim();
        if (bidderName.equalsIgnoreCase(current) || bidderName.equalsIgnoreCase(userName(currentUserId()))) {
            return currentUserId();
        }
        return null;
    }

    private String orderProductName(Order order) {
        String name = store.auctionById(order.getAuctionId()).map(this::productName).orElse("--");
        if (!"--".equals(name)) {
            return name;
        }
        return order.getId() == null ? "Don hang" : "Don hang " + order.getId();
    }

    private String bidStatus(Bid bid) {
        Auction auction = auction(bid.getAuctionId());
        if (auction == null) {
            return "Sản phẩm đã xóa";
        }
        int rank = bidderRank(auction, currentUserId());
        if (auction.getStatus() == DomainEnums.AuctionStatus.ACTIVE
                || auction.getStatus() == DomainEnums.AuctionStatus.APPROVED) {
            if (rank == 1) return "Đang dẫn đầu";
            if (rank > 1) return "Xếp thứ " + rank;
            return "Chưa xếp hạng";
        }
        if (currentUserId().equals(auction.getWinnerId())) return "Đã thắng";
        if ((auction.getStatus() == DomainEnums.AuctionStatus.ENDED
                || auction.getStatus() == DomainEnums.AuctionStatus.AWAITING_PAYMENT)
                && store.highestBid(auction.getId())
                .map(highest -> currentUserId().equals(highest.getBidderId()))
                .orElse(false)) {
            return "Đã thắng";
        }
        if (auction.getStatus() == DomainEnums.AuctionStatus.ENDED || auction.getStatus() == DomainEnums.AuctionStatus.AWAITING_PAYMENT) {
            return rank > 1 ? "Đã thua - xếp thứ " + rank : "Đã thua";
        }
        if (rank == 1) return "Đang dẫn đầu";
        if (rank > 1) return "Xếp thứ " + rank;
        return "Chưa xếp hạng";
    }

    private int bidderRank(Auction auction, String bidderId) {
        if (auction == null || auction.getId() == null) {
            return -1;
        }
        List<Map.Entry<String, Long>> ranked = store.bids().stream()
                .filter(bid -> Objects.equals(bid.getAuctionId(), auction.getId()))
                .collect(Collectors.toMap(Bid::getBidderId, Bid::getAmount, Math::max))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .toList();
        for (int i = 0; i < ranked.size(); i++) {
            if (Objects.equals(ranked.get(i).getKey(), bidderId)) {
                return i + 1;
            }
        }
        return -1;
    }

    private LocalDateTime timeOrMin(LocalDateTime value) {
        return value == null ? LocalDateTime.MIN : value;
    }

    private Auction auctionByProductName(String productName) {
        String key = productName == null ? "" : productName.trim();
        Auction byId = store.auctionById(key).orElse(null);
        if (byId != null) {
            return byId;
        }
        return store.products().stream()
                .filter(product -> Objects.equals(product.getId(), key)
                        || product.getName().equalsIgnoreCase(key))
                .findFirst()
                .flatMap(product -> store.auctionByProductId(product.getId()))
                .orElse(null);
    }

    private boolean hasParticipatedInProduct(String productName) {
        Auction auction = auctionByProductName(productName);
        return auction != null && store.bids().stream()
                .anyMatch(bid -> Objects.equals(bid.getAuctionId(), auction.getId())
                        && Objects.equals(bid.getBidderId(), currentUserId()));
    }

    private XYChart.Series<String, Number> priceByAuctionSeries(List<Auction> auctions) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Giá hiện tại");
        List<Auction> visibleAuctions = auctions.stream()
                .filter(auction -> auction.getStatus() == DomainEnums.AuctionStatus.ACTIVE
                        || auction.getStatus() == DomainEnums.AuctionStatus.APPROVED
                        || auction.getStatus() == DomainEnums.AuctionStatus.AWAITING_PAYMENT)
                .sorted(Comparator.comparing((Auction auction) -> timeOrMin(auction.getEndTime())))
                .limit(8)
                .toList();
        if (visibleAuctions.isEmpty()) {
            series.getData().add(new XYChart.Data<>("Chưa có phiên", 0));
            return series;
        }
        visibleAuctions.forEach(auction ->
                series.getData().add(new XYChart.Data<>(shortChartLabel(productName(auction)), auction.getCurrentPrice())));
        return series;
    }

    private XYChart.Series<String, Number> bidsByAuctionSeries(List<Auction> auctions) {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Lượt bid");
        List<Auction> visibleAuctions = auctions.stream()
                .filter(auction -> auction.getStatus() == DomainEnums.AuctionStatus.ACTIVE
                        || auction.getStatus() == DomainEnums.AuctionStatus.APPROVED
                        || auction.getStatus() == DomainEnums.AuctionStatus.AWAITING_PAYMENT)
                .sorted(Comparator.comparingLong((Auction auction) -> store.bidCount(auction.getId())).reversed())
                .limit(8)
                .toList();
        if (visibleAuctions.isEmpty()) {
            series.getData().add(new XYChart.Data<>("Chưa có phiên", 0));
            return series;
        }
        visibleAuctions.forEach(auction ->
                series.getData().add(new XYChart.Data<>(shortChartLabel(productName(auction)), store.bidCount(auction.getId()))));
        return series;
    }

    private LineChart<String, Number> bidTrendChart(Auction auction) {
        LineChart<String, Number> chart = new LineChart<>(ModernUI.categoryAxis(), ModernUI.numberAxis());
        chart.setAnimated(false);
        chart.setLegendVisible(false);
        chart.setCreateSymbols(true);
        chart.setPrefHeight(220);
        chart.setMinHeight(200);

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Giá bid");
        series.getData().add(new XYChart.Data<>("Mở đầu", auction.getStartPrice()));
        List<Bid> auctionBids = store.bids().stream()
                .filter(bid -> Objects.equals(bid.getAuctionId(), auction.getId()))
                .sorted(Comparator.comparing((Bid bid) -> timeOrMin(bid.getCreatedAt())))
                .toList();
        for (int i = 0; i < auctionBids.size(); i++) {
            Bid bid = auctionBids.get(i);
            series.getData().add(new XYChart.Data<>("#" + (i + 1), bid.getAmount()));
        }
        if (auctionBids.isEmpty()) {
            series.getData().add(new XYChart.Data<>("Hiện tại", auction.getCurrentPrice()));
        }
        chart.getData().add(series);
        return chart;
    }

    private String shortChartLabel(String value) {
        if (value == null || value.isBlank()) {
            return "--";
        }
        return value.length() <= 16 ? value : value.substring(0, 13) + "...";
    }

    private double currentScrollValue() {
        return root.getCenter() instanceof ScrollPane scrollPane ? scrollPane.getVvalue() : 0;
    }

    private void restoreScrollValue(double value) {
        Platform.runLater(() -> {
            if (root.getCenter() instanceof ScrollPane scrollPane) {
                scrollPane.setVvalue(value);
            }
        });
    }

    private void restoreMarketScroll(double value) {
        Platform.runLater(() -> {
            if (marketScroll != null) {
                marketScroll.setVvalue(value);
            }
        });
    }

    private void restoreDetailScroll(double value) {
        Platform.runLater(() -> {
            if (detailScroll != null) {
                detailScroll.setVvalue(value);
            }
        });
    }

    private ScrollPane wrap(Node content) {
        return ModernUI.scroll(content);
    }

    private void resetTransientViews() {
        marketTable = null;
        bidHistoryTable = null;
        winsTable = null;
        walletTable = null;
        marketGrid = null;
        ownedProductsGrid = null;
        ownedProductDetail = null;
        detailPanel = null;
        marketScroll = null;
        detailScroll = null;
        renderedDetailAuctionId = null;
    }

    private String displayName(String fallback) {
        return Launcher.currentUsername == null || Launcher.currentUsername.isBlank()
                ? fallback
                : Launcher.currentUsername;
    }

    private void runAction(Runnable runnable) {
        try {
            runnable.run();
            showInfo("Thành công", "Đã cập nhật.");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void showInfo(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void showAuctionNotice(String title, String content, String iconText) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);

        Label icon = new Label(iconText);
        icon.setStyle("-fx-font-size: 34px;");
        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 17px; -fx-font-weight: 900; -fx-text-fill: #111827;");
        Label contentLabel = new Label(content);
        contentLabel.setWrapText(true);
        contentLabel.setMaxWidth(360);
        contentLabel.setStyle("-fx-text-fill: #475569;");
        Button action = ModernUI.primaryButton("Về danh sách");
        action.setOnAction(event -> alert.close());

        VBox box = new VBox(12, icon, titleLabel, contentLabel, action);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(18));
        alert.getDialogPane().setContent(box);
        alert.getDialogPane().setPrefWidth(420);
        alert.show();
    }

    private void showError(String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Lỗi");
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    public void updateBalanceFromServer(long balance) {
        updateBalanceFromServer(balance, "", 0, "");
    }

    public void updateBalanceFromServer(long balance, String transactionType, long amount, String description) {
        Platform.runLater(() -> {
            store.walletByUserId(currentUserId()).ifPresent(wallet -> {
                long previousBalance = wallet.getBalance();
                long delta = balance - previousBalance;
                wallet.setBalance(balance);
                DomainEnums.WalletTransactionType type = parseEnum(
                        DomainEnums.WalletTransactionType.class, transactionType, null);
                long transactionAmount = amount > 0 ? amount : Math.abs(delta);
                if (type != null && transactionAmount > 0) {
                    switch (type) {
                        case DEPOSIT -> wallet.setTotalDeposit(wallet.getTotalDeposit() + transactionAmount);
                        case WITHDRAW -> wallet.setTotalWithdraw(wallet.getTotalWithdraw() + transactionAmount);
                        case WIN_PAYMENT -> wallet.setTotalSpent(wallet.getTotalSpent() + transactionAmount);
                        case ORDER_REFUND -> wallet.setTotalSpent(Math.max(0, wallet.getTotalSpent() - transactionAmount));
                        default -> {
                        }
                    }
                    store.walletTransactions().add(new WalletTransaction(store.nextId("tx"), currentUserId(), type,
                            transactionAmount, description == null || description.isBlank()
                            ? ModernUI.walletTypeText(type) : description, LocalDateTime.now()));
                }
            });
            if (walletVisible) {
                showWallet();
            }
        });
    }

    public void onProductAdded(String productId, String auctionId, String name, String price, String time,
                               String imagePath, boolean approved,
                               String startTime, String endTime, long bidStep, String seller, String status,
                               long buyNowPrice, String categoryId, String categoryName, String description, String condition,
                               String shippingInfo, String buyerNote) {
        Platform.runLater(() -> {
            store.upsertSocketAuction(productId, auctionId, name, parseLong(price), (int) parseLong(time), imagePath,
                    approved, bidStep, seller, status, buyNowPrice, categoryId, categoryName, description, condition,
                    shippingInfo, buyerNote);
            if (marketTable != null) {
                refreshMarket();
            } else {
                refreshVisible();
            }
        });
    }

    public void onProductApproved(String name) {
        Platform.runLater(() -> {
            store.approveByProductName(name);
            if (marketTable != null) {
                refreshMarket();
            } else {
                refreshVisible();
            }
        });
    }

    public void onTimeUpdate(String name, int remainingSeconds) {
        onTimeUpdate(name, name, remainingSeconds);
    }

    public void onTimeUpdate(String key, String name, int remainingSeconds) {
        Platform.runLater(() -> {
            if (remainingSeconds > 0 && remainingSeconds <= 10
                    && hasParticipatedInProduct(key)
                    && endingSoonNotified.add(key)) {
                notificationService.notifyUser(currentUserId(), "Sap ket thuc - " + name,
                        "Cuoc dau gia (san pham " + name
                                + ") sap ket thuc. Hay kiem tra lai muc gia cua ban.",
                        DomainEnums.NotificationType.BID);
            }
            store.updateRemainingSecondsByProductName(key, remainingSeconds);
            refreshRealtimeTick();
        });
    }

    public void onPriceUpdated(String prod, long price, String bidder, int count) {
        onPriceUpdated(prod, price, bidder, count, prod);
    }

    public void onPriceUpdated(String prod, long price, String bidder, int count, String productKey) {
        Platform.runLater(() -> {
            Auction auctionBefore = auctionByProductName(productKey);
            boolean wasLeading = auctionBefore != null && currentUserId().equals(auctionBefore.getLeadingBidderId());
            boolean currentBidderIsMe = socketBidderOverride(bidder) != null;
            store.recordSocketBid(productKey, price, bidder, socketBidderOverride(bidder));
            if (count > 0 && wasLeading && !currentBidderIsMe) {
                notificationService.notifyUser(currentUserId(), "Bi vuot gia - " + prod,
                        bidder + " vua dat " + ModernUI.money(price)
                                + " cho cuoc dau gia (san pham " + prod + ").",
                        DomainEnums.NotificationType.BID);
                showInfo("Bi vuot gia - " + prod, bidder + " vua dat " + ModernUI.money(price) + " cho " + prod);
            }
            refreshVisible();
        });
    }

    public void onProductRemoved(String name) {
        Platform.runLater(() -> {
            Auction removedAuction = auctionByProductName(name);
            if (removedAuction != null && currentUserId().equals(removedAuction.getWinnerId())) {
                notificationService.notifyUser(currentUserId(), "San pham da bi xoa - " + name,
                        "San pham " + name + " ban da thang hien da bi xoa khoi he thong.",
                        DomainEnums.NotificationType.SYSTEM);
            }
            if (removedAuction != null && Objects.equals(removedAuction.getId(), selectedAuctionId)) {
                selectedAuctionId = null;
            }
            store.removeByProductName(name);
            refreshVisible();
        });
    }

    public void onAuctionFinished(String prod, String winner, long price, String img, String orderId) {
        Platform.runLater(() -> {
            Auction finishedAuction = auctionByProductName(prod);
            boolean participated = finishedAuction != null && store.bids().stream()
                    .anyMatch(bid -> Objects.equals(bid.getAuctionId(), finishedAuction.getId())
                            && Objects.equals(bid.getBidderId(), currentUserId()));
            boolean currentBidderWon = isCurrentBidderName(winner);
            store.products().stream()
                    .filter(product -> product.getName().equalsIgnoreCase(prod))
                    .findFirst()
                    .flatMap(product -> store.auctionByProductId(product.getId()))
                    .ifPresent(auction -> {
                        if (price > 0) {
                            auction.setCurrentPrice(price);
                        }
                        com.biddingapp.model.Product product = product(auction);
                        if (product != null) {
                            product.setStatus(hasNoWinner(winner)
                                    ? DomainEnums.ProductStatus.UNSOLD
                                    : DomainEnums.ProductStatus.ENDED);
                        }
                        if (isCurrentBidderName(winner)) {
                            auction.setWinnerId(currentUserId());
                            auction.setLeadingBidderId(currentUserId());
                            auction.setStatus(DomainEnums.AuctionStatus.AWAITING_PAYMENT);
                            store.recordAuctionFinished(prod, winner, null, null, price, orderId);
                            notificationService.notifyUser(currentUserId(), "Thang dau gia - " + prod,
                                    "Ban da chien thang cuoc dau gia (san pham " + prod + ") voi gia "
                                            + ModernUI.money(auction.getCurrentPrice()) + ".",
                                    DomainEnums.NotificationType.AUCTION);
                        } else {
                            store.users().stream()
                                    .filter(user -> user.getFullName().equalsIgnoreCase(winner))
                                    .findFirst()
                                    .ifPresent(user -> {
                                        auction.setWinnerId(user.getId());
                                        auction.setLeadingBidderId(user.getId());
                                    });
                            auction.setStatus(auction.getWinnerId() == null
                                    ? DomainEnums.AuctionStatus.ENDED
                                    : DomainEnums.AuctionStatus.AWAITING_PAYMENT);
                        }
                    });
            notifyAuctionResult(prod, winner, price, participated, currentBidderWon);
            refreshVisible();
            if (currentBidderWon) {
                showAuctionNotice("CHÚC MỪNG CHIẾN THẮNG!",
                        "Bạn đã đấu giá thành công với mức giá " + ModernUI.money(price) + ".",
                        "🏆");
                showWins();
            } else if (participated) {
                showAuctionNotice("PHIÊN ĐẤU GIÁ KẾT THÚC",
                        hasNoWinner(winner)
                                ? "Phiên đấu giá đã kết thúc, chưa có người thắng."
                                : "Sản phẩm đã thuộc về " + winner + " ở mức giá " + ModernUI.money(price) + ".",
                        "⬢");
            }
        });
    }

    private void notifyAuctionResult(String productName, String winner, long price,
                                     boolean participated, boolean currentBidderWon) {
        if (!participated || currentBidderWon
                || !finishedAuctionNotified.add(productName.toLowerCase(Locale.ROOT))) {
            return;
        }
        String winnerText = winner == null || winner.isBlank() || winner.equalsIgnoreCase("Khong co ai")
                ? "khong co nguoi thang"
                : winner;
        notificationService.notifyUser(currentUserId(), "Thua dau gia - " + productName,
                "Ban da thua cuoc dau gia (san pham " + productName + "). Nguoi thang: " + winnerText
                        + (price > 0 ? " voi gia " + ModernUI.money(price) : "") + ".",
                DomainEnums.NotificationType.BID);
    }

    private boolean hasNoWinner(String winner) {
        return winner == null || winner.isBlank()
                || winner.equalsIgnoreCase("Khong co ai")
                || winner.equalsIgnoreCase("Không có ai");
    }

    public void onVictory(String prod, long price, String img, String winner) {
        // AUCTION_FINISH carries the winner and performs the local status/order update.
    }

    public void onOrderUpdated(String productName, String paymentStatus, String shippingStatus, String orderStatus) {
        Platform.runLater(() -> {
            store.updateOrderStatusByProductName(productName,
                    parseEnum(DomainEnums.PaymentStatus.class, paymentStatus, DomainEnums.PaymentStatus.HELD),
                    parseEnum(DomainEnums.ShippingStatus.class, shippingStatus, DomainEnums.ShippingStatus.WAITING),
                    parseEnum(DomainEnums.OrderStatus.class, orderStatus, DomainEnums.OrderStatus.AWAITING_PAYMENT));
            refreshVisible();
        });
    }

    public void onOrderSynced(String orderId, String auctionId, String productName, String sellerId, String seller,
                              String buyerId, String buyer, long finalPrice, String paymentStatus,
                              String shippingStatus, String orderStatus) {
        Platform.runLater(() -> {
            store.upsertSocketOrder(orderId, auctionId, productName, sellerId, seller, buyerId, buyer, finalPrice,
                    parseEnum(DomainEnums.PaymentStatus.class, paymentStatus, DomainEnums.PaymentStatus.HELD),
                    parseEnum(DomainEnums.ShippingStatus.class, shippingStatus, DomainEnums.ShippingStatus.WAITING),
                    parseEnum(DomainEnums.OrderStatus.class, orderStatus, DomainEnums.OrderStatus.AWAITING_PAYMENT));
            refreshVisible();
        });
    }

    public void onAutoBidEnabled(String productName, long maxAmount) {
        Platform.runLater(() -> showInfo("Auto-bid - " + productName,
                "Da bat auto-bid cho cuoc dau gia (san pham " + productName
                        + ") toi da " + ModernUI.money(maxAmount)));
    }

    public void onError(String errorMsg) {
        Platform.runLater(() -> showError(errorMsg));
    }

    private <T extends Enum<T>> T parseEnum(Class<T> enumType, String value, T fallback) {
        try {
            return Enum.valueOf(enumType, value);
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private long parseLong(String value) {
        try {
            return Long.parseLong(value.replaceAll("[^0-9]", ""));
        } catch (Exception ignored) {
            return 0;
        }
    }

    private String currentUserId() {
        return Launcher.currentUserId == null || Launcher.currentUserId.isBlank()
                ? ModernUI.BIDDER_ID
                : Launcher.currentUserId;
    }
}

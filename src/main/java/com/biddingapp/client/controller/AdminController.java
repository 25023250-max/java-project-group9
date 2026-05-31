package com.biddingapp.client.controller;

import com.biddingapp.client.helper.ModernUI;

import com.biddingapp.client.view.Launcher;

import com.biddingapp.model.AdminLog;
import com.biddingapp.model.Auction;
import com.biddingapp.model.Bid;
import com.biddingapp.model.Category;
import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.Order;
import com.biddingapp.model.Report;
import com.biddingapp.model.User;
import com.biddingapp.model.Wallet;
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
import javafx.scene.chart.PieChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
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
import java.util.List;

public class AdminController {
    @FXML private BorderPane root;

    private final ClientStateStore store = ClientStateStore.getInstance();
    private final AuctionService auctionService = new AuctionService();
    private final NotificationService notificationService = new NotificationService();

    private final Button btnDashboard = new Button("Tổng quan");
    private final Button btnUsers = new Button("Người dùng");
    private final Button btnAuctions = new Button("Duyệt & giám sát");
    private final Button btnTransactions = new Button("Kết quả phiên");
    private final Button btnReports = new Button("Ví hệ thống");
    private final Button btnLogs = new Button("Nhật ký Admin");

    private TableView<User> userTable;
    private TableView<Auction> auctionTable;
    private TilePane auctionGrid;
    private VBox auctionDetail;
    private String selectedAuctionId;
    private TableView<Order> orderTable;
    private TableView<Report> reportTable;
    private TilePane resultGrid;
    private TilePane walletGrid;
    private Timeline timer;
    private int onlineUsers = -1;

    @FXML
    public void initialize() {
        root.setLeft(ModernUI.sidebar("AUCTION PRO ADMIN", displayName("admin"), "Quản trị viên",
                btnDashboard, btnUsers, btnAuctions, btnTransactions, btnReports, btnLogs));

        btnDashboard.setOnAction(event -> showDashboard());
        btnUsers.setOnAction(event -> showUsers());
        btnAuctions.setOnAction(event -> showAuctions());
        btnTransactions.setOnAction(event -> showAuctionResults());
        btnReports.setOnAction(event -> showWalletOverview());
        btnLogs.setOnAction(event -> showLogs());

        if (Launcher.socketClient != null) {
            Launcher.socketClient.setController(this);
        }

        showDashboard();
        timer = new Timeline(new KeyFrame(Duration.seconds(1), event -> refreshVisible()));
        timer.setCycleCount(Timeline.INDEFINITE);
        timer.play();
    }

    private void showDashboard() {
        ModernUI.setActive(btnDashboard, btnDashboard, btnUsers, btnAuctions, btnTransactions, btnReports, btnLogs);
        auctionService.refreshAuctionStatuses();

        long revenue = store.orders().stream()
                .filter(o -> o.getPaymentStatus() == DomainEnums.PaymentStatus.PAID || o.getOrderStatus() == DomainEnums.OrderStatus.COMPLETED)
                .mapToLong(Order::getFinalPrice).sum();
        long users = onlineUsers >= 0 ? onlineUsers : store.users().size();
        long sellers = store.users().stream().filter(u -> u.getRole() == DomainEnums.Role.SELLER).count();
        long bidders = store.users().stream().filter(u -> u.getRole() == DomainEnums.Role.BIDDER).count();
        long pending = store.auctions().stream().filter(a -> a.getStatus() == DomainEnums.AuctionStatus.PENDING_APPROVAL).count();
        long active = store.auctions().stream().filter(a -> a.getStatus() == DomainEnums.AuctionStatus.ACTIVE).count();
        long waitingOrders = store.orders().stream().filter(o -> o.getOrderStatus() == DomainEnums.OrderStatus.AWAITING_PAYMENT).count();
        long frozenWallets = store.wallets().stream().filter(w -> w.getFrozenBalance() > 0).count();
        long locked = store.users().stream().filter(u -> u.getStatus() == DomainEnums.UserStatus.LOCKED).count();

        HBox stats1 = new HBox(14,
                ModernUI.statCard("R", "Doanh thu hệ thống", ModernUI.money(revenue), "+12% tháng này", "tone-green"),
                ModernUI.statCard("U", "Đang online", String.valueOf(users), sellers + " seller / " + bidders + " bidder", "tone-blue"),
                ModernUI.statCard("P", "Chờ duyệt", String.valueOf(pending), "Cần admin xử lý", "tone-amber"),
                ModernUI.statCard("A", "Phiên đang chạy", String.valueOf(active), "Realtime", "tone-cyan"));
        HBox stats2 = new HBox(14,
                ModernUI.statCard("O", "Chờ thanh toán", String.valueOf(waitingOrders), "Đơn sau đấu giá", "tone-purple"),
                ModernUI.statCard("H", "Ví đang tạm giữ", String.valueOf(frozenWallets), "Có tiền giữ bid/đơn", "tone-red"),
                ModernUI.statCard("L", "Tài khoản bị khóa", String.valueOf(locked), "Cần theo dõi", "tone-amber"));

        if (stats2.getChildren().size() > 1) {
            stats2.getChildren().remove(1);
        }
        BarChart<String, Number> revenueChart = new BarChart<>(ModernUI.categoryAxis(), ModernUI.numberAxis());
        revenueChart.setLegendVisible(true);
        revenueChart.setAnimated(false);
        revenueChart.getData().add(ModernUI.series("Doanh thu", 0, 0, 0, 0, 0, 0));

        BarChart<String, Number> trafficChart = new BarChart<>(ModernUI.categoryAxis(), ModernUI.numberAxis());
        trafficChart.setLegendVisible(true);
        trafficChart.setAnimated(false);
        trafficChart.getData().add(ModernUI.series("Lượt bid", 0, 0, 0, 0, 0, 0));
        trafficChart.getData().add(ModernUI.series("User mới", 0, 0, 0, 0, 0, 0));

        PieChart outcomeChart = new PieChart(FXCollections.observableArrayList(
                new PieChart.Data("Thành công", 0),
                new PieChart.Data("Bị hủy", 0),
                new PieChart.Data("Tranh chấp", 0),
                new PieChart.Data("Không có bid", 0)));
        outcomeChart.setLegendVisible(true);

        HBox charts = new HBox(14,
                ModernUI.section("Doanh thu theo tháng", revenueChart),
                ModernUI.section("Lưu lượng đấu giá & user mới", trafficChart),
                ModernUI.section("Tỷ lệ phiên", outcomeChart));
        HBox.setHgrow(charts.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(charts.getChildren().get(1), Priority.ALWAYS);
        HBox.setHgrow(charts.getChildren().get(2), Priority.ALWAYS);

        VBox content = new VBox(16, stats1, stats2, charts);
        root.setCenter(wrap(ModernUI.page("Hoạt động hệ thống", "KPI vận hành sàn đấu giá, người dùng và rủi ro.", content)));
    }

    private void showUsers() {
        ModernUI.setActive(btnUsers, btnDashboard, btnUsers, btnAuctions, btnTransactions, btnReports, btnLogs);
        userTable = new TableView<>();
        ModernUI.setupTable(userTable, "Chưa có người dùng", "Người dùng đăng ký sẽ hiển thị tại đây.");
        userTable.getColumns().addAll(
                ModernUI.column("Ho ten", 180, User::getFullName),
                ModernUI.column("Email", 220, User::getEmail),
                ModernUI.column("Dien thoai", 130, User::getPhone),
                ModernUI.badgeColumn("Vai trò", 100, u -> ModernUI.statusText(u.getRole())),
                ModernUI.column("Số dư ví", 140, u -> store.walletByUserId(u.getId()).map(Wallet::getBalance).map(ModernUI::money).orElse("--")),
                ModernUI.column("Phiên tham gia", 110, u -> String.valueOf(joinedAuctions(u))),
                ModernUI.column("Tổng giao dịch", 120, u -> String.valueOf(userOrders(u))),
                ModernUI.badgeColumn("Trạng thái", 120, u -> ModernUI.statusText(u.getStatus())),
                ModernUI.column("Ngày tạo", 130, u -> ModernUI.dateTime(u.getCreatedAt())),
                ModernUI.column("Hành động", 170, u -> "Chi tiết / Khóa / Cảnh cáo"));
        userTable.setItems(store.users());

        Button detail = ModernUI.secondaryButton("Xem chi tiết");
        detail.setOnAction(event -> selectedUserAction(user -> showInfo("Chi tiet nguoi dung",
                user.getFullName() + "\n" + user.getEmail() + "\n" + user.getAddress())));
        Button lock = ModernUI.dangerButton("Khóa tài khoản");
        lock.setOnAction(event -> selectedUserAction(user -> {
            user.setStatus(DomainEnums.UserStatus.LOCKED);
            log("LOCK_USER", "Khóa tài khoản " + user.getEmail());
            refreshVisible();
        }));
        Button unlock = ModernUI.primaryButton("Mở khóa");
        unlock.setOnAction(event -> selectedUserAction(user -> {
            user.setStatus(DomainEnums.UserStatus.ACTIVE);
            log("UNLOCK_USER", "Mở khóa tài khoản " + user.getEmail());
            refreshVisible();
        }));
        Button warn = ModernUI.secondaryButton("Cảnh cáo");
        warn.setOnAction(event -> selectedUserAction(user -> {
            user.setStatus(DomainEnums.UserStatus.WARNED);
            notificationService.notifyUser(user.getId(), "Cảnh báo tài khoản", "Admin đã gửi cảnh báo hành vi.",
                    DomainEnums.NotificationType.SYSTEM);
            log("WARN_USER", "Cảnh cáo tài khoản " + user.getEmail());
            refreshVisible();
        }));
        HBox actions = new HBox(10, detail, lock, unlock, warn);

        VBox content = new VBox(14, actions, userTable);
        root.setCenter(wrap(ModernUI.page("Quản lý người dùng", "Kiểm tra hồ sơ, ví, giao dịch và trạng thái tài khoản.", content)));
    }

    private void showAuctions() {
        ModernUI.setActive(btnAuctions, btnDashboard, btnUsers, btnAuctions, btnTransactions, btnReports, btnLogs);
        auctionTable = null;
        auctionGrid = new TilePane();
        auctionGrid.getStyleClass().add("auction-grid");
        auctionGrid.setHgap(18);
        auctionGrid.setVgap(18);
        auctionGrid.setPrefColumns(3);
        auctionGrid.setTileAlignment(Pos.TOP_LEFT);
        ScrollPane gridScroll = ModernUI.scroll(auctionGrid);
        gridScroll.setFitToHeight(true);

        auctionDetail = new VBox(12);
        auctionDetail.getStyleClass().add("card");
        auctionDetail.setPrefWidth(350);
        updateAuctionDetail(null);
        refreshAuctionCards();

        HBox layout = new HBox(14, gridScroll, auctionDetail);
        HBox.setHgrow(layout.getChildren().get(0), Priority.ALWAYS);
        root.setCenter(wrap(ModernUI.page("Trung tâm giám sát", "Duyệt, từ chối, hủy phiên, khóa sản phẩm và cảnh báo.", layout)));
    }

    private void showAuctionResults() {
        ModernUI.setActive(btnTransactions, btnDashboard, btnUsers, btnAuctions, btnTransactions, btnReports, btnLogs);
        resultGrid = new TilePane();
        resultGrid.getStyleClass().add("auction-grid");
        resultGrid.setHgap(18);
        resultGrid.setVgap(18);
        resultGrid.setPrefColumns(3);
        resultGrid.setTileAlignment(Pos.TOP_LEFT);

        refreshResultGrid();
        root.setCenter(wrap(ModernUI.page("Kết quả phiên", "Theo dõi người thắng, giá chốt, thanh toán và giao hàng sau đấu giá.", resultGrid)));
    }

    private void showWalletOverview() {
        ModernUI.setActive(btnReports, btnDashboard, btnUsers, btnAuctions, btnTransactions, btnReports, btnLogs);
        walletGrid = new TilePane();
        walletGrid.getStyleClass().add("auction-grid");
        walletGrid.setHgap(18);
        walletGrid.setVgap(18);
        walletGrid.setPrefColumns(3);
        walletGrid.setTileAlignment(Pos.TOP_LEFT);

        refreshWalletGrid();
        root.setCenter(wrap(ModernUI.page("Ví hệ thống", "Giám sát số dư, đã nạp và đã chi của người dùng.", walletGrid)));
    }

    private void refreshResultGrid() {
        if (resultGrid == null) {
            return;
        }
        resultGrid.getChildren().clear();
        List<Order> orders = store.orders().stream()
                .sorted(Comparator.comparing(Order::getCreatedAt).reversed())
                .toList();
        if (orders.isEmpty()) {
            resultGrid.getChildren().add(emptyCardsState("Chưa có kết quả phiên", "Khi phiên có người thắng, kết quả sẽ hiển thị tại đây."));
        } else {
            orders.forEach(order -> resultGrid.getChildren().add(resultCard(order)));
        }
    }

    private void refreshWalletGrid() {
        if (walletGrid == null) {
            return;
        }
        walletGrid.getChildren().clear();
        store.wallets().forEach(wallet -> walletGrid.getChildren().add(walletCard(wallet)));
        if (store.wallets().isEmpty()) {
            walletGrid.getChildren().add(emptyCardsState("Chưa có ví người dùng", "Ví sẽ được tạo khi người dùng đăng ký hoặc đồng bộ từ server."));
        }
    }

    private VBox resultCard(Order order) {
        VBox card = new VBox(10);
        card.getStyleClass().add("auction-card");
        card.setPrefWidth(300);
        card.setMinHeight(342);

        StackPane image = ModernUI.imageBox(store.auctionById(order.getAuctionId()).map(this::product).map(com.biddingapp.model.Product::getImage).orElse("--"));
        image.setPrefSize(270, 170);
        image.setMinSize(270, 170);

        Label name = new Label(orderProductName(order));
        name.getStyleClass().add("auction-card-title");
        name.setWrapText(true);
        name.setMinHeight(42);

        Label status = new Label(ModernUI.statusText(order.getOrderStatus()));
        status.getStyleClass().addAll("badge", order.getOrderStatus() == DomainEnums.OrderStatus.COMPLETED ? "badge-success" : "badge-warning");

        HBox priceRow = new HBox(10,
                cardMetric("Giá chốt", ModernUI.money(order.getFinalPrice())),
                cardMetric("Thanh toán", ModernUI.statusText(order.getPaymentStatus())));
        HBox.setHgrow(priceRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(priceRow.getChildren().get(1), Priority.ALWAYS);

        HBox peopleRow = new HBox(10,
                cardMetric("Seller", userName(order.getSellerId())),
                cardMetric("Buyer", userName(order.getBuyerId())));
        HBox.setHgrow(peopleRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(peopleRow.getChildren().get(1), Priority.ALWAYS);

        card.getChildren().addAll(image, name, status, priceRow, peopleRow);
        return card;
    }

    private VBox walletCard(Wallet wallet) {
        VBox card = new VBox(10);
        card.getStyleClass().add("auction-card");
        card.setPrefWidth(300);
        card.setMinHeight(260);

        Label owner = new Label(userName(wallet.getUserId()));
        owner.getStyleClass().add("auction-card-title");
        Label role = new Label(store.userById(wallet.getUserId()).map(user -> ModernUI.statusText(user.getRole())).orElse("--"));
        role.getStyleClass().addAll("badge", "badge-muted");

        HBox balanceRow = new HBox(10,
                cardMetric("Khả dụng", ModernUI.money(wallet.getBalance())),
                cardMetric("Tạm giữ", ModernUI.money(wallet.getFrozenBalance())));
        if (balanceRow.getChildren().size() > 1) {
            balanceRow.getChildren().remove(1);
        }
        HBox.setHgrow(balanceRow.getChildren().get(0), Priority.ALWAYS);
        if (balanceRow.getChildren().size() > 1) {
            HBox.setHgrow(balanceRow.getChildren().get(1), Priority.ALWAYS);
        }

        HBox totalRow = new HBox(10,
                cardMetric("Đã nạp", ModernUI.money(wallet.getTotalDeposit())),
                cardMetric("Đã chi", ModernUI.money(wallet.getTotalSpent())));
        HBox.setHgrow(totalRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(totalRow.getChildren().get(1), Priority.ALWAYS);

        long txCount = store.walletTransactions().stream().filter(tx -> tx.getUserId().equals(wallet.getUserId())).count();
        card.getChildren().addAll(owner, role, balanceRow, totalRow,
                cardMetric("Số giao dịch ví", String.valueOf(txCount)));
        return card;
    }

    private void showLogs() {
        ModernUI.setActive(btnLogs, btnDashboard, btnUsers, btnAuctions, btnTransactions, btnReports, btnLogs);
        TableView<AdminLog> logTable = new TableView<>();
        ModernUI.setupTable(logTable, "Chưa có nhật ký", "Hành động admin sẽ được lưu lại tại đây.");
        logTable.getColumns().addAll(
                ModernUI.column("Admin", 150, l -> userName(l.getAdminId())),
                ModernUI.column("Hành động", 180, AdminLog::getAction),
                ModernUI.column("Mô tả", 420, AdminLog::getDescription),
                ModernUI.column("Thời gian", 160, l -> ModernUI.dateTime(l.getCreatedAt())));
        logTable.setItems(store.adminLogs());
        root.setCenter(wrap(ModernUI.page("Nhật ký Admin", "Lịch sử duyệt, khóa tài khoản, hủy phiên, xử lý báo cáo.", logTable)));
    }

    private void updateAuctionDetail(Auction auction) {
        auctionDetail.getChildren().clear();
        javafx.scene.control.Label title = new javafx.scene.control.Label("Chi tiết phiên đấu giá");
        title.getStyleClass().add("section-title");
        if (auction == null) {
            auctionDetail.getChildren().addAll(title, ModernUI.imageBox("Chưa có dữ liệu"),
                    new javafx.scene.control.Label("Chọn một phiên để xem chi tiết."));
            return;
        }

        com.biddingapp.model.Product product = product(auction);
        User seller = store.userById(product.getSellerId()).orElse(null);
        ListView<String> bidHistory = new ListView<>();
        bidHistory.setPrefHeight(140);
        bidHistory.getItems().setAll(store.bids().stream()
                .filter(b -> b.getAuctionId().equals(auction.getId()))
                .sorted(Comparator.comparing(Bid::getCreatedAt).reversed())
                .map(b -> userName(b.getBidderId()) + " - " + ModernUI.money(b.getAmount()) + " - " + ModernUI.dateTime(b.getCreatedAt()))
                .toList());
        ListView<String> bidders = new ListView<>();
        bidders.setPrefHeight(90);
        bidders.getItems().setAll(store.bids().stream()
                .filter(b -> b.getAuctionId().equals(auction.getId()))
                .sorted(Comparator.comparing(Bid::getCreatedAt).reversed())
                .map(b -> userName(b.getBidderId()))
                .distinct()
                .toList());

        Button approve = ModernUI.primaryButton("Duyệt đăng");
        approve.setOnAction(event -> runAction(() -> {
            if (Launcher.socketClient != null) {
                Launcher.socketClient.sendCommand("APPROVE", "auctionId", auction.getId());
            }
        }));
        Button reject = ModernUI.dangerButton("Từ chối");
        reject.setOnAction(event -> {
            TextInputDialog dialog = new TextInputDialog("Thông tin sản phẩm chưa đủ điều kiện.");
            dialog.setTitle("Từ chối sản phẩm");
            dialog.setHeaderText("Nhập lý do từ chối");
            dialog.showAndWait().ifPresent(reason -> runAction(() -> {
                if (Launcher.socketClient != null) {
                    Launcher.socketClient.sendCommand("REJECT", "auctionId", auction.getId(), "reason", reason);
                }
            }));
        });
        Button cancel = ModernUI.dangerButton("Hủy phiên");
        cancel.setOnAction(event -> runAction(() -> {
            if (Launcher.socketClient != null) {
                Launcher.socketClient.sendCommand("REJECT", "auctionId", auction.getId(), "reason", "Admin huy phien.");
            }
        }));
        Button lock = ModernUI.secondaryButton("Khóa sản phẩm");
        lock.setOnAction(event -> {
            product.setStatus(DomainEnums.ProductStatus.CANCELLED);
            auction.setStatus(DomainEnums.AuctionStatus.CANCELLED);
            log("LOCK_PRODUCT", "Khóa sản phẩm " + product.getName());
            refreshVisible();
        });
        Button warnSeller = ModernUI.secondaryButton("Cảnh báo Seller");
        warnSeller.setOnAction(event -> {
            notificationService.notifyUser(product.getSellerId(), "Cảnh báo từ Admin", "Vui lòng kiểm tra phiên " + product.getName(),
                    DomainEnums.NotificationType.SYSTEM);
            log("WARN_SELLER", product.getName());
            showInfo("Đã gửi cảnh báo", "Seller đã nhận thông báo.");
        });

        auctionDetail.getChildren().addAll(title, ModernUI.imageBox(product.getImage()),
                new javafx.scene.control.Label("Sản phẩm: " + product.getName()),
                new javafx.scene.control.Label("Mô tả: " + product.getDescription()),
                new javafx.scene.control.Label("Loại domain: " + domainItemCategory(product, auction)),
                new javafx.scene.control.Label("Seller: " + (seller == null ? "--" : seller.getFullName())
                        + " (" + domainUserRole(seller) + ")"),
                new javafx.scene.control.Label("Email: " + (seller == null ? "--" : seller.getEmail())),
                new javafx.scene.control.Label("Giá hiện tại: " + ModernUI.money(auction.getCurrentPrice())),
                new javafx.scene.control.Label("Người dẫn đầu: " + leaderName(auction)),
                new javafx.scene.control.Label("Người thắng: " + (auction.getWinnerId() == null ? "--" : userName(auction.getWinnerId()))),
                new javafx.scene.control.Label("Lịch sử bid"), bidHistory,
                approve, reject, cancel, lock, warnSeller);
        int historyIndex = auctionDetail.getChildren().indexOf(bidHistory);
        if (historyIndex >= 0) {
            auctionDetail.getChildren().add(historyIndex - 1, bidders);
            auctionDetail.getChildren().add(historyIndex - 1, new javafx.scene.control.Label("Nguoi tham gia tra gia"));
            auctionDetail.getChildren().add(historyIndex - 1, new javafx.scene.control.Label("So nguoi tham gia: " + bidders.getItems().size()));
        }
    }

    private void refreshVisible() {
        auctionService.refreshAuctionStatuses();
        if (auctionTable != null) refreshAuctionTable();
        if (auctionGrid != null) refreshAuctionCards();
        if (userTable != null) userTable.refresh();
        if (orderTable != null) orderTable.refresh();
        if (reportTable != null) reportTable.refresh();
        if (resultGrid != null) refreshResultGrid();
        if (walletGrid != null) refreshWalletGrid();
    }

    private void refreshAuctionTable() {
        auctionTable.setItems(FXCollections.observableArrayList(store.auctions().stream()
                .sorted(Comparator.comparing((Auction a) -> priority(a.getStatus())).thenComparing(Auction::getEndTime))
                .toList()));
        auctionTable.refresh();
    }

    private void refreshAuctionCards() {
        if (auctionGrid == null) {
            return;
        }
        List<Auction> auctions = sortedAuctions();
        Auction selected = selectedAuctionId == null ? null : auctions.stream()
                .filter(a -> a.getId().equals(selectedAuctionId))
                .findFirst()
                .orElse(null);
        if (selected == null) {
            selectedAuctionId = auctions.isEmpty() ? null : auctions.get(0).getId();
            selected = auctions.isEmpty() ? null : auctions.get(0);
        }

        auctionGrid.getChildren().clear();
        if (auctions.isEmpty()) {
            VBox empty = emptyCardsState("Chưa có phiên đấu giá", "Sản phẩm chờ duyệt và phiên realtime sẽ hiển thị tại đây.");
            auctionGrid.getChildren().add(empty);
        } else {
            for (Auction auction : auctions) {
                auctionGrid.getChildren().add(adminAuctionCard(auction));
            }
        }
        updateAuctionDetail(selected);
    }

    private List<Auction> sortedAuctions() {
        return store.auctions().stream()
                .sorted(Comparator.comparing((Auction a) -> priority(a.getStatus())).thenComparing(Auction::getEndTime))
                .toList();
    }

    private VBox adminAuctionCard(Auction auction) {
        com.biddingapp.model.Product product = product(auction);
        VBox card = new VBox(10);
        card.getStyleClass().add("auction-card");
        if (auction.getId().equals(selectedAuctionId)) {
            card.getStyleClass().add("auction-card-selected");
        }
        card.setPrefWidth(300);
        card.setMinHeight(342);
        card.setOnMouseClicked(event -> {
            selectedAuctionId = auction.getId();
            refreshAuctionCards();
        });

        StackPane image = ModernUI.imageBox(product.getImage());
        image.setPrefSize(270, 170);
        image.setMinSize(270, 170);

        Label name = new Label(product.getName());
        name.getStyleClass().add("auction-card-title");
        name.setWrapText(true);
        name.setMinHeight(42);

        Label status = new Label(ModernUI.statusText(auction.getStatus()));
        status.getStyleClass().addAll("badge", adminStatusTone(auction.getStatus()));

        HBox priceRow = new HBox(10,
                cardMetric("Giá hiện tại", ModernUI.money(auction.getCurrentPrice())),
                cardMetric("Bid", String.valueOf(store.bidCount(auction.getId()))));
        HBox.setHgrow(priceRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(priceRow.getChildren().get(1), Priority.ALWAYS);

        HBox metaRow = new HBox(10,
                cardMetric("Seller", userName(product.getSellerId())),
                cardMetric("Còn lại", ModernUI.auctionTimeLeft(auction)));
        HBox.setHgrow(metaRow.getChildren().get(0), Priority.ALWAYS);
        HBox.setHgrow(metaRow.getChildren().get(1), Priority.ALWAYS);

        card.getChildren().addAll(image, name, status, priceRow, metaRow);
        return card;
    }

    private String adminStatusTone(DomainEnums.AuctionStatus status) {
        return switch (status) {
            case ACTIVE -> "badge-success";
            case PENDING_APPROVAL, APPROVED, AWAITING_PAYMENT -> "badge-warning";
            case CANCELLED, REJECTED, DISPUTED -> "badge-danger";
            default -> "badge-muted";
        };
    }

    private VBox cardMetric(String label, String value) {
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

    private VBox emptyCardsState(String title, String description) {
        VBox empty = new VBox(8);
        empty.getStyleClass().add("empty-state");
        empty.setAlignment(Pos.CENTER);
        empty.setPrefWidth(760);
        Label titleNode = new Label(title);
        titleNode.getStyleClass().add("empty-title");
        Label descriptionNode = new Label(description);
        descriptionNode.getStyleClass().add("muted");
        empty.getChildren().addAll(titleNode, descriptionNode);
        return empty;
    }

    private int priority(DomainEnums.AuctionStatus status) {
        return switch (status) {
            case PENDING_APPROVAL -> 0;
            case ACTIVE -> 1;
            case APPROVED -> 2;
            default -> 3;
        };
    }

    private void selectedUserAction(java.util.function.Consumer<User> action) {
        User user = userTable.getSelectionModel().getSelectedItem();
        if (user == null) {
            showInfo("Thong bao", "Vui long chon nguoi dung.");
            return;
        }
        action.accept(user);
    }

    private void selectedOrderAction(java.util.function.Consumer<Order> action) {
        Order order = orderTable.getSelectionModel().getSelectedItem();
        if (order == null) {
            showInfo("Thong bao", "Vui long chon giao dich.");
            return;
        }
        action.accept(order);
    }

    private void selectedReportAction(java.util.function.Consumer<Report> action) {
        Report report = reportTable.getSelectionModel().getSelectedItem();
        if (report == null) {
            showInfo("Thong bao", "Vui long chon bao cao.");
            return;
        }
        action.accept(report);
    }

    private long joinedAuctions(User user) {
        return store.bids().stream().filter(b -> b.getBidderId().equals(user.getId())).map(Bid::getAuctionId).distinct().count();
    }

    private long userOrders(User user) {
        return store.orders().stream().filter(o -> o.getBuyerId().equals(user.getId()) || o.getSellerId().equals(user.getId())).count();
    }

    private com.biddingapp.model.Product product(Auction auction) {
        return store.productById(auction.getProductId()).orElseThrow();
    }

    private String productName(Auction auction) {
        return product(auction).getName();
    }

    private String categoryName(com.biddingapp.model.Product product) {
        return store.categoryById(product.getCategoryId()).map(Category::getName).orElse("--");
    }

    private String domainItemCategory(com.biddingapp.model.Product product, Auction auction) {
        return DomainMapper.domainItemCategory(product, auction, categoryName(product));
    }

    private String domainUserRole(User user) {
        if (user == null) {
            return "--";
        }
        return DomainMapper.domainRoleText(user,
                store.walletByUserId(user.getId()).map(Wallet::getBalance).orElse(0L));
    }

    private String leaderName(Auction auction) {
        return auction.getLeadingBidderId() == null ? "--" : userName(auction.getLeadingBidderId());
    }

    private String userName(String userId) {
        return userId == null ? "--" : store.userById(userId).map(User::getFullName).orElse("--");
    }

    private String orderProductName(Order order) {
        return store.auctionById(order.getAuctionId()).map(this::productName).orElse("--");
    }

    private void log(String action, String description) {
        store.adminLogs().add(0, new AdminLog(store.nextId("log"), currentUserId(), action, description, LocalDateTime.now()));
    }

    private void runAction(Runnable runnable) {
        try {
            runnable.run();
            refreshVisible();
            showInfo("Thanh cong", "Da cap nhat he thong.");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private ScrollPane wrap(Node content) {
        return ModernUI.scroll(content);
    }

    private String displayName(String fallback) {
        return Launcher.currentUsername == null || Launcher.currentUsername.isBlank()
                ? fallback
                : Launcher.currentUsername;
    }

    private void showInfo(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void showError(String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Loi");
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    public void onNewProductAdded(String productId, String auctionId, String name, String price, String time,
                                  String image, boolean approved,
                                  long bidStep, String seller, String status, long buyNowPrice,
                                  String categoryId, String categoryName, String description, String condition,
                                  String shippingInfo, String buyerNote) {
        Platform.runLater(() -> {
            store.upsertSocketAuction(productId, auctionId, name, parseLong(price), parseInt(time), image,
                    approved, bidStep, seller, status, buyNowPrice, categoryId, categoryName, description, condition,
                    shippingInfo, buyerNote);
            notificationService.notifyAdmins("Sản phẩm mới từ server", name + " của " + seller,
                    DomainEnums.NotificationType.PRODUCT);
            refreshVisible();
        });
    }

    public void onNewBidReceived(String bidder, long amount, String product) {
        Platform.runLater(() -> {
            store.recordSocketBid(product, amount, bidder, null);
            notificationService.notifyAdmins("Bid mới", bidder + " bid " + ModernUI.money(amount) + " cho " + product,
                    DomainEnums.NotificationType.BID);
            refreshVisible();
        });
    }

    public void syncStats(long revenue, int users) {
        Platform.runLater(() -> {
            this.onlineUsers = users;
            showDashboard();
        });
    }

    public void onProductApproved(String name) {
        Platform.runLater(() -> {
            store.approveByProductName(name);
            refreshVisible();
        });
    }

    public void onTimeUpdate(String name, int remainingSeconds) {
        Platform.runLater(() -> {
            store.updateRemainingSecondsByProductName(name, remainingSeconds);
            refreshVisible();
        });
    }

    public void onProductRemoved(String name) {
        Platform.runLater(() -> {
            store.removeByProductName(name);
            refreshVisible();
        });
    }

    public void onAuctionFinished(String prodName, String winner, String phone, String address, long amount, String img,
                                  String orderId) {
        Platform.runLater(() -> {
            if (hasNoWinner(winner)) {
                store.recordAuctionNoSale(prodName);
                notificationService.notifyAdmins("Phien ket thuc khong co bid",
                        prodName + " da ket thuc, khong co ai tra gia. San pham khong ban duoc.",
                        DomainEnums.NotificationType.AUCTION);
                refreshVisible();
                return;
            }
            store.recordAuctionFinished(prodName, winner, phone, address, amount, orderId);
            notificationService.notifyAdmins("Phiên đã kết thúc",
                    prodName + " có người thắng " + winner + " với giá " + ModernUI.money(amount),
                    DomainEnums.NotificationType.AUCTION);
            refreshVisible();
        });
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

    public void onServerError(String message) {
        Platform.runLater(() -> showError(message));
    }

    private boolean hasNoWinner(String winner) {
        return winner == null || winner.isBlank()
                || winner.equalsIgnoreCase("Khong co ai")
                || winner.equalsIgnoreCase("Không có ai");
    }

    private long parseLong(String value) {
        try {
            return Long.parseLong(value.replaceAll("[^0-9]", ""));
        } catch (Exception ignored) {
            return 0;
        }
    }

    private <T extends Enum<T>> T parseEnum(Class<T> enumType, String value, T fallback) {
        try {
            return Enum.valueOf(enumType, value);
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private int parseInt(String value) {
        return (int) parseLong(value);
    }

    private String currentUserId() {
        return Launcher.currentUserId == null || Launcher.currentUserId.isBlank()
                ? ModernUI.ADMIN_ID
                : Launcher.currentUserId;
    }
}

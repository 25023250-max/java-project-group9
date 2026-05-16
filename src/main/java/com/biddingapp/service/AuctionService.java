package com.biddingapp.service;

import com.biddingapp.model.Auction;
import com.biddingapp.model.Bid;
import com.biddingapp.model.Category;
import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.User;

import java.time.Duration;
import java.time.LocalDateTime;

public class AuctionService {
    private final DemoDataStore store = DemoDataStore.getInstance();
    private final WalletService walletService = new WalletService();
    private final NotificationService notificationService = new NotificationService();
    private final OrderService orderService = new OrderService();

    public synchronized Auction createProductAndAuction(String sellerId, Category category, String name,
                                                        String description, String condition, long startPrice,
                                                        long minStep, Long buyNowPrice, LocalDateTime startTime,
                                                        LocalDateTime endTime, String image, String shippingInfo,
                                                        String buyerNote) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Tên sản phẩm không được rỗng.");
        }
        if (startPrice <= 0 || minStep <= 0) {
            throw new IllegalArgumentException("Giá khởi điểm và bước giá phải lớn hơn 0.");
        }
        if (endTime == null || startTime == null || !endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("Thời gian kết thúc phải sau thời gian bắt đầu.");
        }
        if (image == null || image.isBlank()) {
            throw new IllegalArgumentException("Vui lòng chọn ảnh sản phẩm.");
        }
        Category productCategory = category == null
                ? store.categories().stream().findFirst().orElseThrow(() -> new IllegalArgumentException("Chưa có danh mục mặc định."))
                : category;

        String productId = store.nextId("p");
        com.biddingapp.model.Product product = new com.biddingapp.model.Product(productId, sellerId, productCategory.getId(),
                name, description == null ? "" : description, image, condition, DomainEnums.ProductStatus.PENDING_APPROVAL, buyNowPrice,
                shippingInfo, buyerNote, LocalDateTime.now());
        Auction auction = new Auction(store.nextId("a"), productId, startPrice, startPrice, minStep, startTime,
                endTime, DomainEnums.AuctionStatus.PENDING_APPROVAL, null, null, LocalDateTime.now());

        store.products().add(0, product);
        store.auctions().add(0, auction);
        notificationService.notifyAdmins("Sản phẩm mới chờ duyệt", name + " vừa được Seller gửi lên.",
                DomainEnums.NotificationType.PRODUCT);
        notificationService.notifyUser(sellerId, "Đã gửi sản phẩm chờ duyệt",
                name + " đang ở trạng thái chờ admin duyệt.", DomainEnums.NotificationType.PRODUCT);
        return auction;
    }

    public synchronized void approveAuction(String adminId, String auctionId) {
        Auction auction = auction(auctionId);
        com.biddingapp.model.Product product = product(auction);
        long durationSeconds = Math.max(Duration.between(auction.getStartTime(), auction.getEndTime()).getSeconds(), 60);
        LocalDateTime now = LocalDateTime.now();
        auction.setStartTime(now);
        auction.setEndTime(now.plusSeconds(durationSeconds));
        auction.setStatus(DomainEnums.AuctionStatus.ACTIVE);
        product.setStatus(DomainEnums.ProductStatus.ACTIVE);
        store.adminLogs().add(new com.biddingapp.model.AdminLog(store.nextId("log"), adminId, "APPROVE_PRODUCT",
                "Duyệt sản phẩm " + product.getName(), LocalDateTime.now()));
        notificationService.notifyUser(product.getSellerId(), "Sản phẩm đã được duyệt",
                product.getName() + " đã sẵn sàng lên sàn.", DomainEnums.NotificationType.PRODUCT);
    }

    public synchronized void rejectAuction(String adminId, String auctionId, String reason) {
        Auction auction = auction(auctionId);
        com.biddingapp.model.Product product = product(auction);
        auction.setStatus(DomainEnums.AuctionStatus.REJECTED);
        product.setStatus(DomainEnums.ProductStatus.REJECTED);
        store.adminLogs().add(new com.biddingapp.model.AdminLog(store.nextId("log"), adminId, "REJECT_PRODUCT",
                "Từ chối " + product.getName() + ": " + reason, LocalDateTime.now()));
        notificationService.notifyUser(product.getSellerId(), "Sản phẩm bị từ chối",
                reason, DomainEnums.NotificationType.PRODUCT);
    }

    public synchronized void cancelAuction(String adminId, String auctionId, String reason) {
        Auction auction = auction(auctionId);
        com.biddingapp.model.Product product = product(auction);
        if (auction.getLeadingBidderId() != null) {
            walletService.releaseHold(auction.getLeadingBidderId(), auction.getCurrentPrice(),
                    "Hoàn tiền do hủy phiên " + product.getName());
        }
        auction.setStatus(DomainEnums.AuctionStatus.CANCELLED);
        product.setStatus(DomainEnums.ProductStatus.CANCELLED);
        store.adminLogs().add(new com.biddingapp.model.AdminLog(store.nextId("log"), adminId, "CANCEL_AUCTION",
                reason, LocalDateTime.now()));
        notificationService.notifyUser(product.getSellerId(), "Phiên đấu giá bị hủy", reason,
                DomainEnums.NotificationType.AUCTION);
    }

    public synchronized Bid placeBid(String bidderId, String auctionId, long amount) {
        refreshAuctionStatuses();
        Auction auction = auction(auctionId);
        com.biddingapp.model.Product product = product(auction);
        User bidder = store.userById(bidderId).orElseThrow(() -> new IllegalArgumentException("Bidder không tồn tại."));

        if (bidder.getStatus() == DomainEnums.UserStatus.LOCKED) {
            throw new IllegalArgumentException("Tài khoản bị khóa không thể bid.");
        }
        if (product.getSellerId().equals(bidderId)) {
            throw new IllegalArgumentException("Seller không được bid sản phẩm của chính mình.");
        }
        if (auction.getStatus() != DomainEnums.AuctionStatus.ACTIVE) {
            throw new IllegalArgumentException("Phiên đấu giá không hoạt động.");
        }
        if (!LocalDateTime.now().isBefore(auction.getEndTime())) {
            throw new IllegalArgumentException("Phiên đã hết thời gian.");
        }
        if (amount < auction.getCurrentPrice() + auction.getMinStep()) {
            throw new IllegalArgumentException("Giá mới phải lớn hơn giá hiện tại tối thiểu một bước giá.");
        }
        boolean spamBid = store.bids().stream()
                .filter(bid -> bid.getBidderId().equals(bidderId) && bid.getAuctionId().equals(auctionId))
                .anyMatch(bid -> Duration.between(bid.getCreatedAt(), LocalDateTime.now()).getSeconds() < 3);
        if (spamBid) {
            throw new IllegalArgumentException("Bạn đang bid quá nhanh, vui lòng đợi vài giây.");
        }

        String previousLeader = auction.getLeadingBidderId();
        long previousPrice = auction.getCurrentPrice();
        if (previousLeader != null) {
            walletService.releaseHold(previousLeader, previousPrice, "Hoàn tiền do bị vượt giá: " + product.getName());
            notificationService.notifyUser(previousLeader, "Bạn đã bị vượt giá",
                    product.getName() + " có giá mới " + amount, DomainEnums.NotificationType.BID);
        }
        walletService.holdBid(bidderId, amount, "Tạm giữ bid cho " + product.getName());

        Bid bid = new Bid(store.nextId("b"), auctionId, bidderId, amount, LocalDateTime.now());
        store.bids().add(0, bid);
        auction.setCurrentPrice(amount);
        auction.setLeadingBidderId(bidderId);
        notificationService.notifyUser(product.getSellerId(), "Có người vừa bid",
                bidder.getFullName() + " bid " + amount + " cho " + product.getName(), DomainEnums.NotificationType.BID);
        notificationService.notifyUser(bidderId, "Đặt giá thành công",
                "Bạn đang dẫn đầu phiên " + product.getName(), DomainEnums.NotificationType.BID);
        return bid;
    }

    public synchronized void refreshAuctionStatuses() {
        LocalDateTime now = LocalDateTime.now();
        for (Auction auction : store.auctions()) {
            com.biddingapp.model.Product product = product(auction);
            if (auction.getStatus() == DomainEnums.AuctionStatus.APPROVED && !now.isBefore(auction.getStartTime())) {
                auction.setStatus(DomainEnums.AuctionStatus.ACTIVE);
                product.setStatus(DomainEnums.ProductStatus.ACTIVE);
            }
            if (auction.getStatus() == DomainEnums.AuctionStatus.ACTIVE && !now.isBefore(auction.getEndTime())) {
                finishAuction(auction);
            }
            if (auction.getStatus() == DomainEnums.AuctionStatus.ENDED
                    && auction.getWinnerId() == null
                    && store.highestBid(auction.getId()).isPresent()) {
                finishAuction(auction);
            }
        }
    }

    public synchronized void finishAuction(Auction auction) {
        com.biddingapp.model.Product product = product(auction);
        store.highestBid(auction.getId()).ifPresentOrElse(highest -> {
            auction.setWinnerId(highest.getBidderId());
            auction.setLeadingBidderId(highest.getBidderId());
            auction.setCurrentPrice(highest.getAmount());
            auction.setStatus(DomainEnums.AuctionStatus.AWAITING_PAYMENT);
            product.setStatus(DomainEnums.ProductStatus.ENDED);
            orderService.createOrderForAuction(auction);
        }, () -> {
            auction.setStatus(DomainEnums.AuctionStatus.ENDED);
            product.setStatus(DomainEnums.ProductStatus.ENDED);
            notificationService.notifyUser(product.getSellerId(), "Phiên kết thúc không có bid",
                    product.getName() + " đã kết thúc nhưng chưa có bid hợp lệ.", DomainEnums.NotificationType.AUCTION);
        });
    }

    private Auction auction(String auctionId) {
        return store.auctionById(auctionId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiên đấu giá."));
    }

    private com.biddingapp.model.Product product(Auction auction) {
        return store.productById(auction.getProductId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm."));
    }
}

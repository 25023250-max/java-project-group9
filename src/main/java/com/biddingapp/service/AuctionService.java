package com.biddingapp.service;

import com.biddingapp.database.DatabaseSettings;
import com.biddingapp.database.DatabaseStore;
import com.biddingapp.model.AdminLog;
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
            throw new IllegalArgumentException("Ten san pham khong duoc rong.");
        }
        String cleanName = name.trim();
        if (startPrice <= 0 || minStep <= 0) {
            throw new IllegalArgumentException("Gia khoi diem va buoc gia phai lon hon 0.");
        }
        if (endTime == null || startTime == null || !endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("Thoi gian ket thuc phai sau thoi gian bat dau.");
        }
        if (image == null || image.isBlank()) {
            throw new IllegalArgumentException("Vui long chon anh san pham.");
        }

        Category productCategory = category == null
                ? store.categories().stream().findFirst().orElseThrow(() -> new IllegalArgumentException("Chua co danh muc mac dinh."))
                : category;
        persistCategory(productCategory);

        var existingProduct = store.products().stream()
                .filter(product -> product.getSellerId().equals(sellerId))
                .filter(product -> product.getName().trim().equalsIgnoreCase(cleanName))
                .filter(product -> store.auctionByProductId(product.getId())
                        .map(auction -> auction.getStatus() == DomainEnums.AuctionStatus.PENDING_APPROVAL
                                || auction.getStatus() == DomainEnums.AuctionStatus.REJECTED
                                || auction.getStatus() == DomainEnums.AuctionStatus.CANCELLED)
                        .orElse(false))
                .findFirst();
        if (existingProduct.isPresent()) {
            com.biddingapp.model.Product product = existingProduct.get();
            Auction auction = store.auctionByProductId(product.getId()).orElseThrow();
            product.setName(cleanName);
            product.setCategoryId(productCategory.getId());
            product.setDescription(description == null ? "" : description);
            product.setCondition(condition);
            product.setImage(image);
            product.setStatus(DomainEnums.ProductStatus.PENDING_APPROVAL);
            product.setBuyNowPrice(buyNowPrice);
            product.setShippingInfo(shippingInfo);
            product.setBuyerNote(buyerNote);
            auction.setStartPrice(startPrice);
            auction.setCurrentPrice(startPrice);
            auction.setMinStep(minStep);
            auction.setStartTime(startTime);
            auction.setEndTime(endTime);
            auction.setStatus(DomainEnums.AuctionStatus.PENDING_APPROVAL);
            persistProduct(product);
            persistAuction(auction);
            return auction;
        }

        String productId = store.nextId("p");
        com.biddingapp.model.Product product = new com.biddingapp.model.Product(productId, sellerId, productCategory.getId(),
                cleanName, description == null ? "" : description, image, condition,
                DomainEnums.ProductStatus.PENDING_APPROVAL, buyNowPrice, shippingInfo, buyerNote, LocalDateTime.now());
        Auction auction = new Auction(store.nextId("a"), productId, startPrice, startPrice, minStep, startTime,
                endTime, DomainEnums.AuctionStatus.PENDING_APPROVAL, null, null, LocalDateTime.now());

        persistProduct(product);
        try {
            persistAuction(auction);
        } catch (RuntimeException e) {
            deleteProduct(product.getId());
            throw e;
        }
        store.products().add(0, product);
        store.auctions().add(0, auction);
        notificationService.notifyAdmins("San pham moi cho duyet", cleanName + " vua duoc Seller gui len.",
                DomainEnums.NotificationType.PRODUCT);
        notificationService.notifyUser(sellerId, "Da gui san pham cho duyet",
                cleanName + " dang o trang thai cho admin duyet.", DomainEnums.NotificationType.PRODUCT);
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
        persistProduct(product);
        persistAuction(auction);
        addAdminLog(adminId, "APPROVE_PRODUCT", "Duyet san pham " + product.getName());
        notificationService.notifyUser(product.getSellerId(), "San pham da duoc duyet",
                product.getName() + " da san sang len san.", DomainEnums.NotificationType.PRODUCT);
    }

    public synchronized void rejectAuction(String adminId, String auctionId, String reason) {
        Auction auction = auction(auctionId);
        com.biddingapp.model.Product product = product(auction);
        auction.setStatus(DomainEnums.AuctionStatus.REJECTED);
        product.setStatus(DomainEnums.ProductStatus.REJECTED);
        persistProduct(product);
        persistAuction(auction);
        addAdminLog(adminId, "REJECT_PRODUCT", "Tu choi " + product.getName() + ": " + reason);
        notificationService.notifyUser(product.getSellerId(), "San pham bi tu choi",
                reason, DomainEnums.NotificationType.PRODUCT);
    }

    public synchronized void cancelAuction(String adminId, String auctionId, String reason) {
        Auction auction = auction(auctionId);
        com.biddingapp.model.Product product = product(auction);
        if (auction.getLeadingBidderId() != null) {
            walletService.releaseHold(auction.getLeadingBidderId(), auction.getCurrentPrice(),
                    "Hoan tien do huy phien " + product.getName());
        }
        auction.setStatus(DomainEnums.AuctionStatus.CANCELLED);
        product.setStatus(DomainEnums.ProductStatus.CANCELLED);
        persistProduct(product);
        persistAuction(auction);
        addAdminLog(adminId, "CANCEL_AUCTION", reason);
        notificationService.notifyUser(product.getSellerId(), "Phien dau gia bi huy", reason,
                DomainEnums.NotificationType.AUCTION);
    }

    public synchronized Bid placeBid(String bidderId, String auctionId, long amount) {
        refreshAuctionStatuses();
        Auction auction = auction(auctionId);
        com.biddingapp.model.Product product = product(auction);
        User bidder = store.userById(bidderId).orElseThrow(() -> new IllegalArgumentException("Bidder khong ton tai."));

        if (bidder.getStatus() == DomainEnums.UserStatus.LOCKED) {
            throw new IllegalArgumentException("Tai khoan bi khoa khong the bid.");
        }
        if (product.getSellerId().equals(bidderId)) {
            throw new IllegalArgumentException("Seller khong duoc bid san pham cua chinh minh.");
        }
        if (auction.getStatus() != DomainEnums.AuctionStatus.ACTIVE) {
            throw new IllegalArgumentException("Phien dau gia khong hoat dong.");
        }
        if (!LocalDateTime.now().isBefore(auction.getEndTime())) {
            throw new IllegalArgumentException("Phien da het thoi gian.");
        }
        if (amount < auction.getCurrentPrice() + auction.getMinStep()) {
            throw new IllegalArgumentException("Gia moi phai lon hon gia hien tai toi thieu mot buoc gia.");
        }

        boolean spamBid = store.bids().stream()
                .filter(bid -> bid.getBidderId().equals(bidderId) && bid.getAuctionId().equals(auctionId))
                .anyMatch(bid -> Duration.between(bid.getCreatedAt(), LocalDateTime.now()).getSeconds() < 3);
        if (spamBid) {
            throw new IllegalArgumentException("Ban dang bid qua nhanh, vui long doi vai giay.");
        }

        String previousLeader = auction.getLeadingBidderId();
        long previousPrice = auction.getCurrentPrice();
        if (previousLeader != null) {
            walletService.releaseHold(previousLeader, previousPrice, "Hoan tien do bi vuot gia: " + product.getName());
            notificationService.notifyUser(previousLeader, "Bi vuot gia - " + product.getName(),
                    "Cuoc dau gia (san pham " + product.getName() + ") vua co gia moi "
                            + amount + ". Ban khong con dan dau phien nay.",
                    DomainEnums.NotificationType.BID);
        }
        walletService.holdBid(bidderId, amount, "Tam giu bid cho " + product.getName());

        Bid bid = new Bid(store.nextId("b"), auctionId, bidderId, amount, LocalDateTime.now());
        store.bids().add(0, bid);
        auction.setCurrentPrice(amount);
        auction.setLeadingBidderId(bidderId);
        persistBid(bid);
        persistAuction(auction);
        notificationService.notifyUser(product.getSellerId(), "Co nguoi vua bid",
                bidder.getFullName() + " bid " + amount + " cho " + product.getName(), DomainEnums.NotificationType.BID);
        notificationService.notifyUser(bidderId, "Dang dan dau - " + product.getName(),
                "Ban dang dan dau cuoc dau gia (san pham " + product.getName()
                        + ") voi muc gia " + amount + ".",
                DomainEnums.NotificationType.BID);
        if (product.getBuyNowPrice() != null && amount >= product.getBuyNowPrice()) {
            finishAuction(auction);
        }
        return bid;
    }

    public synchronized void refreshAuctionStatuses() {
        LocalDateTime now = LocalDateTime.now();
        for (Auction auction : store.auctions()) {
            com.biddingapp.model.Product product = product(auction);
            if (auction.getStatus() == DomainEnums.AuctionStatus.APPROVED && !now.isBefore(auction.getStartTime())) {
                auction.setStatus(DomainEnums.AuctionStatus.ACTIVE);
                product.setStatus(DomainEnums.ProductStatus.ACTIVE);
                persistProduct(product);
                persistAuction(auction);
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
            persistProduct(product);
            persistAuction(auction);
            orderService.createOrderForAuction(auction);
        }, () -> {
            auction.setStatus(DomainEnums.AuctionStatus.ENDED);
            product.setStatus(DomainEnums.ProductStatus.UNSOLD);
            persistProduct(product);
            persistAuction(auction);
            notificationService.notifyUser(product.getSellerId(), "Phien ket thuc khong co bid",
                    product.getName() + " da ket thuc, khong co ai tra gia. San pham khong ban duoc.",
                    DomainEnums.NotificationType.AUCTION);
        });
    }

    private Auction auction(String auctionId) {
        return store.auctionById(auctionId)
                .orElseThrow(() -> new IllegalArgumentException("Khong tim thay phien dau gia."));
    }

    private com.biddingapp.model.Product product(Auction auction) {
        return store.productById(auction.getProductId())
                .orElseThrow(() -> new IllegalArgumentException("Khong tim thay san pham."));
    }

    private void persistProduct(com.biddingapp.model.Product product) {
        if (DatabaseSettings.isEnabled()) {
            DatabaseStore.getInstance().products().save(product);
        }
    }

    private void persistCategory(Category category) {
        if (DatabaseSettings.isEnabled()) {
            DatabaseStore.getInstance().categories().save(category);
        }
    }

    private void deleteProduct(String productId) {
        if (DatabaseSettings.isEnabled()) {
            DatabaseStore.getInstance().products().deleteById(productId);
        }
    }

    private void persistAuction(Auction auction) {
        if (DatabaseSettings.isEnabled()) {
            DatabaseStore.getInstance().auctions().save(auction);
        }
    }

    private void persistBid(Bid bid) {
        if (DatabaseSettings.isEnabled()) {
            DatabaseStore.getInstance().bids().insert(bid);
        }
    }

    private void addAdminLog(String adminId, String action, String description) {
        AdminLog log = new AdminLog(store.nextId("log"), adminId, action, description, LocalDateTime.now());
        store.adminLogs().add(0, log);
        if (DatabaseSettings.isEnabled()) {
            DatabaseStore.getInstance().adminLogs().insert(log);
        }
    }
}

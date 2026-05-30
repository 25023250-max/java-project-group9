package com.biddingapp.service;

import com.biddingapp.database.DatabaseSettings;
import com.biddingapp.database.DatabaseStore;
import com.biddingapp.model.Auction;
import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.Order;
import com.biddingapp.model.Product;

import java.time.LocalDateTime;
import java.util.Optional;

public class OrderService {
    private final DemoDataStore store = DemoDataStore.getInstance();
    private final WalletService walletService = new WalletService();
    private final NotificationService notificationService = new NotificationService();

    public synchronized Order createOrderForAuction(Auction auction) {
        if (auction.getWinnerId() == null) {
            throw new IllegalArgumentException("Phien chua co nguoi thang.");
        }
        Optional<Order> existing = store.orders().stream()
                .filter(order -> order.getAuctionId().equals(auction.getId()))
                .findFirst();
        if (existing.isPresent()) {
            return existing.get();
        }

        com.biddingapp.model.Product product = store.productById(auction.getProductId()).orElseThrow();
        Order order = new Order(store.nextId("o"), auction.getId(), product.getSellerId(), auction.getWinnerId(),
                auction.getCurrentPrice(), DomainEnums.PaymentStatus.HELD, DomainEnums.ShippingStatus.WAITING,
                DomainEnums.OrderStatus.AWAITING_PAYMENT, LocalDateTime.now());
        store.orders().add(order);
        persistOrder(order);
        notificationService.notifyUser(product.getSellerId(), "Phien da co nguoi thang",
                product.getName() + " da ket thuc voi gia " + auction.getCurrentPrice(), DomainEnums.NotificationType.AUCTION);
        notificationService.notifyUser(auction.getWinnerId(), "Thang dau gia - " + product.getName(),
                "Ban da chien thang cuoc dau gia (san pham " + product.getName()
                        + "). Hay vao San pham cua ban de thanh toan.",
                DomainEnums.NotificationType.PAYMENT);
        return order;
    }

    public synchronized void payOrder(String orderId) {
        Order order = order(orderId);
        if (order.getOrderStatus() != DomainEnums.OrderStatus.AWAITING_PAYMENT) {
            throw new IllegalArgumentException("Don hang khong o trang thai cho thanh toan.");
        }
        walletService.capturePayment(order.getBuyerId(), order.getFinalPrice(), "Thanh toan don hang " + order.getId());
        order.setPaymentStatus(DomainEnums.PaymentStatus.PAID);
        order.setOrderStatus(DomainEnums.OrderStatus.PAID);
        persistOrder(order);
        notificationService.notifyUser(order.getSellerId(), "Nguoi mua da thanh toan",
                "Don " + order.getId() + " da san sang giao hang.", DomainEnums.NotificationType.PAYMENT);
    }

    public synchronized void markShipping(String orderId) {
        Order order = order(orderId);
        if (order.getPaymentStatus() != DomainEnums.PaymentStatus.PAID) {
            throw new IllegalArgumentException("Can thanh toan truoc khi giao hang.");
        }
        order.setShippingStatus(DomainEnums.ShippingStatus.SHIPPING);
        order.setOrderStatus(DomainEnums.OrderStatus.SHIPPING);
        persistOrder(order);
        notificationService.notifyUser(order.getBuyerId(), "Don hang dang duoc giao",
                "Seller da xac nhan giao hang cho don " + order.getId(), DomainEnums.NotificationType.SHIPPING);
    }

    public synchronized void confirmReceived(String orderId) {
        Order order = order(orderId);
        order.setShippingStatus(DomainEnums.ShippingStatus.RECEIVED);
        order.setOrderStatus(DomainEnums.OrderStatus.COMPLETED);
        persistOrder(order);
        notificationService.notifyUser(order.getSellerId(), "Giao dich hoan tat",
                "Buyer da xac nhan nhan hang cho don " + order.getId(), DomainEnums.NotificationType.SHIPPING);
    }

    public synchronized void dispute(String orderId, String reason) {
        Order order = order(orderId);
        order.setOrderStatus(DomainEnums.OrderStatus.DISPUTED);
        persistOrder(order);
        notificationService.notifyAdmins("Co tranh chap moi", reason, DomainEnums.NotificationType.REPORT);
    }

    public synchronized void cancelByBuyer(String orderId) {
        Order order = order(orderId);
        if (order.getOrderStatus() == DomainEnums.OrderStatus.COMPLETED) {
            throw new IllegalArgumentException("Don hang da hoan tat, khong the huy.");
        }
        if (order.getOrderStatus() == DomainEnums.OrderStatus.CANCELLED) {
            throw new IllegalArgumentException("Don hang nay da bi huy truoc do.");
        }

        // Hoàn tiền nếu buyer đã thanh toán
        if (order.getPaymentStatus() == DomainEnums.PaymentStatus.PAID) {
            walletService.refund(order.getBuyerId(), order.getFinalPrice(),
                    "Hoan tien do huy don " + order.getId());
            order.setPaymentStatus(DomainEnums.PaymentStatus.REFUNDED);
        }

        // Cập nhật trạng thái đơn hàng
        order.setOrderStatus(DomainEnums.OrderStatus.CANCELLED);
        order.setShippingStatus(DomainEnums.ShippingStatus.WAITING);
        persistOrder(order);

        // Cập nhật trạng thái auction + sản phẩm liên quan
        store.auctionById(order.getAuctionId()).ifPresent(auction -> {
            auction.setStatus(DomainEnums.AuctionStatus.CANCELLED);
            store.productById(auction.getProductId()).ifPresent(product -> {
                product.setStatus(DomainEnums.ProductStatus.CANCELLED);
                persistProduct(product);

                // Thông báo chi tiết cho seller
                String productName = product.getName();
                notificationService.notifyUser(
                        order.getSellerId(),
                        "\u26a0\ufe0f Don hang bi huy - " + productName,
                        "Nguoi mua da huy don hang san pham [" + productName + "]. " +
                        "San pham nay hien KHONG the ban duoc, KHONG the xac nhan don hang " +
                        "va KHONG the giao hang. " +
                        "Trang thai don hang: DA HUY. " +
                        "Vui long dang lai san pham neu muon tiep tuc ban.",
                        DomainEnums.NotificationType.SYSTEM);
            });
            persistAuction(auction);
        });

        // Thông báo cho buyer
        notificationService.notifyUser(
                order.getBuyerId(),
                "Da huy don hang",
                "Don hang cua ban (" + order.getId() + ") da duoc huy thanh cong.",
                DomainEnums.NotificationType.SYSTEM);
    }

    private Order order(String orderId) {
        return store.orders().stream()
                .filter(order -> order.getId().equals(orderId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Khong tim thay don hang."));
    }

    private void persistOrder(Order order) {
        if (DatabaseSettings.isEnabled()) {
            DatabaseStore.getInstance().orders().save(order);
        }
    }

    private void persistProduct(Product product) {
        if (DatabaseSettings.isEnabled()) {
            DatabaseStore.getInstance().products().save(product);
        }
    }

    private void persistAuction(Auction auction) {
        if (DatabaseSettings.isEnabled()) {
            DatabaseStore.getInstance().auctions().save(auction);
        }
    }
}

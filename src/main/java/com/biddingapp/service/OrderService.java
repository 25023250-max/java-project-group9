package com.biddingapp.service;

import com.biddingapp.database.DatabaseSettings;
import com.biddingapp.database.DatabaseStore;
import com.biddingapp.model.Auction;
import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.Order;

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
        if (order.getPaymentStatus() == DomainEnums.PaymentStatus.PAID) {
            walletService.refund(order.getBuyerId(), order.getFinalPrice(), "Hoan tien do huy don " + order.getId());
            order.setPaymentStatus(DomainEnums.PaymentStatus.REFUNDED);
        }
        order.setOrderStatus(DomainEnums.OrderStatus.CANCELLED);
        persistOrder(order);
        notificationService.notifyUser(order.getSellerId(), "Nguoi mua da huy don",
                "Buyer khong tiep tuc mua don " + order.getId(), DomainEnums.NotificationType.SYSTEM);
        notificationService.notifyUser(order.getBuyerId(), "Da huy don hang",
                "Don " + order.getId() + " da duoc huy.", DomainEnums.NotificationType.SYSTEM);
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
}

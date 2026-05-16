package com.biddingapp.service;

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
            throw new IllegalArgumentException("Phiên chưa có người thắng.");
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
        notificationService.notifyUser(product.getSellerId(), "Phiên đã có người thắng",
                product.getName() + " đã kết thúc với giá " + auction.getCurrentPrice(), DomainEnums.NotificationType.AUCTION);
        notificationService.notifyUser(auction.getWinnerId(), "Bạn đã thắng đấu giá",
                "Hãy thanh toán đơn hàng " + product.getName(), DomainEnums.NotificationType.PAYMENT);
        return order;
    }

    public synchronized void payOrder(String orderId) {
        Order order = order(orderId);
        if (order.getOrderStatus() != DomainEnums.OrderStatus.AWAITING_PAYMENT) {
            throw new IllegalArgumentException("Đơn hàng không ở trạng thái chờ thanh toán.");
        }
        walletService.capturePayment(order.getBuyerId(), order.getFinalPrice(), "Thanh toán đơn hàng " + order.getId());
        order.setPaymentStatus(DomainEnums.PaymentStatus.PAID);
        order.setOrderStatus(DomainEnums.OrderStatus.PAID);
        notificationService.notifyUser(order.getSellerId(), "Người mua đã thanh toán",
                "Đơn " + order.getId() + " đã sẵn sàng giao hàng.", DomainEnums.NotificationType.PAYMENT);
    }

    public synchronized void markShipping(String orderId) {
        Order order = order(orderId);
        if (order.getPaymentStatus() != DomainEnums.PaymentStatus.PAID) {
            throw new IllegalArgumentException("Cần thanh toán trước khi giao hàng.");
        }
        order.setShippingStatus(DomainEnums.ShippingStatus.SHIPPING);
        order.setOrderStatus(DomainEnums.OrderStatus.SHIPPING);
        notificationService.notifyUser(order.getBuyerId(), "Đơn hàng đang được giao",
                "Seller đã xác nhận giao hàng cho đơn " + order.getId(), DomainEnums.NotificationType.SHIPPING);
    }

    public synchronized void confirmReceived(String orderId) {
        Order order = order(orderId);
        order.setShippingStatus(DomainEnums.ShippingStatus.RECEIVED);
        order.setOrderStatus(DomainEnums.OrderStatus.COMPLETED);
        notificationService.notifyUser(order.getSellerId(), "Giao dịch hoàn tất",
                "Buyer đã xác nhận nhận hàng cho đơn " + order.getId(), DomainEnums.NotificationType.SHIPPING);
    }

    public synchronized void dispute(String orderId, String reason) {
        Order order = order(orderId);
        order.setOrderStatus(DomainEnums.OrderStatus.DISPUTED);
        notificationService.notifyAdmins("Có tranh chấp mới", reason, DomainEnums.NotificationType.REPORT);
    }

    private Order order(String orderId) {
        return store.orders().stream()
                .filter(order -> order.getId().equals(orderId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng."));
    }
}

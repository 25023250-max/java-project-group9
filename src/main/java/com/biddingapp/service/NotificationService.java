package com.biddingapp.service;

import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.Notification;

import java.time.LocalDateTime;
import java.util.List;

public class NotificationService {
    private final DemoDataStore store = DemoDataStore.getInstance();

    public void notifyUser(String userId, String title, String content, DomainEnums.NotificationType type) {
        store.notifications().add(0, new Notification(store.nextId("nt"), userId, title, content, type,
                false, LocalDateTime.now()));
    }

    public void notifyAdmins(String title, String content, DomainEnums.NotificationType type) {
        store.users().stream()
                .filter(user -> user.getRole() == DomainEnums.Role.ADMIN)
                .forEach(user -> notifyUser(user.getId(), title, content, type));
    }

    public List<Notification> forUser(String userId) {
        return store.notifications().stream()
                .filter(notification -> notification.getUserId().equals(userId))
                .toList();
    }

    public long unreadCount(String userId) {
        return store.notifications().stream()
                .filter(notification -> notification.getUserId().equals(userId) && !notification.isRead())
                .count();
    }
}

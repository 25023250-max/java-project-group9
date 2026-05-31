package com.biddingapp.service;

import com.biddingapp.database.DatabaseSettings;
import com.biddingapp.database.DatabaseStore;
import com.biddingapp.client.state.ClientStateStore;
import com.biddingapp.model.DomainEnums;
import com.biddingapp.model.Notification;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

public class NotificationService {
    private final ClientStateStore store = ClientStateStore.getInstance();

    public void notifyUser(String userId, String title, String content, DomainEnums.NotificationType type) {
        Notification notification = new Notification(store.nextId("nt"), userId, title, content, type,
                false, LocalDateTime.now());
        store.notifications().add(0, notification);
        if (DatabaseSettings.isEnabled()) {
            DatabaseStore.getInstance().notifications().insert(notification);
        }
    }

    public void notifyAdmins(String title, String content, DomainEnums.NotificationType type) {
        store.users().stream()
                .filter(user -> user.getRole() == DomainEnums.Role.ADMIN)
                .forEach(user -> notifyUser(user.getId(), title, content, type));
    }

    public List<Notification> forUser(String userId) {
        return store.notifications().stream()
                .filter(notification -> notification.getUserId().equals(userId))
                .sorted(Comparator.comparing(Notification::getCreatedAt).reversed())
                .toList();
    }

    public long unreadCount(String userId) {
        return store.notifications().stream()
                .filter(notification -> notification.getUserId().equals(userId) && !notification.isRead())
                .count();
    }
}

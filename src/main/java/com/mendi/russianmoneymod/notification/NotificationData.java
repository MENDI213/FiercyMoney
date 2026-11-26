package com.mendi.russianmoneymod.notification;

public class NotificationData {
    private final String title;
    private final String subtitle;
    private final NotificationType type;
    private final int durationTicks;
    private final long createdAt;

    public NotificationData(String title, String subtitle, NotificationType type) {
        this(title, subtitle, type, 80);
    }

    public NotificationData(String title, String subtitle, NotificationType type, int durationTicks) {
        this.title = title != null ? title : "";
        this.subtitle = subtitle != null ? subtitle : "";
        this.type = type != null ? type : NotificationType.INFO;
        this.durationTicks = durationTicks > 0 ? durationTicks : 80;
        this.createdAt = System.currentTimeMillis();
    }

    public String getTitle() {
        return title;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public NotificationType getType() {
        return type;
    }

    public int getDurationTicks() {
        return durationTicks;
    }

    public long getCreatedAt() {
        return createdAt;
    }
}
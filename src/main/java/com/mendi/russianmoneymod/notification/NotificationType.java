package com.mendi.russianmoneymod.notification;

public enum NotificationType {
    INFO("📌", "§7"),
    SUCCESS("✅", "§a"),
    WARNING("⚠️", "§e"),
    ERROR("❌", "§c"),
    POLICE("👮", "§9"),
    CRIMINAL("🔪", "§4"),
    BANK("🏦", "§6"),
    CRYPTO("₿", "§b"),
    TAX("📋", "§5"),
    FACTION("⚔️", "§d"),
    MONEY("💰", "§a"),
    GIFT("🎁", "§6"),
    STAR("⭐", "§e"),
    HEART("❤️", "§c"),
    FIRE("🔥", "§6"),
    ROCKET("🚀", "§b"),
    CROWN("👑", "§6"),
    DIAMOND("💎", "§b"),
    LIGHTNING("⚡", "§e"),
    SKULL("💀", "§8"),
    GHOST("👻", "§f"),
    PARTY("🎉", "§d"),
    MUSIC("🎵", "§5"),
    GAME("🎮", "§a"),
    PVP("⚔️", "§c"),
    FARM("🌾", "§a"),
    MINING("⛏️", "§e"),
    BUILD("🏗️", "§6");

    private final String emoji;
    private final String color;

    NotificationType(String emoji, String color) {
        this.emoji = emoji;
        this.color = color;
    }

    public String getEmoji() {
        return emoji;
    }

    public String getColor() {
        return color;
    }
}
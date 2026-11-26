package com.mendi.russianmoneymod.police.search;

import java.util.UUID;

import com.mendi.russianmoneymod.police.entity.PoliceNPC;
import com.mendi.russianmoneymod.police.handcuff.HandcuffManager;
import net.minecraft.server.level.ServerPlayer;

/** Common server-side validation for the search system. Never trust the client packet. */
public final class SearchSecurity {
    public static final double MAX_DISTANCE = 5.0D;

    private SearchSecurity() {
    }

    public static boolean isPoliceOrAdmin(ServerPlayer player) {
        return player.hasPermissions(2) || PoliceNPC.isOnDuty(player);
    }

    public static String validate(ServerPlayer officer, ServerPlayer target) {
        // 1. Проверка прав (полиция на смене или админ)
        if (!isPoliceOrAdmin(officer)) {
            return "§c✖ У вас нет доступа к обыску! Только полиция на смене.";
        }

        // 2. Нельзя обыскать самого себя
        if (officer == target) {
            return "§c✖ Нельзя обыскать самого себя!";
        }

        // 3. Проверка что в одном измерении
        if (officer.level() != target.level()) {
            return "§c✖ Игрок находится в другом измерении!";
        }

        // 4. Проверка расстояния
        if (officer.distanceToSqr(target) > MAX_DISTANCE * MAX_DISTANCE) {
            return "§c✖ Слишком далеко! Подойдите ближе (макс. 5 блоков).";
        }

        // 5. Проверка что игрок в наручниках (для админов можно без наручников)
        if (!officer.hasPermissions(2) && !HandcuffManager.isCuffed(target)) {
            return "§c✖ Игрок не в наручниках! Сначала наденьте наручники.";
        }

        return null;
    }

    // Для ведения
    public static String validateLead(ServerPlayer officer, ServerPlayer target) {
        // 1. Проверка прав (полиция на смене или админ)
        if (!isPoliceOrAdmin(officer)) {
            return "§c✖ Вы не на смене! Только полиция на смене может вести игроков.";
        }

        // 2. Нельзя вести самого себя
        if (officer == target) {
            return "§c✖ Нельзя вести самого себя!";
        }

        // 3. Проверка расстояния
        if (officer.distanceToSqr(target) > 3.0 * 3.0) {
            return "§c✖ Слишком далеко! Подойдите ближе (макс. 3 блока).";
        }

        // 4. Проверка что игрок в наручниках
        if (!HandcuffManager.isCuffed(target)) {
            return "§c✖ Игрок не в наручниках!";
        }

        // 5. Проверка что это тот самый полицейский который надел наручники
        UUID cuffingOfficer = HandcuffManager.getCuffingOfficer(target);
        if (cuffingOfficer == null || !cuffingOfficer.equals(officer.getUUID())) {
            return "§c✖ Вы можете вести только игрока, которого сами заковали!";
        }

        return null;
    }

    // Для надевания наручников
    public static String validateCuff(ServerPlayer officer, ServerPlayer target) {
        // 1. Проверка прав (полиция на смене или админ)
        if (!isPoliceOrAdmin(officer)) {
            return "§c✖ Вы не на смене! Только полиция на смене может надевать наручники.";
        }

        // 2. Нельзя надеть на себя
        if (officer == target) {
            return "§c✖ Нельзя надеть наручники на самого себя!";
        }

        // 3. Проверка расстояния
        if (officer.distanceToSqr(target) > 3.0 * 3.0) {
            return "§c✖ Слишком далеко! Подойдите ближе (макс. 3 блока).";
        }

        // 4. Проверка что цель не в тюрьме
        if (com.mendi.russianmoneymod.jail.data.JailSystem.get(officer.level()).isInJail(target.getUUID())) {
            return "§c✖ Нельзя надеть наручники на заключенного!";
        }

        return null;
    }
}
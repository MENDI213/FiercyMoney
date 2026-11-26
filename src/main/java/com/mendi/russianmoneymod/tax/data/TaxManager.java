package com.mendi.russianmoneymod.tax.data;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.data.BankAccount;
import com.mendi.russianmoneymod.bank.data.BankSystem;
import com.mendi.russianmoneymod.notification.NotificationSystem;
import com.mendi.russianmoneymod.passport.PassportManager;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class TaxManager extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_tax";

    public static final long TAX_DURATION_MS = 3L * 60 * 60 * 1000; // 3 часа
    public static final long GRACE_PERIOD_MS = 10L * 60 * 1000; // 10 минут
    public static final int DEFAULT_FREEZE_HOURS = 2;
    public static final int MAX_INSPECTOR_FREEZE_HOURS = 6;
    public static final long NOTICE_BEFORE_FREEZE_MS = 10L * 60 * 1000; // 10 минут
    public static final int LATE_FEE_PERCENT = 10;

    private final Map<UUID, List<TaxEntry>> playerTaxes = new HashMap<>();
    private final List<AdminTax> adminTaxes = new ArrayList<>();
    private final Set<UUID> taxInspectors = new HashSet<>();
    private final Map<UUID, TaxCase> openCases = new HashMap<>();
    private final Map<UUID, Long> blockedUntil = new HashMap<>();
    private final Set<UUID> warningsSent = new HashSet<>();

    public static TaxManager get(Level level) {
        if (level.isClientSide) return new TaxManager();
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(
                TaxManager::new,
                (tag, provider) -> {
                    TaxManager tm = new TaxManager();
                    tm.load(tag);
                    return tm;
                }
            ),
            DATA_NAME
        );
    }

    // ===== ВНУТРЕННИЕ КЛАССЫ =====

    public static class TaxEntry {
        public String id;
        public String name;
        public int amount;
        public long paidUntil;
        public String type;
        public String plotName;
        public long createdAt;
        public long dueAt;
        public long graceUntil;
        public boolean lateFeeApplied;

        public TaxEntry(String id, String name, int amount, String type, String plotName) {
            this.id = id;
            this.name = name;
            this.amount = Math.max(1, amount);
            this.type = type;
            this.plotName = plotName;
            this.paidUntil = 0;
            this.createdAt = System.currentTimeMillis();
            this.dueAt = createdAt + TAX_DURATION_MS;
            this.graceUntil = dueAt + GRACE_PERIOD_MS;
            this.lateFeeApplied = false;
        }

        public boolean isPaid() {
            return System.currentTimeMillis() < paidUntil;
        }

        public boolean isOverdue() {
            return !isPaid() && System.currentTimeMillis() >= graceUntil;
        }

        public boolean isInGrace() {
            long now = System.currentTimeMillis();
            return !isPaid() && now >= dueAt && now < graceUntil;
        }

        public long getTimeLeft() {
            if (!isPaid()) return 0;
            return Math.max(0, (paidUntil - System.currentTimeMillis()) / 1000);
        }

        public long getDueTimeLeft() {
            if (isPaid()) return 0;
            return Math.max(0, (dueAt - System.currentTimeMillis()) / 1000);
        }

        public long getGraceTimeLeft() {
            if (!isInGrace()) return 0;
            return Math.max(0, (graceUntil - System.currentTimeMillis()) / 1000);
        }

        public int getCurrentAmount() {
            return lateFeeApplied ? (int) Math.min(Integer.MAX_VALUE,
                Math.round(amount * (100 + LATE_FEE_PERCENT) / 100.0)) : amount;
        }

        public String getStatus() {
            if (isPaid()) return "ОПЛАЧЕН";
            if (isOverdue()) return "ПРОСРОЧЕН";
            if (isInGrace()) return "ЛЬГОТНЫЙ ПЕРИОД";
            return "К ОПЛАТЕ";
        }

        public String getFormattedTimeLeft() {
            if (isPaid()) return formatSeconds(getTimeLeft());
            if (isInGrace()) return "до санкций " + formatSeconds(getGraceTimeLeft());
            if (!isOverdue() && dueAt > System.currentTimeMillis())
                return "до срока " + formatSeconds(getDueTimeLeft());
            return "ПРОСРОЧЕН";
        }

        private static String formatSeconds(long seconds) {
            if (seconds <= 0) return "0м";
            long days = seconds / 86400;
            long hours = (seconds % 86400) / 3600;
            long minutes = (seconds % 3600) / 60;
            if (days > 0) return days + "д " + hours + "ч";
            if (hours > 0) return hours + "ч " + minutes + "м";
            return Math.max(1, minutes) + "м";
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("id", id);
            tag.putString("name", name);
            tag.putInt("amount", amount);
            tag.putLong("paidUntil", paidUntil);
            tag.putString("type", type);
            if (plotName != null) tag.putString("plotName", plotName);
            tag.putLong("createdAt", createdAt);
            tag.putLong("dueAt", dueAt);
            tag.putLong("graceUntil", graceUntil);
            tag.putBoolean("lateFeeApplied", lateFeeApplied);
            return tag;
        }

        public static TaxEntry load(CompoundTag tag) {
            TaxEntry e = new TaxEntry(
                tag.getString("id"),
                tag.getString("name"),
                Math.max(1, tag.getInt("amount")),
                tag.getString("type"),
                tag.contains("plotName") ? tag.getString("plotName") : null
            );
            e.paidUntil = tag.getLong("paidUntil");
            e.createdAt = tag.contains("createdAt") ? tag.getLong("createdAt") : 0;
            e.dueAt = tag.contains("dueAt") ? tag.getLong("dueAt") : 0;
            e.graceUntil = tag.contains("graceUntil") ? tag.getLong("graceUntil") : 0;
            e.lateFeeApplied = tag.getBoolean("lateFeeApplied");

            if (e.createdAt <= 0) {
                if (e.paidUntil > 0) e.createdAt = e.paidUntil - TAX_DURATION_MS;
                else e.createdAt = System.currentTimeMillis();
            }
            if (e.dueAt <= 0) e.dueAt = e.createdAt + TAX_DURATION_MS;
            if (e.graceUntil <= 0) e.graceUntil = e.dueAt + GRACE_PERIOD_MS;
            return e;
        }
    }

    public static class AdminTax {
        public String id;
        public String name;
        public int amount;
        public long createdAt;

        public AdminTax(String id, String name, int amount) {
            this.id = id;
            this.name = name;
            this.amount = Math.max(1, amount);
            this.createdAt = System.currentTimeMillis();
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("id", id);
            tag.putString("name", name);
            tag.putInt("amount", amount);
            tag.putLong("createdAt", createdAt);
            return tag;
        }

        public static AdminTax load(CompoundTag tag) {
            AdminTax t = new AdminTax(tag.getString("id"), tag.getString("name"), Math.max(1, tag.getInt("amount")));
            t.createdAt = tag.getLong("createdAt");
            return t;
        }
    }

    public static class TaxCase {
        public static final String OPEN = "OPEN";
        public static final String NOTIFIED = "NOTIFIED";
        public static final String FROZEN = "FROZEN";
        public static final String RESOLVED = "RESOLVED";

        public String id;
        public UUID playerId;
        public UUID assignedInspector;
        public long openedAt;
        public long lastActionAt;
        public long noticeAt;
        public long freezeUntil;
        public String status;
        public String lastReason;

        public TaxCase(UUID playerId) {
            this.id = "case_" + UUID.randomUUID().toString().substring(0, 8);
            this.playerId = playerId;
            this.openedAt = System.currentTimeMillis();
            this.lastActionAt = openedAt;
            this.status = OPEN;
            this.lastReason = "Просрочка налогов";
        }

        public CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("id", id);
            t.putUUID("playerId", playerId);
            if (assignedInspector != null) t.putUUID("assignedInspector", assignedInspector);
            t.putLong("openedAt", openedAt);
            t.putLong("lastActionAt", lastActionAt);
            t.putLong("noticeAt", noticeAt);
            t.putLong("freezeUntil", freezeUntil);
            t.putString("status", status);
            t.putString("lastReason", lastReason);
            return t;
        }

        public static TaxCase load(CompoundTag t) {
            TaxCase c = new TaxCase(t.getUUID("playerId"));
            c.id = t.getString("id");
            if (t.hasUUID("assignedInspector")) c.assignedInspector = t.getUUID("assignedInspector");
            c.openedAt = t.getLong("openedAt");
            c.lastActionAt = t.getLong("lastActionAt");
            c.noticeAt = t.getLong("noticeAt");
            c.freezeUntil = t.getLong("freezeUntil");
            c.status = t.getString("status");
            c.lastReason = t.getString("lastReason");
            return c;
        }
    }

    // ===== ИНСПЕКТОРЫ =====

    public boolean addInspector(UUID playerId) {
        boolean added = taxInspectors.add(playerId);
        if (added) setDirty();
        return added;
    }

    public boolean removeInspector(UUID playerId) {
        boolean removed = taxInspectors.remove(playerId);
        if (removed) {
            TaxCase c = findCaseByInspector(playerId);
            if (c != null) c.assignedInspector = null;
            setDirty();
        }
        return removed;
    }

    public boolean isInspector(UUID playerId) {
        return taxInspectors.contains(playerId);
    }

    public Set<UUID> getInspectors() {
        return Collections.unmodifiableSet(taxInspectors);
    }

    // ===== СОЗДАНИЕ НАЛОГОВ =====

    public void createAdminTax(int amount, String reason, Level level) {
        if (amount <= 0 || reason == null || reason.isBlank()) return;

        AdminTax tax = new AdminTax("admin_" + UUID.randomUUID(), reason, amount);
        adminTaxes.add(tax);

        if (RussianMoneyMod.getServer() != null) {
            for (ServerPlayer player : RussianMoneyMod.getServer().getPlayerList().getPlayers()) {
                addTaxToPlayer(player.getUUID(), tax);
                player.sendSystemMessage(Component.literal("§6§l[ФНС] §fНовый налог: §e" + reason));
                player.sendSystemMessage(Component.literal("§fСумма: §a" + amount + "₽ §7• оплатить в телефоне → Налоги"));
            }
        }
        setDirty();
    }

    private void addTaxToPlayer(UUID playerId, AdminTax tax) {
        List<TaxEntry> taxes = playerTaxes.computeIfAbsent(playerId, k -> new ArrayList<>());
        for (TaxEntry e : taxes) if (e.id.equals(tax.id)) return;
        taxes.add(new TaxEntry(tax.id, tax.name, tax.amount, "admin", null));
        setDirty();
    }

    public void createAdminTaxForPlayer(UUID playerId, int amount, String reason) {
        TaxEntry e = new TaxEntry("admin_" + UUID.randomUUID(), reason, amount, "admin", null);
        playerTaxes.computeIfAbsent(playerId, k -> new ArrayList<>()).add(e);
        setDirty();
    }

    public void addPlotTax(UUID playerId, String plotName, int plotPrice) {
        int taxAmount = Math.max(1, (int) Math.ceil(plotPrice * 0.01));
        List<TaxEntry> taxes = playerTaxes.computeIfAbsent(playerId, k -> new ArrayList<>());

        for (TaxEntry e : taxes) {
            if ("plot".equals(e.type) && Objects.equals(plotName, e.plotName)) {
                e.amount = taxAmount;
                e.createdAt = System.currentTimeMillis();
                e.dueAt = e.createdAt + TAX_DURATION_MS;
                e.graceUntil = e.dueAt + GRACE_PERIOD_MS;
                e.paidUntil = 0;
                e.lateFeeApplied = false;
                setDirty();
                return;
            }
        }

        taxes.add(new TaxEntry("plot_" + UUID.randomUUID(), "Участок " + plotName, taxAmount, "plot", plotName));
        setDirty();
    }

    public void removePlotTax(UUID playerId, String plotName) {
        List<TaxEntry> taxes = playerTaxes.get(playerId);
        if (taxes == null) return;
        taxes.removeIf(e -> "plot".equals(e.type) && Objects.equals(plotName, e.plotName));
        setDirty();
    }

    // ===== ПОЛУЧЕНИЕ НАЛОГОВ =====

    public List<TaxEntry> getTaxes(UUID playerId) {
        List<TaxEntry> taxes = playerTaxes.computeIfAbsent(playerId, k -> new ArrayList<>());
        for (AdminTax tax : adminTaxes) addTaxToPlayer(playerId, tax);
        return taxes;
    }

    public int getTotalTaxAmount(UUID playerId) {
        long total = 0;
        for (TaxEntry e : getTaxes(playerId)) if (!e.isPaid()) total += e.getCurrentAmount();
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    public boolean hasUnpaidTaxes(UUID playerId) {
        return getTaxes(playerId).stream().anyMatch(e -> !e.isPaid());
    }

    public int getOverdueAmount(UUID playerId) {
        long total = 0;
        for (TaxEntry e : getTaxes(playerId)) if (e.isOverdue()) total += e.getCurrentAmount();
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    // ===== ОПЛАТА =====

    public boolean payTax(ServerPlayer player, String taxId) {
        TaxEntry target = null;
        for (TaxEntry e : getTaxes(player.getUUID())) {
            if (e.id.equals(taxId)) {
                target = e;
                break;
            }
        }

        if (target == null) {
            player.sendSystemMessage(Component.literal("§c[ФНС] Налог не найден."));
            return false;
        }
        if (target.isPaid()) {
            player.sendSystemMessage(Component.literal("§e[ФНС] Этот налог уже оплачен."));
            return false;
        }

        int amount = target.getCurrentAmount();
        if (!withdrawForTax(player, amount)) {
            NotificationSystem.notifyInsufficientFunds(player, amount);
            return false;
        }

        markPaid(target);
        
        // УВЕДОМЛЕНИЕ ОБ ОПЛАТЕ НАЛОГА
        NotificationSystem.notifyTaxPaid(player, amount, target.name);
        
        player.sendSystemMessage(Component.literal("§a[ФНС] Налог «" + target.name + "» оплачен."));
        resolveCaseIfPaid(player.getUUID());
        return true;
    }

    public boolean payAllTaxes(ServerPlayer player) {
        List<TaxEntry> taxes = getTaxes(player.getUUID());
        long total = 0;
        for (TaxEntry e : taxes) if (!e.isPaid()) total += e.getCurrentAmount();

        if (total == 0) {
            player.sendSystemMessage(Component.literal("§a[ФНС] Все налоги оплачены."));
            return true;
        }
        if (total > Integer.MAX_VALUE) {
            player.sendSystemMessage(Component.literal("§c[ФНС] Сумма слишком велика."));
            return false;
        }

        if (!withdrawForTax(player, (int) total)) {
            player.sendSystemMessage(Component.literal("§c[ФНС] Недостаточно средств: " + total + "₽."));
            return false;
        }

        for (TaxEntry e : taxes) {
            if (!e.isPaid()) markPaid(e);
        }

        resolveCaseIfPaid(player.getUUID());
        player.sendSystemMessage(Component.literal("§a[ФНС] Все налоги оплачены: " + total + "₽."));
        return true;
    }

    private void markPaid(TaxEntry e) {
        long now = System.currentTimeMillis();
        e.paidUntil = now + TAX_DURATION_MS;
        e.createdAt = now;
        e.dueAt = now + TAX_DURATION_MS;
        e.graceUntil = e.dueAt + GRACE_PERIOD_MS;
        e.lateFeeApplied = false;
        setDirty();
    }

    private boolean withdrawForTax(ServerPlayer player, int amount) {
        BankSystem bank = BankSystem.get(player.level());
        BankAccount account = bank.getAccount(player.getUUID());

        if (account == null) {
            player.sendSystemMessage(Component.literal("§c[ФНС] У вас нет банковского счета."));
            return false;
        }
        if (account.getBalance() < amount) return false;
        if (!account.withdrawForTax(amount)) return false;

        bank.setDirty();
        return true;
    }

    // ===== ПРИНУДИТЕЛЬНАЯ ПРОСРОЧКА =====

    public boolean forceOverdue(UUID playerId, String taxId) {
        List<TaxEntry> taxes = playerTaxes.get(playerId);
        if (taxes == null) return false;
        
        for (TaxEntry entry : taxes) {
            if (entry.id.equals(taxId)) {
                long now = System.currentTimeMillis();
                entry.createdAt = now - TAX_DURATION_MS - GRACE_PERIOD_MS - 1000;
                entry.dueAt = entry.createdAt + TAX_DURATION_MS;
                entry.graceUntil = entry.dueAt + GRACE_PERIOD_MS;
                entry.paidUntil = 0;
                entry.lateFeeApplied = true;
                setDirty();
                return true;
            }
        }
        return false;
    }

    public int forceOverdueAll(UUID playerId) {
        List<TaxEntry> taxes = playerTaxes.get(playerId);
        if (taxes == null) return 0;
        
        int count = 0;
        long now = System.currentTimeMillis();
        for (TaxEntry entry : taxes) {
            if (!entry.isPaid()) {
                entry.createdAt = now - TAX_DURATION_MS - GRACE_PERIOD_MS - 1000;
                entry.dueAt = entry.createdAt + TAX_DURATION_MS;
                entry.graceUntil = entry.dueAt + GRACE_PERIOD_MS;
                entry.paidUntil = 0;
                entry.lateFeeApplied = true;
                count++;
            }
        }
        if (count > 0) setDirty();
        return count;
    }

    // ===== ПРОВЕРКА НАЛОГОВ (ТИК) =====

    public void checkTaxes() {
        if (RussianMoneyMod.getServer() == null) return;

        long now = System.currentTimeMillis();
        for (ServerPlayer player : RussianMoneyMod.getServer().getPlayerList().getPlayers()) {
            UUID id = player.getUUID();
            List<TaxEntry> taxes = getTaxes(id);

            boolean unpaid = false;
            boolean overdue = false;
            int overdueAmount = 0;
            boolean inGrace = false;

            for (TaxEntry e : taxes) {
                if (!e.isPaid()) unpaid = true;
                if (e.isInGrace()) inGrace = true;
                if (e.isOverdue()) {
                    overdue = true;
                    overdueAmount += e.getCurrentAmount();
                    if (!e.lateFeeApplied) {
                        e.lateFeeApplied = true;
                        setDirty();
                    }
                }
            }

            if (!unpaid) {
                warningsSent.remove(id);
                resolveCaseIfPaid(id);
                continue;
            }

            if (overdue) {
                TaxCase c = openCases.get(id);
                if (c == null || TaxCase.RESOLVED.equals(c.status)) {
                    c = new TaxCase(id);
                    openCases.put(id, c);
                    notifyInspectorsOfNewCase(player, overdueAmount, c);
                    player.sendSystemMessage(Component.literal(
                        "§c§l[ФНС] ПРОСРОЧКА §r§cОбразовано дело ФНС №" + c.id +
                        ". Ожидайте уведомления инспектора."
                    ));
                    PassportManager.get(player.level()).recordTaxViolation(player, "Просрочка налогов на сумму " + overdueAmount + "₽");
                    setDirty();
                }
            } else if (inGrace && !warningsSent.contains(id)) {
                warningsSent.add(id);
                player.sendSystemMessage(Component.literal(
                    "§6[ФНС] Напоминание: у вас есть неоплаченные налоги. " +
                    "У вас есть 10 минут на оплату, после чего дело будет передано инспектору."
                ));
                setDirty();
            }

            if (blockedUntil.containsKey(id) && now >= blockedUntil.get(id)) {
                blockedUntil.remove(id);
                BankSystem bank = BankSystem.get(player.level());
                BankAccount account = bank.getAccount(id);
                if (account != null) {
                    account.unfreeze();
                    bank.setDirty();
                }
                TaxCase c = openCases.get(id);
                if (c != null && TaxCase.FROZEN.equals(c.status)) {
                    c.status = TaxCase.NOTIFIED;
                    c.lastActionAt = now;
                    c.freezeUntil = 0;
                }
                setDirty();
            }
        }
    }

    private void notifyInspectorsOfNewCase(ServerPlayer player, int amount, TaxCase c) {
        if (RussianMoneyMod.getServer() == null) return;
        for (UUID inspectorId : taxInspectors) {
            ServerPlayer inspector = RussianMoneyMod.getServer().getPlayerList().getPlayer(inspectorId);
            if (inspector != null) {
                inspector.sendSystemMessage(Component.literal(
                    "§c§l[ФНС] НОВОЕ ДЕЛО §r§c№" + c.id +
                    " §7• " + player.getName().getString() +
                    " • долг " + amount + "₽"
                ));
                inspector.sendSystemMessage(Component.literal(
                    "§7Используйте: /taxcase assign " + player.getName().getString()
                ));
            }
        }
    }

    // ===== ДЕЛА ФНС =====

    public TaxCase getCase(UUID playerId) {
        return openCases.get(playerId);
    }

    public Collection<TaxCase> getOpenCases() {
        return Collections.unmodifiableCollection(openCases.values());
    }

    public boolean assignCase(ServerPlayer inspector, ServerPlayer target) {
        if (!isInspector(inspector.getUUID())) {
            inspector.sendSystemMessage(Component.literal("§cВы не являетесь налоговым инспектором."));
            return false;
        }
        TaxCase c = openCases.get(target.getUUID());
        if (c == null || !hasOverdue(target.getUUID())) {
            inspector.sendSystemMessage(Component.literal("§cУ игрока нет активного дела о просрочке."));
            return false;
        }
        if (c.assignedInspector != null && !c.assignedInspector.equals(inspector.getUUID())) {
            inspector.sendSystemMessage(Component.literal("§cДело уже закреплено за другим инспектором."));
            return false;
        }
        c.assignedInspector = inspector.getUUID();
        c.lastActionAt = System.currentTimeMillis();
        if (TaxCase.OPEN.equals(c.status)) c.status = TaxCase.NOTIFIED;
        setDirty();

        inspector.sendSystemMessage(Component.literal("§aДело " + c.id + " закреплено за вами."));
        target.sendSystemMessage(Component.literal("§6[ФНС] Ваше дело №" + c.id + " принято инспектором."));
        return true;
    }

    public boolean issueNotice(ServerPlayer inspector, ServerPlayer target, String reason) {
        if (!canOperateCase(inspector, target)) return false;
        TaxCase c = openCases.get(target.getUUID());
        long now = System.currentTimeMillis();
        c.assignedInspector = inspector.getUUID();
        c.noticeAt = now;
        c.lastActionAt = now;
        c.status = TaxCase.NOTIFIED;
        c.lastReason = reason == null || reason.isBlank() ? "Просрочка налогов" : reason;
        setDirty();

        inspector.sendSystemMessage(Component.literal("§aУведомление вручено игроку " + target.getName().getString() + "."));
        target.sendSystemMessage(Component.literal(
            "§c§l[ФНС] ТРЕБОВАНИЕ ОБ УПЛАТЕ\n§fИнспектор: §e" +
            inspector.getName().getString() + "\n§fПричина: §7" + c.lastReason +
            "\n§fДолг: §c" + getTotalTaxAmount(target.getUUID()) + "₽"
        ));
        return true;
    }

    public boolean freezePlayer(ServerPlayer inspector, ServerPlayer target, String reason) {
        if (!canOperateCase(inspector, target)) return false;

        TaxCase c = openCases.get(target.getUUID());
        long now = System.currentTimeMillis();

        if (c.noticeAt <= 0) {
            inspector.sendSystemMessage(Component.literal("§cСначала вручите игроку уведомление: /taxcase notice"));
            return false;
        }
        if (now - c.noticeAt < NOTICE_BEFORE_FREEZE_MS) {
            long left = (NOTICE_BEFORE_FREEZE_MS - (now - c.noticeAt)) / 1000;
            inspector.sendSystemMessage(Component.literal("§eСрок на добровольную оплату: " + left + " сек."));
            return false;
        }
        if (!hasOverdue(target.getUUID())) {
            inspector.sendSystemMessage(Component.literal("§cДело больше не является просроченным."));
            return false;
        }

        return freezeAccountInternal(target, inspector.getName().getString(), DEFAULT_FREEZE_HOURS, reason, c);
    }

    public boolean freezeAccount(ServerPlayer inspector, ServerPlayer target, int hours, String reason) {
        if (!canOperateCase(inspector, target)) return false;
        if (hours < 1 || hours > MAX_INSPECTOR_FREEZE_HOURS) {
            inspector.sendSystemMessage(Component.literal("§cСрок: от 1 до " + MAX_INSPECTOR_FREEZE_HOURS + " часов."));
            return false;
        }
        TaxCase c = openCases.get(target.getUUID());
        if (c.noticeAt <= 0) {
            inspector.sendSystemMessage(Component.literal("§cСначала вручите уведомление."));
            return false;
        }
        return freezeAccountInternal(target, inspector.getName().getString(), hours, reason, c);
    }

    private boolean freezeAccountInternal(ServerPlayer target, String by, int hours, String reason, TaxCase c) {
        BankSystem bank = BankSystem.get(target.level());
        BankAccount account = bank.getAccount(target.getUUID());
        if (account == null) return false;

        account.freeze("ФНС: " + by, hours, reason);
        bank.setDirty();

        long until = System.currentTimeMillis() + hours * 60L * 60 * 1000;
        blockedUntil.put(target.getUUID(), until);
        c.freezeUntil = until;
        c.status = TaxCase.FROZEN;
        c.lastActionAt = System.currentTimeMillis();
        c.lastReason = reason;
        setDirty();

        target.sendSystemMessage(Component.literal(
            "§c§l[ФНС] БАНКОВСКИЙ СЧЕТ ЗАМОРОЖЕН\n§fИнспектор: §e" + by +
            "\n§fПричина: §7" + reason + "\n§fСрок: §c" + hours + " ч."
        ));
        return true;
    }

    public boolean unfreezePlayer(ServerPlayer inspector, ServerPlayer target) {
        if (!isInspector(inspector.getUUID())) {
            inspector.sendSystemMessage(Component.literal("§cВы не инспектор."));
            return false;
        }

        BankSystem bank = BankSystem.get(target.level());
        BankAccount account = bank.getAccount(target.getUUID());
        if (account == null) return false;

        account.unfreeze();
        bank.setDirty();
        blockedUntil.remove(target.getUUID());

        TaxCase c = openCases.get(target.getUUID());
        if (c != null) {
            c.status = hasOverdue(target.getUUID()) ? TaxCase.NOTIFIED : TaxCase.RESOLVED;
            c.lastActionAt = System.currentTimeMillis();
            if (TaxCase.RESOLVED.equals(c.status)) openCases.remove(target.getUUID());
        }
        setDirty();

        inspector.sendSystemMessage(Component.literal("§aСчет " + target.getName().getString() + " разблокирован."));
        target.sendSystemMessage(Component.literal("§a[ФНС] Ваш банковский счет разблокирован."));
        return true;
    }

    public boolean collectDebt(ServerPlayer inspector, ServerPlayer target) {
        if (!canOperateCase(inspector, target)) return false;

        int debt = getTotalTaxAmount(target.getUUID());
        if (debt <= 0) {
            inspector.sendSystemMessage(Component.literal("§eДолга нет."));
            return false;
        }

        if (!withdrawForTax(target, debt)) {
            inspector.sendSystemMessage(Component.literal("§cНедостаточно средств для взыскания."));
            return false;
        }

        for (TaxEntry e : getTaxes(target.getUUID())) {
            if (!e.isPaid()) markPaid(e);
        }
        resolveCaseIfPaid(target.getUUID());

        inspector.sendSystemMessage(Component.literal("§aДолг " + debt + "₽ взыскан."));
        target.sendSystemMessage(Component.literal("§a[ФНС] Долг " + debt + "₽ взыскан со счета."));
        return true;
    }

    private boolean canOperateCase(ServerPlayer inspector, ServerPlayer target) {
        if (!isInspector(inspector.getUUID())) {
            inspector.sendSystemMessage(Component.literal("§cВы не инспектор."));
            return false;
        }
        TaxCase c = openCases.get(target.getUUID());
        if (c == null || !hasOverdue(target.getUUID())) {
            inspector.sendSystemMessage(Component.literal("§cУ игрока нет дела ФНС."));
            return false;
        }
        if (c.assignedInspector != null && !c.assignedInspector.equals(inspector.getUUID())) {
            inspector.sendSystemMessage(Component.literal("§cДело закреплено за другим инспектором."));
            return false;
        }
        if (c.assignedInspector == null) {
            c.assignedInspector = inspector.getUUID();
            setDirty();
        }
        return true;
    }

    private void resolveCaseIfPaid(UUID playerId) {
        if (hasUnpaidTaxes(playerId)) return;
        TaxCase c = openCases.remove(playerId);
        if (c != null) {
            c.status = TaxCase.RESOLVED;
            c.lastActionAt = System.currentTimeMillis();
        }
        blockedUntil.remove(playerId);
        warningsSent.remove(playerId);

        ServerPlayer player = findOnline(playerId);
        if (player != null) {
            BankSystem bank = BankSystem.get(player.level());
            BankAccount account = bank.getAccount(playerId);
            if (account != null && account.isFrozen() &&
                account.getFrozenInfo() != null &&
                account.getFrozenInfo().contains("ФНС")) {
                account.unfreeze();
                bank.setDirty();
            }
        }
        setDirty();
    }

    private boolean hasOverdue(UUID playerId) {
        return getTaxes(playerId).stream().anyMatch(TaxEntry::isOverdue);
    }

    private TaxCase findCaseByInspector(UUID inspectorId) {
        for (TaxCase c : openCases.values()) {
            if (inspectorId.equals(c.assignedInspector)) return c;
        }
        return null;
    }

    // ===== LEGACY API =====

    public boolean isBlocked(UUID playerId) {
        Long until = blockedUntil.get(playerId);
        if (until == null) return false;
        if (System.currentTimeMillis() >= until) {
            blockedUntil.remove(playerId);
            setDirty();
            return false;
        }
        return true;
    }

    public long getBlockTimeLeft(UUID playerId) {
        Long until = blockedUntil.get(playerId);
        return until == null ? 0 : Math.max(0, (until - System.currentTimeMillis()) / 1000);
    }

    public boolean removeTax(UUID playerId, String taxId) {
        List<TaxEntry> taxes = playerTaxes.get(playerId);
        if (taxes == null) return false;
        boolean removed = taxes.removeIf(e -> e.id.equals(taxId));
        if (removed) setDirty();
        return removed;
    }

    public void clearAllTaxes(UUID playerId) {
        playerTaxes.remove(playerId);
        openCases.remove(playerId);
        blockedUntil.remove(playerId);
        setDirty();
    }

    public void clearAllPlayersTaxes() {
        playerTaxes.clear();
        openCases.clear();
        blockedUntil.clear();
        warningsSent.clear();
        setDirty();
    }

    public void resetAllTaxTimers() {
        long now = System.currentTimeMillis();
        for (List<TaxEntry> taxes : playerTaxes.values()) {
            for (TaxEntry e : taxes) {
                e.paidUntil = 0;
                e.createdAt = now;
                e.dueAt = now + TAX_DURATION_MS;
                e.graceUntil = e.dueAt + GRACE_PERIOD_MS;
                e.lateFeeApplied = false;
            }
        }
        openCases.clear();
        setDirty();
    }

    public boolean extendTax(UUID playerId, String taxId) {
        List<TaxEntry> taxes = playerTaxes.get(playerId);
        if (taxes == null) return false;
        for (TaxEntry e : taxes) {
            if (e.id.equals(taxId)) {
                markPaid(e);
                return true;
            }
        }
        return false;
    }

    public boolean giveMoneyToAccount(ServerPlayer player, int amount) {
        BankSystem bank = BankSystem.get(player.level());
        BankAccount account = bank.getAccount(player.getUUID());
        if (account == null) account = bank.getOrCreateAccount(player.getUUID());
        if (!account.deposit(amount)) return false;
        bank.setDirty();
        player.sendSystemMessage(Component.literal("§aДобавлено " + amount + "₽ на счет."));
        return true;
    }

    public String getStats() {
        int players = playerTaxes.size();
        int total = 0, paid = 0, unpaid = 0, overdue = 0;
        long amount = 0, paidAmount = 0, unpaidAmount = 0;

        for (List<TaxEntry> taxes : playerTaxes.values()) {
            for (TaxEntry e : taxes) {
                total++;
                long a = e.getCurrentAmount();
                amount += a;
                if (e.isPaid()) {
                    paid++;
                    paidAmount += a;
                } else {
                    unpaid++;
                    unpaidAmount += a;
                    if (e.isOverdue()) overdue++;
                }
            }
        }

        return "§6§l=== СТАТИСТИКА ФНС ===\n" +
            "§fИгроков с налогами: §e" + players + "\n" +
            "§fИнспекторов: §e" + taxInspectors.size() + "\n" +
            "§fОткрытых дел: §c" + openCases.size() + "\n" +
            "§fЗамороженных счетов: §c" + blockedUntil.size() + "\n" +
            "§fНалогов: §e" + total + "\n" +
            "§fОплачено: §a" + paid + " (" + paidAmount + "₽)\n" +
            "§fНе оплачено: §c" + unpaid + " (" + unpaidAmount + "₽)\n" +
            "§fПросрочено: §c" + overdue + "\n" +
            "§fВсего: §e" + amount + "₽";
    }

    private ServerPlayer findOnline(UUID id) {
        if (RussianMoneyMod.getServer() == null) return null;
        return RussianMoneyMod.getServer().getPlayerList().getPlayer(id);
    }

    // ===== СОХРАНЕНИЕ/ЗАГРУЗКА =====

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag admins = new ListTag();
        for (AdminTax t : adminTaxes) admins.add(t.save());
        tag.put("adminTaxes", admins);

        CompoundTag players = new CompoundTag();
        for (Map.Entry<UUID, List<TaxEntry>> entry : playerTaxes.entrySet()) {
            ListTag list = new ListTag();
            for (TaxEntry e : entry.getValue()) list.add(e.save());
            players.put(entry.getKey().toString(), list);
        }
        tag.put("playerTaxes", players);

        ListTag inspectors = new ListTag();
        for (UUID id : taxInspectors) {
            CompoundTag t = new CompoundTag();
            t.putUUID("id", id);
            inspectors.add(t);
        }
        tag.put("inspectors", inspectors);

        CompoundTag cases = new CompoundTag();
        for (Map.Entry<UUID, TaxCase> entry : openCases.entrySet()) {
            cases.put(entry.getKey().toString(), entry.getValue().save());
        }
        tag.put("cases", cases);

        CompoundTag blocked = new CompoundTag();
        for (Map.Entry<UUID, Long> e : blockedUntil.entrySet()) {
            blocked.putLong(e.getKey().toString(), e.getValue());
        }
        tag.put("blocked", blocked);

        ListTag warnings = new ListTag();
        for (UUID id : warningsSent) warnings.add(net.minecraft.nbt.StringTag.valueOf(id.toString()));
        tag.put("warnings", warnings);

        return tag;
    }

    public void load(CompoundTag tag) {
        adminTaxes.clear();
        playerTaxes.clear();
        taxInspectors.clear();
        openCases.clear();
        blockedUntil.clear();
        warningsSent.clear();

        if (tag.contains("adminTaxes")) {
            ListTag list = tag.getList("adminTaxes", Tag.TAG_COMPOUND);
            for (Tag t : list) adminTaxes.add(AdminTax.load((CompoundTag) t));
        }

        if (tag.contains("playerTaxes")) {
            CompoundTag players = tag.getCompound("playerTaxes");
            for (String key : players.getAllKeys()) {
                try {
                    UUID id = UUID.fromString(key);
                    List<TaxEntry> taxes = new ArrayList<>();
                    ListTag list = players.getList(key, Tag.TAG_COMPOUND);
                    for (Tag t : list) taxes.add(TaxEntry.load((CompoundTag) t));
                    playerTaxes.put(id, taxes);
                } catch (Exception ignored) {}
            }
        }

        if (tag.contains("inspectors")) {
            ListTag list = tag.getList("inspectors", Tag.TAG_COMPOUND);
            for (Tag t : list) {
                CompoundTag ct = (CompoundTag) t;
                if (ct.hasUUID("id")) taxInspectors.add(ct.getUUID("id"));
            }
        }

        if (tag.contains("cases")) {
            CompoundTag cases = tag.getCompound("cases");
            for (String key : cases.getAllKeys()) {
                try {
                    TaxCase c = TaxCase.load(cases.getCompound(key));
                    openCases.put(UUID.fromString(key), c);
                } catch (Exception ignored) {}
            }
        }

        if (tag.contains("blocked")) {
            CompoundTag blocked = tag.getCompound("blocked");
            for (String key : blocked.getAllKeys()) {
                try {
                    blockedUntil.put(UUID.fromString(key), blocked.getLong(key));
                } catch (Exception ignored) {}
            }
        }

        if (tag.contains("warnings")) {
            ListTag warnings = tag.getList("warnings", Tag.TAG_STRING);
            for (Tag t : warnings) {
                try { warningsSent.add(UUID.fromString(t.getAsString())); }
                catch (Exception ignored) {}
            }
        }
    }
}
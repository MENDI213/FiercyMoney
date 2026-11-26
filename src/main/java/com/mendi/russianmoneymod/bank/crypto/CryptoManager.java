package com.mendi.russianmoneymod.bank.crypto;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.data.BankSystem;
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

public class CryptoManager extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_crypto";
    private static final int DATA_VERSION = 5;

    private static final long MARKET_STEP_MS = 30_000L; // 30 секунд между обновлениями
    private static final long TRADE_COOLDOWN_MS = 3_000L;
    private static final int MAX_HISTORY = 288; // 30с * 288 = 2.4 часа
    private static final double MIN_TRADE_UNITS = 0.000001D;
    private static final double MAX_TRADE_UNITS = 10_000_000D;
    private static final double MAX_PRICE = 1.0E12D;
    private static final double MAX_CHANGE_PER_STEP = 0.03D; // 3% максимум за шаг

    private final Map<String, CryptoCurrency> currencies = new LinkedHashMap<>();
    private final Map<UUID, Map<String, Double>> playerHoldings = new HashMap<>();
    private final Map<UUID, Long> lastTradeTime = new HashMap<>();
    private final Map<String, List<PricePoint>> marketHistory = new HashMap<>();
    private final Map<String, Double> priceCheckpoints = new HashMap<>();

    private long lastMarketUpdate;
    private long marketSeed;

    public static CryptoManager get(Level level) {
        if (level.isClientSide) return new CryptoManager();
        CryptoManager cm = level.getServer().overworld().getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(CryptoManager::new, (tag, provider) -> {
                CryptoManager c = new CryptoManager();
                c.load(tag);
                return c;
            }), DATA_NAME);
        cm.initDefaultCurrencies();
        return cm;
    }

    public CryptoManager() {
        this.marketSeed = new Random().nextLong();
        this.lastMarketUpdate = System.currentTimeMillis();
        initDefaultCurrencies();
    }

    // ===== ВНУТРЕННИЕ КЛАССЫ =====

    public static class CryptoCurrency {
        public final String name;
        public double price;
        public double volatility;
        public double marketCap;
        public double change24h;
        public double change1h;
        public final long createdAt;
        public boolean isActive;
        public String icon;
        public String color;
        public boolean isFake;
        public long lastUpdate;

        public double liquidity;
        public double volume24h;
        public double buyPressure;
        public double momentum;
        public double fairPrice;
        public double previousHourPrice;
        public double previousDayPrice;
        public long totalSupply;
        public long lastVolumeReset;
        public long eventUntil;
        public double eventMultiplier;
        public String eventName;
        public double initialPrice;

        // Новая система защиты от обвала/взлёта
        public double dailyLow;
        public double dailyHigh;
        public long dailyResetTime;
        public double priceFloor; // Минимальная цена (не может упасть ниже)
        public double priceCeiling; // Максимальная цена (не может вырасти выше)

        public CryptoCurrency(String name, double initialPrice, double volatility, boolean isFake) {
            this.name = name == null ? "Unknown" : name.trim();
            this.price = clampPrice(initialPrice);
            this.fairPrice = this.price;
            this.volatility = Math.min(volatility, 30D); // Ограничиваем волатильность
            this.marketCap = 0D;
            this.change24h = 0D;
            this.change1h = 0D;
            this.createdAt = System.currentTimeMillis();
            this.isActive = true;
            this.isFake = isFake;
            this.icon = "₿";
            this.color = "§e";
            this.lastUpdate = System.currentTimeMillis();
            this.liquidity = Math.max(100_000D, this.price * (isFake ? 2_000_000D : 20_000_000D));
            this.volume24h = 0D;
            this.buyPressure = 0D;
            this.momentum = 0D;
            this.previousHourPrice = this.price;
            this.previousDayPrice = this.price;
            this.totalSupply = isFake ? 1_000_000_000L : 100_000_000L;
            this.lastVolumeReset = System.currentTimeMillis();
            this.eventMultiplier = 1D;
            this.eventName = "";
            this.initialPrice = this.price;
            this.priceFloor = this.initialPrice * 0.05D;
            this.priceCeiling = this.initialPrice * 20D;
            
            this.dailyLow = this.price;
            this.dailyHigh = this.price;
            this.dailyResetTime = System.currentTimeMillis();
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("name", name);
            tag.putDouble("price", safe(price));
            tag.putDouble("volatility", safe(volatility));
            tag.putDouble("marketCap", safe(marketCap));
            tag.putDouble("change24h", safe(change24h));
            tag.putDouble("change1h", safe(change1h));
            tag.putLong("createdAt", createdAt);
            tag.putBoolean("isActive", isActive);
            tag.putString("icon", icon == null ? "" : icon);
            tag.putString("color", color == null ? "§f" : color);
            tag.putBoolean("isFake", isFake);
            tag.putLong("lastUpdate", lastUpdate);
            tag.putDouble("liquidity", safe(liquidity));
            tag.putDouble("volume24h", safe(volume24h));
            tag.putDouble("buyPressure", safe(buyPressure));
            tag.putDouble("momentum", safe(momentum));
            tag.putDouble("fairPrice", safe(fairPrice));
            tag.putDouble("previousHourPrice", safe(previousHourPrice));
            tag.putDouble("previousDayPrice", safe(previousDayPrice));
            tag.putLong("totalSupply", totalSupply);
            tag.putLong("lastVolumeReset", lastVolumeReset);
            tag.putLong("eventUntil", eventUntil);
            tag.putDouble("eventMultiplier", safe(eventMultiplier));
            tag.putString("eventName", eventName == null ? "" : eventName);
            
            // Новые поля защиты
            tag.putDouble("dailyLow", safe(dailyLow));
            tag.putDouble("dailyHigh", safe(dailyHigh));
            tag.putLong("dailyResetTime", dailyResetTime);
            tag.putDouble("priceFloor", safe(priceFloor));
            tag.putDouble("priceCeiling", safe(priceCeiling));
            tag.putDouble("initialPrice", initialPrice);
            
            return tag;
        }

        public static CryptoCurrency load(CompoundTag tag) {
            CryptoCurrency c = new CryptoCurrency(
                tag.getString("name"),
                tag.getDouble("price"),
                Math.min(tag.getDouble("volatility"), 30D),
                tag.getBoolean("isFake")
            );
            c.marketCap = safe(tag.getDouble("marketCap"));
            c.change24h = safe(tag.getDouble("change24h"));
            c.change1h = safe(tag.getDouble("change1h"));
            c.isActive = tag.getBoolean("isActive");
            c.icon = tag.getString("icon");
            c.color = tag.getString("color");
            c.lastUpdate = tag.getLong("lastUpdate");
            c.liquidity = Math.max(1D, safe(tag.getDouble("liquidity")));
            c.volume24h = Math.max(0D, safe(tag.getDouble("volume24h")));
            c.buyPressure = clamp(safe(tag.getDouble("buyPressure")), -1D, 1D);
            c.momentum = clamp(safe(tag.getDouble("momentum")), -1D, 1D);
            c.fairPrice = clampPrice(tag.getDouble("fairPrice"));
            c.previousHourPrice = clampPrice(tag.getDouble("previousHourPrice"));
            c.previousDayPrice = clampPrice(tag.getDouble("previousDayPrice"));
            c.totalSupply = Math.max(1L, tag.getLong("totalSupply"));
            c.lastVolumeReset = tag.getLong("lastVolumeReset");
            c.eventUntil = tag.getLong("eventUntil");
            c.eventMultiplier = clamp(tag.getDouble("eventMultiplier"), 0.5D, 2D);
            c.eventName = tag.getString("eventName");
            
            // Загрузка новых полей защиты
            c.dailyLow = tag.contains("dailyLow") ? safe(tag.getDouble("dailyLow")) : c.price;
            c.dailyHigh = tag.contains("dailyHigh") ? safe(tag.getDouble("dailyHigh")) : c.price;
            c.dailyResetTime = tag.contains("dailyResetTime") ? tag.getLong("dailyResetTime") : System.currentTimeMillis();
            c.priceFloor = tag.contains("priceFloor") ? safe(tag.getDouble("priceFloor")) : c.price * 0.1D;
            c.priceCeiling = tag.contains("priceCeiling") ? safe(tag.getDouble("priceCeiling")) : c.price * 10D;
            double storedInitial = tag.contains("initialPrice") ? tag.getDouble("initialPrice") : 0D;
            c.initialPrice = Double.isFinite(storedInitial) && storedInitial > 0D ? storedInitial : c.price;
            c.priceFloor = c.initialPrice * 0.05D;
            c.priceCeiling = c.initialPrice * 20D;
            
            return c;
        }

        public String getFormattedPrice() {
            if (price >= 1_000_000) return String.format("%.0f", price);
            if (price >= 1_000) return String.format("%.2f", price);
            if (price >= 1) return String.format("%.2f", price);
            if (price >= 0.01) return String.format("%.4f", price);
            return String.format("%.8f", price);
        }

        public String getChangeEmoji() {
            return change24h > 0.05 ? "📈" : change24h < -0.05 ? "📉" : "➖";
        }

        public String getChangeColor() {
            return change24h > 0.05 ? "§a" : change24h < -0.05 ? "§c" : "§7";
        }
    }

    public record PricePoint(long timestamp, double price) {
        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putLong("t", timestamp);
            tag.putDouble("p", safe(price));
            return tag;
        }
        static PricePoint load(CompoundTag tag) {
            return new PricePoint(tag.getLong("t"), clampPrice(tag.getDouble("p")));
        }
    }

    public record MarketSnapshot(String name, double price, double change1h, double change24h,
                                 double volume24h, double liquidity, double momentum,
                                 String eventName, double dailyLow, double dailyHigh) {}

    private record TradeQuote(double executionPrice, double gross, double fee, double total) {}

    private static class MarketEvent {
        String name;
        double multiplier;
        long until;
        MarketEvent(String name, double multiplier, long until) {
            this.name = name;
            this.multiplier = multiplier;
            this.until = until;
        }
    }

    // ===== ИНИЦИАЛИЗАЦИЯ =====

    public void initDefaultCurrencies() {
        if (!currencies.isEmpty()) return;

        addDefault("BitCoin", 45000D, 15D, false, "₿", "§e", 21000000L);
        addDefault("Ethereum", 2500D, 18D, false, "⟠", "§5", 120000000L);
        addDefault("Solana", 120D, 20D, false, "◎", "§b", 600000000L);
        addDefault("DogeCoin", 0.15D, 25D, true, "Ð", "§6", 10000000000L);
        addDefault("ShibaInu", 0.000025D, 30D, true, "🐕", "§c", 1000000000000L);
        addDefault("PepeCoin", 0.0008D, 28D, true, "🐸", "§a", 420000000000L);
        addDefault("Floki", 0.0002D, 32D, true, "⚔", "§6", 9000000000000L);
        setDirty();
    }

    private void addDefault(String name, double price, double volatility, boolean fake,
                            String icon, String color, long supply) {
        CryptoCurrency c = new CryptoCurrency(name, price, Math.min(volatility, 30D), fake);
        c.icon = icon;
        c.color = color;
        c.totalSupply = supply;
        c.liquidity = Math.max(100000D, price * supply * (fake ? 0.00002D : 0.0002D));
        c.fairPrice = price;
        c.initialPrice = price;
        c.priceFloor = price * 0.05D;
        c.priceCeiling = price * 20D;
        currencies.put(name, c);
        marketHistory.put(name, new ArrayList<>());
        marketHistory.get(name).add(new PricePoint(System.currentTimeMillis(), price));
        priceCheckpoints.put(name, price);
    }

    // ===== МАРКЕТ =====

    public void tickMarket(long now) {
        if (currencies.isEmpty()) initDefaultCurrencies();
        if (now - lastMarketUpdate < MARKET_STEP_MS) return;
        long elapsed = Math.min(now - lastMarketUpdate, 5 * 60000L);
        int steps = Math.max(1, (int) (elapsed / MARKET_STEP_MS));
        lastMarketUpdate = now;

        for (CryptoCurrency c : currencies.values()) {
            if (!c.isActive) continue;
            updateCurrency(c, now, steps);
        }
        setDirty();
    }

    private void updateCurrency(CryptoCurrency c, long now, int steps) {
        Random random = deterministicRandom(c.name, now / MARKET_STEP_MS);
        List<PricePoint> history = marketHistory.computeIfAbsent(c.name, k -> new ArrayList<>());
        double old = c.price;

        // Сброс дневных минимумов/максимумов
        if (now - c.dailyResetTime >= 86400000L) {
            c.dailyLow = c.price;
            c.dailyHigh = c.price;
            c.dailyResetTime = now;
        }

        if (now - c.lastVolumeReset >= 86400000L) {
            c.volume24h *= 0.15D;
            c.lastVolumeReset = now;
        } else {
            c.volume24h *= Math.pow(0.995D, steps);
        }

        if (c.eventUntil <= now) {
            c.eventUntil = 0L;
            c.eventMultiplier = 1D;
            c.eventName = "";
        }

        // Медленное изменение справедливой цены (не более 0.5% в день)
        double fairNoise = gaussian(random) * (c.volatility / 100D) * 0.0005D;
        c.fairPrice = clampPrice(c.fairPrice * (1D + fairNoise));

        // Возврат к справедливой цене
        double deviation = Math.log(Math.max(1E-12D, c.price / Math.max(1E-12D, c.fairPrice)));
        double meanReversion = -deviation * 0.03D;
        double momentum = c.momentum * 0.08D;
        double orderFlow = c.buyPressure * 0.02D;
        double randomShock = gaussian(random) * (c.volatility / 100D) * 0.003D;
        double eventShock = Math.log(Math.max(0.5D, c.eventMultiplier)) * 0.05D;

        double returnRate = (meanReversion + momentum + orderFlow + randomShock + eventShock) * steps;
        
        // Жесткое ограничение изменения цены за один шаг
        returnRate = clamp(returnRate, -MAX_CHANGE_PER_STEP, MAX_CHANGE_PER_STEP);
        
        double newPrice = clampPrice(c.price * Math.exp(returnRate));
        
        // Защита от обвала (цена не может упасть ниже priceFloor)
        newPrice = Math.max(newPrice, c.priceFloor);
        // Защита от взлёта (цена не может вырасти выше priceCeiling)
        newPrice = Math.min(newPrice, c.priceCeiling);
        
        // Защита от дневного обвала (не может упасть более чем на 50% за день)
        if (newPrice < c.dailyLow * 0.5D) {
            newPrice = c.dailyLow * 0.5D;
        }
        // Защита от дневного взлёта (не может вырасти более чем на 100% за день)
        if (newPrice > c.dailyHigh * 2D) {
            newPrice = c.dailyHigh * 2D;
        }
        
        c.price = newPrice;
        
        // Обновляем дневные минимумы/максимумы
        if (c.price < c.dailyLow) c.dailyLow = c.price;
        if (c.price > c.dailyHigh) c.dailyHigh = c.price;

        double realizedReturn = Math.log(c.price / Math.max(0.000000001D, old));
        c.momentum = clamp(c.momentum * 0.92D + realizedReturn * 2D, -0.5D, 0.5D);
        c.buyPressure *= 0.88D;

        double naturalVolume = c.liquidity * Math.abs(realizedReturn) * (0.05D + c.volatility / 500D);
        c.volume24h = Math.max(0D, c.volume24h + naturalVolume);
        c.marketCap = c.price * c.totalSupply;
        c.previousHourPrice = findPriceAgo(c.name, now - 3600000L, c.price);
        c.previousDayPrice = findPriceAgo(c.name, now - 86400000L, c.price);
        c.change1h = percent(c.previousHourPrice, c.price);
        c.change24h = percent(c.previousDayPrice, c.price);
        c.lastUpdate = now;

        history.add(new PricePoint(now, c.price));
        while (history.size() > MAX_HISTORY) history.remove(0);

        // Редкие события (не более 1% шанс)
        if (random.nextDouble() < (c.isFake ? 0.003D : 0.0006D)) {
            createRandomEvent(c, now, random);
        }
    }

    private void createRandomEvent(CryptoCurrency c, long now, Random random) {
        boolean positive = random.nextBoolean();
        double strength = c.isFake ? 0.2D + random.nextDouble() * 0.3D : 0.1D + random.nextDouble() * 0.15D;
        c.eventMultiplier = positive ? 1D + strength : 1D - strength;
        c.eventUntil = now + (15L + random.nextInt(30)) * 60000L; // 15-45 минут
        c.eventName = positive
            ? (c.isFake ? "Хайп" : "Позитивные новости")
            : (c.isFake ? "Паника" : "Негативные новости");
    }

    private double findPriceAgo(String name, long timestamp, double fallback) {
        List<PricePoint> list = marketHistory.get(name);
        if (list == null || list.isEmpty()) return fallback;
        PricePoint best = list.get(0);
        for (PricePoint point : list) {
            if (point.timestamp() <= timestamp) best = point;
            else break;
        }
        return best.price();
    }

    // ===== ТОРГОВЛЯ =====

    public boolean buyCrypto(ServerPlayer player, String currencyName, double amount) {
        return executeTrade(player, currencyName, amount, true);
    }

    public boolean sellCrypto(ServerPlayer player, String currencyName, double amount) {
        return executeTrade(player, currencyName, amount, false);
    }

    private boolean executeTrade(ServerPlayer player, String rawName, double amount, boolean buy) {
        if (player == null || rawName == null) return false;
        String currencyName = rawName.trim();
        if (currencyName.length() > 32 || !Double.isFinite(amount) || amount < MIN_TRADE_UNITS || amount > MAX_TRADE_UNITS) {
            player.sendSystemMessage(Component.literal("§c✖ Некорректный объём сделки."));
            return false;
        }

        CryptoCurrency c = currencies.get(currencyName);
        if (c == null || !c.isActive || !Double.isFinite(c.price)) {
            player.sendSystemMessage(Component.literal("§c✖ Криптовалюта не найдена."));
            return false;
        }

        long now = System.currentTimeMillis();
        Long last = lastTradeTime.get(player.getUUID());
        if (last != null && now - last < TRADE_COOLDOWN_MS) {
            long left = Math.max(1L, (TRADE_COOLDOWN_MS - (now - last) + 999L) / 1000L);
            player.sendSystemMessage(Component.literal("§c✖ Подождите " + left + " сек."));
            return false;
        }

        TradeQuote quote = quote(c, amount, buy);
        if (quote == null || !Double.isFinite(quote.total()) || quote.total() <= 0D) {
            player.sendSystemMessage(Component.literal("§c✖ Ошибка расчёта цены."));
            return false;
        }

        BankSystem bank = BankSystem.get(player.level());
        var account = buy ? bank.getAccount(player.getUUID()) : bank.getOrCreateAccount(player.getUUID());

        if (account == null) {
            player.sendSystemMessage(Component.literal("§c✖ Банковский счёт не найден."));
            return false;
        }

        Map<String, Double> holdings = playerHoldings.computeIfAbsent(player.getUUID(), k -> new HashMap<>());

        if (buy) {
            long rubles = safeRubleAmount(quote.total());
            if (rubles <= 0L || account.getBalance() < rubles) {
                player.sendSystemMessage(Component.literal("§c✖ Недостаточно средств. Нужно: " + Math.max(1L, rubles) + "₽"));
                return false;
            }
            if (!account.withdrawPayment(player, rubles)) return false;
            double current = holdings.getOrDefault(c.name, 0D);
            holdings.put(c.name, current + amount);
            c.buyPressure = clamp(c.buyPressure + orderFlowImpact(c, amount, true), -1D, 1D);
            c.volume24h += quote.gross();
            double priceImpact = impactPercent(c, amount, true);
            c.price = clampToMarketLimits(c.price * (1D + priceImpact), c);
            player.sendSystemMessage(Component.literal("§a✓ Куплено " + formatUnits(amount) + " " + c.name));
            player.sendSystemMessage(Component.literal("§7Цена: §e" + formatMoney(quote.executionPrice()) + "₽ §7| Комиссия: §6" + formatMoney(quote.fee()) + "₽"));
        } else {
            double owned = holdings.getOrDefault(c.name, 0D);
            if (owned + 1E-12D < amount) {
                player.sendSystemMessage(Component.literal("§c✖ Недостаточно " + c.name + ". Доступно: " + formatUnits(owned)));
                return false;
            }
            long rubles = safeRubleAmount(quote.total());
            if (rubles <= 0L) {
                player.sendSystemMessage(Component.literal("§c✖ Слишком маленькая сумма."));
                return false;
            }
            holdings.put(c.name, Math.max(0D, owned - amount));
            if (holdings.get(c.name) < MIN_TRADE_UNITS) holdings.remove(c.name);
            account.deposit(rubles);
            c.buyPressure = clamp(c.buyPressure - orderFlowImpact(c, amount, false), -1D, 1D);
            c.volume24h += quote.gross();
            double priceImpact = impactPercent(c, amount, false);
            c.price = clampToMarketLimits(c.price * (1D - priceImpact), c);
            player.sendSystemMessage(Component.literal("§a✓ Продано " + formatUnits(amount) + " " + c.name));
            player.sendSystemMessage(Component.literal("§7Цена: §e" + formatMoney(quote.executionPrice()) + "₽ §7| Комиссия: §6" + formatMoney(quote.fee()) + "₽"));
        }

        lastTradeTime.put(player.getUUID(), now);
        c.marketCap = c.price * c.totalSupply;
        c.change1h = percent(c.previousHourPrice, c.price);
        c.change24h = percent(c.previousDayPrice, c.price);
        c.lastUpdate = now;
        appendHistory(c, now);
        setDirty();
        return true;
    }

    private TradeQuote quote(CryptoCurrency c, double amount, boolean buy) {
        double mid = c.price;
        double participation = Math.min(0.25D, (amount * mid) / Math.max(c.liquidity, 1D));
        double spread = clamp(0.001D + c.volatility / 1000000D + participation * 0.01D, 0.0005D, 0.04D);
        double slippage = clamp(Math.sqrt(participation) * 0.025D, 0D, 0.08D);
        double execution = mid * (buy ? 1D + spread / 2D + slippage : 1D - spread / 2D - slippage);
        execution = Math.max(mid * 0.1D, execution);
        double gross = amount * execution;
        double feeRate = c.isFake ? 0.01D : 0.005D;
        double fee = gross * feeRate;
        double total = buy ? gross + fee : Math.max(0D, gross - fee);
        if (!Double.isFinite(execution) || !Double.isFinite(gross) || !Double.isFinite(fee) || !Double.isFinite(total)) return null;
        return new TradeQuote(execution, gross, fee, total);
    }

    private double impactPercent(CryptoCurrency c, double amount, boolean buy) {
        double notional = amount * c.price;
        double ratio = Math.min(0.15D, notional / Math.max(c.liquidity, 1D));
        return clamp(Math.sqrt(ratio) * 0.01D, 0D, 0.02D);
    }

    private double orderFlowImpact(CryptoCurrency c, double amount, boolean buy) {
        double notional = amount * c.price;
        return clamp(notional / Math.max(c.liquidity, 1D) * 0.2D, 0D, 0.15D);
    }

    private void appendHistory(CryptoCurrency c, long now) {
        List<PricePoint> history = marketHistory.computeIfAbsent(c.name, k -> new ArrayList<>());
        if (history.isEmpty() || now - history.get(history.size() - 1).timestamp() >= 5000L) {
            history.add(new PricePoint(now, c.price));
            while (history.size() > MAX_HISTORY) history.remove(0);
        }
    }

    // ===== АДМИН / API =====

    public boolean addCurrency(String name, double price, double volatility, boolean isFake) {
        if (name == null || name.isBlank() || name.length() > 32 || currencies.containsKey(name)) return false;
        if (!Double.isFinite(price) || price <= 0D || !Double.isFinite(volatility)) return false;
        
        double safeVolatility = Math.min(Math.abs(volatility), 30D);
        if (safeVolatility < 1D) safeVolatility = 1D;
        
        CryptoCurrency c = new CryptoCurrency(name, price, safeVolatility, isFake);
        c.fairPrice = price;
        c.momentum = 0D;
        c.buyPressure = 0D;
        c.change1h = 0D;
        c.change24h = 0D;
        c.previousHourPrice = price;
        c.previousDayPrice = price;
        c.eventMultiplier = 1D;
        c.eventName = "";
        c.eventUntil = 0L;
        c.initialPrice = price;
        c.priceFloor = price * 0.05D;
        c.priceCeiling = price * 20D;
        
        currencies.put(name, c);
        marketHistory.put(name, new ArrayList<>());
        marketHistory.get(name).add(new PricePoint(System.currentTimeMillis(), price));
        
        setDirty();
        return true;
    }

    public boolean removeCurrency(String name) {
        if (name == null || name.equals("BitCoin") || name.equals("Ethereum") || name.equals("Solana")) return false;
        if (currencies.remove(name) != null) {
            marketHistory.remove(name);
            priceCheckpoints.remove(name);
            for (Map<String, Double> map : playerHoldings.values()) map.remove(name);
            setDirty();
            return true;
        }
        return false;
    }

    public boolean setCurrencyPrice(String name, double price) {
        CryptoCurrency c = currencies.get(name);
        if (c == null || !Double.isFinite(price) || price <= 0) return false;
        double newPrice = clampToMarketLimits(price, c);
        c.price = newPrice;
        c.fairPrice = c.price;
        c.previousHourPrice = c.price;
        c.previousDayPrice = c.price;
        c.momentum = 0D;
        c.buyPressure = 0D;
        c.change1h = 0D;
        c.change24h = 0D;
        c.eventMultiplier = 1D;
        c.eventName = "";
        c.eventUntil = 0L;
        c.volume24h = 0D;
        c.marketCap = c.price * c.totalSupply;
        c.lastUpdate = System.currentTimeMillis();
        c.dailyLow = c.price;
        c.dailyHigh = c.price;
        // initialPrice и защитные границы НЕ меняются обычной установкой цены.
        c.priceFloor = Math.max(0.00000001D, c.initialPrice * 0.05D);
        c.priceCeiling = Math.min(MAX_PRICE, c.initialPrice * 20D);
        // Очищаем историю только для новой начальной цены? Лучше добавить точку.
        List<PricePoint> history = marketHistory.get(name);
        if (history != null) {
            history.clear();
            history.add(new PricePoint(System.currentTimeMillis(), c.price));
        }
        setDirty();
        return true;
    }

    public boolean setCurrencyVolatility(String name, double volatility) {
        CryptoCurrency c = currencies.get(name);
        if (c == null || !Double.isFinite(volatility)) return false;
        c.volatility = clamp(Math.abs(volatility), 1D, 30D);
        setDirty();
        return true;
    }

    public void forceUpdatePrices(double changePercent) {
        if (!Double.isFinite(changePercent)) return;
        double clampedChange = clamp(changePercent, -500D, 500D);
        double factor = 1D + clampedChange / 100D;
        long now = System.currentTimeMillis();
        for (CryptoCurrency c : currencies.values()) {
            if (!c.isActive) continue;
            double newPrice = clampToMarketLimits(c.price * factor, c);
            c.price = newPrice;
            c.fairPrice = c.price;
            c.momentum = 0;
            c.change1h = clampedChange;
            c.change24h = clampedChange;
            c.lastUpdate = now;
            c.dailyLow = Math.min(c.dailyLow, c.price);
            c.dailyHigh = Math.max(c.dailyHigh, c.price);
            // Добавляем новую точку, но не очищаем историю
            List<PricePoint> history = marketHistory.get(c.name);
            if (history != null) {
                history.add(new PricePoint(now, c.price));
                // Ограничиваем размер истории
                while (history.size() > MAX_HISTORY) history.remove(0);
            }
        }
        setDirty();
    }

    public void updatePrices(boolean isPayDay) {
        if (isPayDay) {
            Random random = new Random(marketSeed ^ System.currentTimeMillis());
            for (CryptoCurrency c : currencies.values()) {
                if (!c.isActive) continue;
                double shock = (random.nextDouble() - 0.45D) * (c.isFake ? 0.06D : 0.03D);
                double newPrice = clampPrice(c.fairPrice * (1D + shock));
                newPrice = Math.max(newPrice, c.priceFloor);
                newPrice = Math.min(newPrice, c.priceCeiling);
                c.fairPrice = newPrice;
            }
            setDirty();
        }
        tickMarket(System.currentTimeMillis() + MARKET_STEP_MS);
    }

    public boolean resetToInitialPrice(String name) {
        CryptoCurrency c = currencies.get(name);
        if (c == null) return false;
        double newPrice = c.initialPrice;
        return setCurrencyPrice(name, newPrice);
    }

    public int resetAllToInitialPrice() {
        int count = 0;
        for (CryptoCurrency c : currencies.values()) {
            if (resetToInitialPrice(c.name)) count++;
        }
        return count;
    }

    // ===== READ API =====

    public CryptoCurrency getCurrency(String name) { return currencies.get(name); }
    public Map<String, CryptoCurrency> getCurrencies() { return currencies; }

    public Map<String, List<Double>> getPriceHistory() {
        Map<String, List<Double>> result = new LinkedHashMap<>();
        for (Map.Entry<String, List<PricePoint>> e : marketHistory.entrySet()) {
            List<Double> values = new ArrayList<>();
            for (PricePoint p : e.getValue()) values.add(p.price());
            result.put(e.getKey(), values);
        }
        return result;
    }

    public List<PricePoint> getTimedPriceHistory(String currencyName) {
        return Collections.unmodifiableList(marketHistory.getOrDefault(currencyName, List.of()));
    }

    public MarketSnapshot getSnapshot(String currencyName) {
        CryptoCurrency c = currencies.get(currencyName);
        if (c == null) return null;
        return new MarketSnapshot(c.name, c.price, c.change1h, c.change24h, 
            c.volume24h, c.liquidity, c.momentum, c.eventName, c.dailyLow, c.dailyHigh);
    }

    public double getHoldings(UUID playerId, String currencyName) {
        Map<String, Double> holdings = playerHoldings.get(playerId);
        return holdings == null ? 0D : Math.max(0D, holdings.getOrDefault(currencyName, 0D));
    }

    public Map<String, Double> getAllHoldings(UUID playerId) {
        return Collections.unmodifiableMap(playerHoldings.getOrDefault(playerId, Map.of()));
    }

    public double getTotalPortfolioValue(UUID playerId) {
        Map<String, Double> holdings = playerHoldings.get(playerId);
        if (holdings == null) return 0D;
        double total = 0D;
        for (Map.Entry<String, Double> entry : holdings.entrySet()) {
            CryptoCurrency c = currencies.get(entry.getKey());
            double amount = entry.getValue();
            if (c != null && c.isActive && Double.isFinite(amount)) total += amount * c.price;
        }
        return Double.isFinite(total) ? Math.max(0D, total) : 0D;
    }

    public double getEstimatedSellValue(UUID playerId, String currencyName) {
        CryptoCurrency c = currencies.get(currencyName);
        double amount = getHoldings(playerId, currencyName);
        if (c == null || amount <= 0D) return 0D;
        TradeQuote q = quote(c, amount, false);
        return q == null ? 0D : q.total();
    }

    // ===== СОХРАНЕНИЕ =====

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putInt("dataVersion", DATA_VERSION);
        tag.putLong("lastMarketUpdate", lastMarketUpdate);
        tag.putLong("marketSeed", marketSeed);

        CompoundTag currenciesTag = new CompoundTag();
        for (Map.Entry<String, CryptoCurrency> entry : currencies.entrySet()) {
            currenciesTag.put(entry.getKey(), entry.getValue().save());
        }
        tag.put("currencies", currenciesTag);

        CompoundTag holdingsTag = new CompoundTag();
        for (Map.Entry<UUID, Map<String, Double>> entry : playerHoldings.entrySet()) {
            CompoundTag playerTag = new CompoundTag();
            for (Map.Entry<String, Double> holding : entry.getValue().entrySet()) {
                if (Double.isFinite(holding.getValue()) && holding.getValue() > 0D) {
                    playerTag.putDouble(holding.getKey(), holding.getValue());
                }
            }
            if (!playerTag.isEmpty()) {
                holdingsTag.put(entry.getKey().toString(), playerTag);
            }
        }
        tag.put("holdings", holdingsTag);

        CompoundTag historyTag = new CompoundTag();
        for (Map.Entry<String, List<PricePoint>> entry : marketHistory.entrySet()) {
            ListTag list = new ListTag();
            for (PricePoint point : entry.getValue()) list.add(point.save());
            historyTag.put(entry.getKey(), list);
        }
        tag.put("historyV2", historyTag);

        return tag;
    }

    public void load(CompoundTag tag) {
        currencies.clear();
        playerHoldings.clear();
        marketHistory.clear();
        priceCheckpoints.clear();

        if (tag == null) {
            initDefaultCurrencies();
            return;
        }

        lastMarketUpdate = tag.contains("lastMarketUpdate") ? tag.getLong("lastMarketUpdate") : System.currentTimeMillis();
        marketSeed = tag.contains("marketSeed") ? tag.getLong("marketSeed") : new Random().nextLong();

        if (tag.contains("currencies")) {
            CompoundTag currenciesTag = tag.getCompound("currencies");
            for (String key : currenciesTag.getAllKeys()) {
                CryptoCurrency c = CryptoCurrency.load(currenciesTag.getCompound(key));
                if (!c.name.isBlank()) currencies.put(c.name, c);
            }
        }

        if (tag.contains("holdings")) {
            CompoundTag holdingsTag = tag.getCompound("holdings");
            for (String key : holdingsTag.getAllKeys()) {
                try {
                    UUID uuid = UUID.fromString(key);
                    CompoundTag playerTag = holdingsTag.getCompound(key);
                    Map<String, Double> holdings = new HashMap<>();
                    for (String currencyKey : playerTag.getAllKeys()) {
                        double value = playerTag.getDouble(currencyKey);
                        if (Double.isFinite(value) && value > MIN_TRADE_UNITS) holdings.put(currencyKey, value);
                    }
                    if (!holdings.isEmpty()) playerHoldings.put(uuid, holdings);
                } catch (IllegalArgumentException ignored) {}
            }
        }

        if (tag.contains("historyV2")) {
            CompoundTag historyTag = tag.getCompound("historyV2");
            for (String key : historyTag.getAllKeys()) {
                ListTag list = historyTag.getList(key, Tag.TAG_COMPOUND);
                List<PricePoint> history = new ArrayList<>();
                for (Tag t : list) history.add(PricePoint.load((CompoundTag) t));
                history.sort(Comparator.comparingLong(PricePoint::timestamp));
                while (history.size() > MAX_HISTORY) history.remove(0);
                marketHistory.put(key, history);
            }
        } else if (tag.contains("history")) {
            CompoundTag old = tag.getCompound("history");
            long now = System.currentTimeMillis();
            for (String key : old.getAllKeys()) {
                ListTag list = old.getList(key, Tag.TAG_DOUBLE);
                List<PricePoint> history = new ArrayList<>();
                long start = now - Math.max(1, list.size()) * 60000L;
                for (int i = 0; i < list.size(); i++) {
                    history.add(new PricePoint(start + i * 60000L, clampPrice(list.getDouble(i))));
                }
                marketHistory.put(key, history);
            }
        }

        if (tag.contains("priceCheckpoints")) {
            CompoundTag checkpointsTag = tag.getCompound("priceCheckpoints");
            for (String key : checkpointsTag.getAllKeys()) {
                priceCheckpoints.put(key, checkpointsTag.getDouble(key));
            }
        }

        for (CryptoCurrency c : currencies.values()) {
            marketHistory.computeIfAbsent(c.name, k -> new ArrayList<>());

            // Миграция старых сохранений: до версии 4 initialPrice мог быть 0,
            // а в старом формате priceCheckpoints уже хранил исходную цену.
            double checkpoint = priceCheckpoints.getOrDefault(c.name, 0D);
            if (!(c.initialPrice > 0D) || !Double.isFinite(c.initialPrice)) {
                if (checkpoint > 0D && Double.isFinite(checkpoint)) c.initialPrice = checkpoint;
                else c.initialPrice = defaultInitialPrice(c.name, c.price);
            }
            c.priceFloor = Math.max(0.00000001D, c.initialPrice * 0.05D);
            c.priceCeiling = Math.min(MAX_PRICE, c.initialPrice * 20D);
            c.price = clampToMarketLimits(c.price, c);
            c.fairPrice = clampToMarketLimits(c.fairPrice > 0D ? c.fairPrice : c.price, c);
            c.dailyLow = c.dailyLow > 0D ? Math.max(c.priceFloor, c.dailyLow) : c.price;
            c.dailyHigh = c.dailyHigh > 0D ? Math.min(c.priceCeiling, c.dailyHigh) : c.price;
        }
        
        if (currencies.isEmpty()) initDefaultCurrencies();
    }
    public boolean addToPrice(String name, double amount) {
        CryptoCurrency c = currencies.get(name);
        if (c == null || !Double.isFinite(amount)) return false;
        double newPrice = c.price + amount;
        newPrice = clampPrice(newPrice);
        newPrice = Math.max(newPrice, c.priceFloor);
        newPrice = Math.min(newPrice, c.priceCeiling);
        return setCurrencyPrice(name, newPrice);
    }

    public boolean subtractFromPrice(String name, double amount) {
        return addToPrice(name, -amount);
    }

    public boolean setPriceFloor(String name, double floor) {
        CryptoCurrency c = currencies.get(name);
        if (c == null || !Double.isFinite(floor) || floor <= 0) return false;
        c.priceFloor = floor;
        if (c.price < c.priceFloor) {
            c.price = c.priceFloor;
            c.fairPrice = c.price;
        }
        setDirty();
        return true;
    }

    public boolean setPriceCeiling(String name, double ceiling) {
        CryptoCurrency c = currencies.get(name);
        if (c == null || !Double.isFinite(ceiling) || ceiling <= 0) return false;
        c.priceCeiling = ceiling;
        if (c.price > c.priceCeiling) {
            c.price = c.priceCeiling;
            c.fairPrice = c.price;
        }
        setDirty();
        return true;
    }

    public boolean resetDaily(String name) {
        CryptoCurrency c = currencies.get(name);
        if (c == null) return false;
        c.dailyLow = c.price;
        c.dailyHigh = c.price;
        c.dailyResetTime = System.currentTimeMillis();
        setDirty();
        return true;
    }

    // ===== HELPERS =====

    private static double clampToMarketLimits(double value, CryptoCurrency c) {
        double safe = clampPrice(value);
        return clamp(safe, Math.max(0.00000001D, c.priceFloor), Math.min(MAX_PRICE, c.priceCeiling));
    }

    private static double defaultInitialPrice(String name, double fallback) {
        return switch (name) {
            case "BitCoin" -> 45000D;
            case "Ethereum" -> 2500D;
            case "Solana" -> 120D;
            case "DogeCoin" -> 0.15D;
            case "ShibaInu" -> 0.000025D;
            case "PepeCoin" -> 0.0008D;
            case "Floki" -> 0.0002D;
            default -> fallback > 0D && Double.isFinite(fallback) ? fallback : 1D;
        };
    }

    private static double clampPrice(double value) { return clamp(safe(value), 0.00000001D, MAX_PRICE); }
    private static double safe(double value) { return Double.isFinite(value) ? value : 0D; }
    private static double clamp(double value, double min, double max) { return Math.max(min, Math.min(max, value)); }
    private static double percent(double old, double now) { return old <= 0D ? 0D : clamp((now - old) / old * 100D, -100000D, 100000D); }
    private static long safeRubleAmount(double value) {
        if (!Double.isFinite(value) || value <= 0D) return 0L;
        if (value >= Long.MAX_VALUE) return Long.MAX_VALUE;
        return Math.max(1L, (long) Math.floor(value));
    }
    private static String formatUnits(double value) { return value >= 1D ? String.format("%.4f", value) : String.format("%.8f", value); }
    private static String formatMoney(double value) { return String.format("%.2f", Math.max(0D, value)); }

    private Random deterministicRandom(String currency, long bucket) {
        long seed = marketSeed ^ ((long) currency.hashCode() * 0x9E3779B97F4A7C15L) ^ bucket;
        return new Random(seed);
    }

    private static double gaussian(Random random) {
        double u = Math.max(1E-12D, random.nextDouble());
        double v = Math.max(1E-12D, random.nextDouble());
        return Math.sqrt(-2D * Math.log(u)) * Math.cos(2D * Math.PI * v);
    }
}
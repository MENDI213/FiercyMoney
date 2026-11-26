package com.mendi.russianmoneymod.phone.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.bank.data.BankSystem;
import com.mendi.russianmoneymod.bank.item.BankCardItem;
import com.mendi.russianmoneymod.phone.gui.PhoneScreen;
import com.mendi.russianmoneymod.tax.data.TaxManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record PhoneDataSyncPacket(int balance, int offshoreBalance, String accountNumber, boolean frozen,
                                  boolean hasOffshore, boolean hasStandart, boolean hasGold, boolean hasPlatinum,
                                  List<TaxEntryData> taxes, boolean hasAccount) implements CustomPacketPayload {

    public static class TaxEntryData {
        public String id;
        public String name;
        public int amount;
        public boolean paid;
        public String timeLeft;
        public String type;
        public String plotName;

        public TaxEntryData(String id, String name, int amount, boolean paid, String timeLeft, String type, String plotName) {
            this.id = id != null ? id : "";
            this.name = name != null ? name : "Налог";
            this.amount = amount;
            this.paid = paid;
            this.timeLeft = timeLeft != null ? timeLeft : "";
            this.type = type != null ? type : "unknown";
            this.plotName = plotName;
        }
    }

    public static final Type<PhoneDataSyncPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(RussianMoneyMod.MODID, "phone_data_sync"));
    public static final StreamCodec<FriendlyByteBuf, PhoneDataSyncPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeInt(pkt.balance);
            buf.writeInt(pkt.offshoreBalance);
            buf.writeUtf(pkt.accountNumber != null ? pkt.accountNumber : "Нет счета", 64);
            buf.writeBoolean(pkt.frozen);
            buf.writeBoolean(pkt.hasOffshore);
            buf.writeBoolean(pkt.hasStandart);
            buf.writeBoolean(pkt.hasGold);
            buf.writeBoolean(pkt.hasPlatinum);
            buf.writeInt(pkt.taxes != null ? pkt.taxes.size() : 0);
            if (pkt.taxes != null) {
                for (TaxEntryData tax : pkt.taxes) {
                    buf.writeUtf(tax.id != null ? tax.id : "", 64);
                    buf.writeUtf(tax.name != null ? tax.name : "", 128);
                    buf.writeInt(tax.amount);
                    buf.writeBoolean(tax.paid);
                    buf.writeUtf(tax.timeLeft != null ? tax.timeLeft : "", 64);
                    buf.writeUtf(tax.type != null ? tax.type : "", 32);
                    buf.writeUtf(tax.plotName != null ? tax.plotName : "", 64);
                }
            }
            buf.writeBoolean(pkt.hasAccount);
        },
        buf -> {
            int balance = buf.readInt();
            int offshoreBalance = buf.readInt();
            String accountNumber = buf.readUtf(64);
            boolean frozen = buf.readBoolean();
            boolean hasOffshore = buf.readBoolean();
            boolean hasStandart = buf.readBoolean();
            boolean hasGold = buf.readBoolean();
            boolean hasPlatinum = buf.readBoolean();
            int taxCount = buf.readInt();
            List<TaxEntryData> taxes = new ArrayList<>();
            for (int i = 0; i < taxCount; i++) {
                String id = buf.readUtf(64);
                String name = buf.readUtf(128);
                int amount = buf.readInt();
                boolean paid = buf.readBoolean();
                String timeLeft = buf.readUtf(64);
                String type = buf.readUtf(32);
                String plotName = buf.readUtf(64);
                if (plotName.isEmpty()) plotName = null;
                taxes.add(new TaxEntryData(id, name, amount, paid, timeLeft, type, plotName));
            }
            boolean hasAccount = buf.readBoolean();
            return new PhoneDataSyncPacket(balance, offshoreBalance, accountNumber, frozen,
                hasOffshore, hasStandart, hasGold, hasPlatinum, taxes, hasAccount);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final PhoneDataSyncPacket packet, final IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            try {
                PhoneScreen.setData(
                    packet.balance,
                    packet.offshoreBalance,
                    packet.accountNumber,
                    packet.frozen,
                    packet.hasOffshore,
                    packet.hasStandart,
                    packet.hasGold,
                    packet.hasPlatinum,
                    packet.taxes,
                    packet.hasAccount
                );
            } catch (Exception e) {
                RussianMoneyMod.LOGGER.error("Ошибка обработки PhoneDataSyncPacket: {}", e.getMessage());
            }
        });
    }

    public static void send(ServerPlayer player) {
        try {
            UUID playerId = player.getUUID();
            var bank = BankSystem.get(player.level());
            var account = bank.getAccount(playerId);
            var offshore = bank.getOffshoreAccount(playerId);

            boolean hasAccount = account != null;
            int balance = account != null ? (int) account.getBalance() : 0;
            int offshoreBalance = offshore != null ? (int) offshore.getBalance() : 0;
            String accNum = account != null ? account.getAccountNumber() : "Нет счета";
            boolean frozen = account != null && account.isFrozen();
            boolean hasOffshore = offshore != null;

            boolean hasStandart = false, hasGold = false, hasPlatinum = false;
            if (player.getInventory() != null) {
                for (ItemStack stack : player.getInventory().items) {
                    if (stack != null && !stack.isEmpty() && stack.getItem() instanceof BankCardItem) {
                        UUID owner = BankCardItem.getOwner(stack);
                        if (owner != null && owner.equals(playerId)) {
                            String type = BankCardItem.getCardType(stack);
                            if ("Standart".equals(type)) hasStandart = true;
                            else if ("Gold".equals(type)) hasGold = true;
                            else if ("Platinum".equals(type)) hasPlatinum = true;
                        }
                    }
                }
            }

            List<TaxEntryData> taxData = new ArrayList<>();
            try {
                var taxManager = TaxManager.get(player.level());
                if (taxManager != null) {
                    List<TaxManager.TaxEntry> taxes = taxManager.getTaxes(playerId);
                    if (taxes != null) {
                        for (TaxManager.TaxEntry entry : taxes) {
                            if (entry != null) {
                                taxData.add(new TaxEntryData(
                                    entry.id != null ? entry.id : "",
                                    entry.name != null ? entry.name : "Налог",
                                    entry.getCurrentAmount(),
                                    entry.isPaid(),
                                    entry.getFormattedTimeLeft() != null ? entry.getFormattedTimeLeft() : "",
                                    entry.type != null ? entry.type : "unknown",
                                    entry.plotName
                                ));
                            }
                        }
                    }
                }
            } catch (Exception e) {
                RussianMoneyMod.LOGGER.error("Ошибка получения налогов для {}: {}", player.getName().getString(), e.getMessage());
            }

            PacketDistributor.sendToPlayer(player, new PhoneDataSyncPacket(
                balance, offshoreBalance, accNum, frozen,
                hasOffshore, hasStandart, hasGold, hasPlatinum,
                taxData, hasAccount
            ));
        } catch (Exception e) {
            RussianMoneyMod.LOGGER.error("Ошибка отправки PhoneDataSyncPacket для {}: {}", player.getName().getString(), e.getMessage());
        }
    }
}
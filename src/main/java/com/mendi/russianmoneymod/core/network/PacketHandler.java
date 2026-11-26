package com.mendi.russianmoneymod.core.network;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.network.BlindfoldSyncPacket;
import com.mendi.russianmoneymod.bank.crypto.CryptoBuyPacket;
import com.mendi.russianmoneymod.bank.crypto.CryptoDataPacket;
import com.mendi.russianmoneymod.bank.crypto.CryptoDataRequestPacket;
import com.mendi.russianmoneymod.bank.crypto.CryptoSellPacket;
import com.mendi.russianmoneymod.bank.network.ATMOperationPacket;
import com.mendi.russianmoneymod.bank.network.BalanceSyncPacket;
import com.mendi.russianmoneymod.market.MarketBuyPacket;
import com.mendi.russianmoneymod.market.MarketListPacket;
import com.mendi.russianmoneymod.market.MarketListRequestPacket;
import com.mendi.russianmoneymod.market.MarketRemovePacket;
import com.mendi.russianmoneymod.notification.NotificationPacket;
import com.mendi.russianmoneymod.phone.network.*;
import com.mendi.russianmoneymod.police.search.*;
import com.mendi.russianmoneymod.wanted.network.WantedRequestPacket;
import com.mendi.russianmoneymod.wanted.network.WantedSyncPacket;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = RussianMoneyMod.MODID)
public class PacketHandler {
    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final var registrar = event.registrar("1");

        // ---- Пакеты для клиента (сервер → клиент) ----
        registrar.playToClient(
            BalanceSyncPacket.TYPE,
            BalanceSyncPacket.STREAM_CODEC,
            BalanceSyncPacket::handle
        );

        registrar.playToClient(
            WantedSyncPacket.TYPE,
            WantedSyncPacket.STREAM_CODEC,
            WantedSyncPacket::handle
        );

        registrar.playToClient(
            PhoneDataSyncPacket.TYPE,
            PhoneDataSyncPacket.STREAM_CODEC,
            PhoneDataSyncPacket::handle
        );

        registrar.playToClient(
            PhonePlayerListPacket.TYPE,
            PhonePlayerListPacket.STREAM_CODEC,
            PhonePlayerListPacket::handle
        );

        registrar.playToClient(
            MarketListPacket.TYPE,
            MarketListPacket.STREAM_CODEC,
            MarketListPacket::handle
        );

        // ===== УВЕДОМЛЕНИЯ - РАСКОММЕНТИРОВАНО! =====
        registrar.playToClient(
            NotificationPacket.TYPE,
            NotificationPacket.STREAM_CODEC,
            NotificationPacket::handle
        );

        // ---- Пакеты для сервера (клиент → сервер) ----
        registrar.playToServer(
            ATMOperationPacket.TYPE,
            ATMOperationPacket.STREAM_CODEC,
            ATMOperationPacket::handle
        );

        registrar.playToServer(
            WantedRequestPacket.TYPE,
            WantedRequestPacket.STREAM_CODEC,
            WantedRequestPacket::handle
        );

        // ---- Пакеты телефона ----
        registrar.playToServer(
            PhoneAppSwitchPacket.TYPE,
            PhoneAppSwitchPacket.STREAM_CODEC,
            PhoneAppSwitchPacket::handle
        );

        registrar.playToServer(
            PhoneTransferPacket.TYPE,
            PhoneTransferPacket.STREAM_CODEC,
            PhoneTransferPacket::handle
        );

        registrar.playToServer(
            PhoneBuyCardPacket.TYPE,
            PhoneBuyCardPacket.STREAM_CODEC,
            PhoneBuyCardPacket::handle
        );

        registrar.playToServer(
            PhoneCreateOffshorePacket.TYPE,
            PhoneCreateOffshorePacket.STREAM_CODEC,
            PhoneCreateOffshorePacket::handle
        );

        registrar.playToServer(
            PhoneOffshoreDepositPacket.TYPE,
            PhoneOffshoreDepositPacket.STREAM_CODEC,
            PhoneOffshoreDepositPacket::handle
        );

        registrar.playToServer(
            PhoneOffshoreWithdrawPacket.TYPE,
            PhoneOffshoreWithdrawPacket.STREAM_CODEC,
            PhoneOffshoreWithdrawPacket::handle
        );

        registrar.playToServer(
            PhonePayTaxPacket.TYPE,
            PhonePayTaxPacket.STREAM_CODEC,
            PhonePayTaxPacket::handle
        );

        registrar.playToServer(
            PhonePayAllTaxesPacket.TYPE,
            PhonePayAllTaxesPacket.STREAM_CODEC,
            PhonePayAllTaxesPacket::handle
        );

        registrar.playToServer(
            PhonePlayerListRequestPacket.TYPE,
            PhonePlayerListRequestPacket.STREAM_CODEC,
            PhonePlayerListRequestPacket::handle
        );

        // ---- Пакеты маркетплейса ----
        registrar.playToServer(
            MarketListRequestPacket.TYPE,
            MarketListRequestPacket.STREAM_CODEC,
            MarketListRequestPacket::handle
        );

        registrar.playToServer(
            MarketBuyPacket.TYPE,
            MarketBuyPacket.STREAM_CODEC,
            MarketBuyPacket::handle
        );

        registrar.playToServer(
            MarketRemovePacket.TYPE,
            MarketRemovePacket.STREAM_CODEC,
            MarketRemovePacket::handle
        );

        registrar.playToClient(
            BlindfoldSyncPacket.TYPE,
            BlindfoldSyncPacket.STREAM_CODEC,
            BlindfoldSyncPacket::handle
        );

        registrar.playToServer(SearchSeizePacket.TYPE, SearchSeizePacket.STREAM_CODEC, SearchSeizePacket::handle);
        registrar.playToServer(SearchSeizeAllPacket.TYPE, SearchSeizeAllPacket.STREAM_CODEC, SearchSeizeAllPacket::handle);
        registrar.playToClient(SearchOpenPacket.TYPE, SearchOpenPacket.STREAM_CODEC, SearchOpenPacket::handle);
    }
}
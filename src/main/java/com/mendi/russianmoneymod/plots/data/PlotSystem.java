package com.mendi.russianmoneymod.plots.data;

import com.mendi.russianmoneymod.RussianMoneyMod;
import com.mendi.russianmoneymod.core.util.EconomyUtils;
//import com.mendi.russianmoneymod.plots.PlotSystem.Plot;
import com.mendi.russianmoneymod.tax.data.TaxManager;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlotSystem extends SavedData {
    private static final String DATA_NAME = RussianMoneyMod.MODID + "_plots";
    private final Map<String, Plot> plots = new HashMap<>();

    public static PlotSystem get(Level level) {
        if (level.isClientSide) return new PlotSystem();
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(
                PlotSystem::new,
                (tag, provider) -> {
                    PlotSystem ps = new PlotSystem();
                    ListTag list = tag.getList("plots", Tag.TAG_COMPOUND);

                    for (Tag t : list) {
                        CompoundTag ct = (CompoundTag) t;
                        Plot p = new Plot(
                            ct.getString("name"),
                            BlockPos.of(ct.getLong("pos")),
                            ct.getInt("price")
                        );

                        if (ct.contains("ownerId")) {
                            p.ownerId = UUID.fromString(ct.getString("ownerId"));
                            p.ownerName = ct.getString("ownerName");
                        }

                        ps.plots.put(p.name, p);
                    }

                    return ps;
                }
            ),
            DATA_NAME
        );
    }

    public PlotSystem() {}

    public static class Plot {
        public String name;
        public BlockPos pos;
        public int price;
        public UUID ownerId;
        public String ownerName;

        public Plot(String name, BlockPos pos, int price) {
            this.name = name;
            this.pos = pos;
            this.price = price;
        }
        public boolean isForSale() { return ownerId == null; }
    }

    public boolean createPlot(String name, BlockPos pos, int price, ServerPlayer creator) {
        if (plots.containsKey(name)) return false;
        plots.put(name, new Plot(name, pos, price));
        setDirty();
        RussianMoneyMod.LOGGER.info("Участок {} создан {} по цене {}", name, creator.getName().getString(), price);
        return true;
    }

    public boolean deletePlot(String name) {
        if (!plots.containsKey(name)) return false;
        plots.remove(name);
        setDirty();
        return true;
    }

    public boolean buyPlot(ServerPlayer buyer, String name) {
        Plot plot = plots.get(name);
        if (plot == null) {
            buyer.sendSystemMessage(Component.literal("§cУчасток не найден!"));
            return false;
        }
        if (!plot.isForSale()) {
            buyer.sendSystemMessage(Component.literal("§cЭтот участок уже куплен!"));
            return false;
        }
        if (!EconomyUtils.takeCash(buyer, plot.price)) {
            return false;
        }
        plot.ownerId = buyer.getUUID();
        plot.ownerName = buyer.getName().getString();
        var taxManager = TaxManager.get(buyer.level());
        taxManager.addPlotTax(buyer.getUUID(), name, plot.price);
        setDirty();
        buyer.sendSystemMessage(Component.literal("§aУчасток '" + name + "' куплен!"));
        return true;
    }

    public boolean sellPlot(ServerPlayer seller, String name) {
        Plot plot = plots.get(name);
        if (plot == null) {
            seller.sendSystemMessage(Component.literal("§cУчасток не найден!"));
            return false;
        }
        if (!seller.getUUID().equals(plot.ownerId)) {
            seller.sendSystemMessage(Component.literal("§cВы не владелец этого участка!"));
            return false;
        }
        int refund = plot.price / 2;
        EconomyUtils.depositToBank(seller, refund);
        plot.ownerId = null;
        plot.ownerName = null;
        var taxManager = TaxManager.get(seller.level());
        taxManager.removePlotTax(seller.getUUID(), name);
        setDirty();
        seller.sendSystemMessage(Component.literal("§aУчасток продан! На счёт зачислено " + refund + "₽"));
        return true;
    }

    @Nullable
    public String getPlotText(ServerPlayer player) {
        for (Plot p : plots.values()) {
            if (player.blockPosition().closerThan(p.pos, 10)) {
                if (p.ownerId != null && p.ownerId.equals(player.getUUID())) {
                    return null;
                }
                if (p.isForSale()) {
                    return "§6§lУчасток: " + p.name + "\n§eЦена: " + p.price + "₽\n§a/plotbuy " + p.name;
                } else {
                    return "§a§lУчасток: " + p.name + "\n§fВладелец: " + p.ownerName;
                }
            }
        }
        return null;
    }

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (Plot p : plots.values()) {
            CompoundTag ct = new CompoundTag();
            ct.putString("name", p.name);
            ct.putLong("pos", p.pos.asLong());
            ct.putInt("price", p.price);
            if (p.ownerId != null) {
                ct.putString("ownerId", p.ownerId.toString());
                ct.putString("ownerName", p.ownerName);
            }
            list.add(ct);
        }
        tag.put("plots", list);
        return tag;
    }
}
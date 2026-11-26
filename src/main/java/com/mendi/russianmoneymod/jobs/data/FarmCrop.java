package com.mendi.russianmoneymod.jobs.data;

public class FarmCrop {
    public enum CropType {
        WHEAT, POTATO, CARROT, BEETROOT
    }

    public final CropType type;
    public final String displayName;
    public int amount;

    public FarmCrop(CropType type, int amount) {
        this.type = type;
        this.displayName = switch (type) {
            case WHEAT -> "§eПшеница";
            case POTATO -> "§6Картофель";
            case CARROT -> "§cМорковь";
            case BEETROOT -> "§dСвёкла";
        };
        this.amount = amount;
    }
}
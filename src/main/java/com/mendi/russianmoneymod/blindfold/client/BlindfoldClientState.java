package com.mendi.russianmoneymod.blindfold.client;

public final class BlindfoldClientState {
    private static boolean blinded;

    private BlindfoldClientState() {}

    public static boolean isBlinded() {
        return blinded;
    }

    public static void setBlinded(boolean value) {
        blinded = value;
    }
}

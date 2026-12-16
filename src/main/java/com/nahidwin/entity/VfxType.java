package com.nahidwin.entity;

public enum VfxType {
    SIGIL, SKY_SIGIL, MARK, BEAM, SHOCKRING, HAND, FLOATING_BLOCK;

    public static VfxType byId(int id) {
        return values()[Math.floorMod(id, values().length)];
    }
}

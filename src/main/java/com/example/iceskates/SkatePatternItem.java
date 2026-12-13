package com.example.iceskates;

import net.minecraft.world.item.Item;

public class SkatePatternItem extends Item {
    private final String patternId;

    public SkatePatternItem(String patternId, Properties properties) {
        super(properties);
        this.patternId = patternId;
    }

    public String getPatternId() {
        return patternId;
    }
}

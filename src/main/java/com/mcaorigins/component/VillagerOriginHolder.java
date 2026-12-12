package com.mcaorigins.component;

import com.mcaorigins.inheritance.OriginInheritanceData;

/**
 * Duck interface mixed into VillagerEntityMCA for rock-solid vanilla DataTracker sync
 * and custom NBT persistence (survives Carry On, Villager Editor, Waystones, and reloads).
 */
public interface VillagerOriginHolder {
    OriginInheritanceData mcaOrigins$getOriginData();

    void mcaOrigins$setOriginData(OriginInheritanceData data);
}

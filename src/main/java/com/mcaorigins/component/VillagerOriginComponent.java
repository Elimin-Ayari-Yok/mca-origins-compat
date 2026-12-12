package com.mcaorigins.component;

import com.mcaorigins.inheritance.OriginInheritanceData;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

public interface VillagerOriginComponent extends AutoSyncedComponent {
    OriginInheritanceData getData();

    void setData(OriginInheritanceData data);

    default boolean isInitialized() {
        return getData().isInitialized();
    }
}

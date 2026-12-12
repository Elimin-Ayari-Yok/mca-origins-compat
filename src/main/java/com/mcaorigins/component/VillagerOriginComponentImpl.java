package com.mcaorigins.component;

import com.mcaorigins.inheritance.OriginInheritanceData;
import net.conczin.mca.entity.VillagerEntityMCA;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;

public class VillagerOriginComponentImpl implements VillagerOriginComponent {
    private final VillagerEntityMCA owner;
    private OriginInheritanceData data = OriginInheritanceData.uninitialized();

    public VillagerOriginComponentImpl(VillagerEntityMCA owner) {
        this.owner = owner;
    }

    @Override
    public OriginInheritanceData getData() {
        return data;
    }

    @Override
    public void setData(OriginInheritanceData data) {
        this.data = data != null ? data : OriginInheritanceData.uninitialized();
        McaOriginsComponents.VILLAGER_ORIGIN.sync(this.owner);
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registryLookup) {
        this.data = OriginInheritanceData.fromNbt(tag);
    }

    @Override
    public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registryLookup) {
        NbtCompound serialized = this.data.toNbt();
        for (String key : serialized.getKeys()) {
            tag.put(key, serialized.get(key));
        }
    }
}

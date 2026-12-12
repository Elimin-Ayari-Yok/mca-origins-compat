package com.mcaorigins.inheritance;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Serializable snapshot of an MCA child/villager's inherited Origin and rolled powers.
 * Stored both in the VillagerOriginComponent (CCA) and inside MCA's BABY_NBT tag.
 */
public final class OriginInheritanceData {
    public static final String NBT_ROOT_KEY = "mca_origins_data";
    public static final Identifier HUMAN_ORIGIN_ID = Identifier.of("origins", "human");
    public static final Identifier ENDERIAN_ORIGIN_ID = Identifier.of("origins", "enderian");
    public static final Identifier ENDERIAN_TALL_STATURE_POWER_ID = Identifier.of("mca_origins", "enderian_tall_stature");

    private final boolean initialized;
    private final Identifier originId;
    @Nullable
    private final Identifier secondaryOriginId;
    private final List<Identifier> inheritedPowers;
    private final List<Identifier> rejectedPowers;

    public OriginInheritanceData(
            boolean initialized,
            Identifier originId,
            @Nullable Identifier secondaryOriginId,
            List<Identifier> inheritedPowers,
            List<Identifier> rejectedPowers
    ) {
        this.initialized = initialized;
        this.originId = originId != null ? originId : HUMAN_ORIGIN_ID;
        this.secondaryOriginId = secondaryOriginId;
        this.inheritedPowers = deduplicate(inheritedPowers);
        this.rejectedPowers = deduplicate(rejectedPowers);
    }

    public static OriginInheritanceData uninitialized() {
        return new OriginInheritanceData(false, HUMAN_ORIGIN_ID, null, List.of(), List.of());
    }

    public static OriginInheritanceData human() {
        return new OriginInheritanceData(true, HUMAN_ORIGIN_ID, null, List.of(), List.of());
    }

    public boolean isInitialized() {
        return initialized;
    }

    public Identifier getOriginId() {
        return originId;
    }

    @Nullable
    public Identifier getSecondaryOriginId() {
        return secondaryOriginId;
    }

    public boolean isHuman() {
        return HUMAN_ORIGIN_ID.equals(originId) && secondaryOriginId == null && inheritedPowers.isEmpty();
    }

    public boolean isHybrid() {
        return secondaryOriginId != null && !secondaryOriginId.equals(originId);
    }

    public List<Identifier> getInheritedPowers() {
        return inheritedPowers;
    }

    public List<Identifier> getRejectedPowers() {
        return rejectedPowers;
    }

    public boolean hasInheritedPower(Identifier powerId) {
        return inheritedPowers.contains(powerId);
    }

    public NbtCompound toNbt() {
        NbtCompound tag = new NbtCompound();
        tag.putBoolean("initialized", initialized);
        tag.putString("origin", originId.toString());
        if (secondaryOriginId != null) {
            tag.putString("secondary_origin", secondaryOriginId.toString());
        }
        NbtList inheritedList = new NbtList();
        for (Identifier id : inheritedPowers) {
            inheritedList.add(NbtString.of(id.toString()));
        }
        tag.put("inherited_powers", inheritedList);

        NbtList rejectedList = new NbtList();
        for (Identifier id : rejectedPowers) {
            rejectedList.add(NbtString.of(id.toString()));
        }
        tag.put("rejected_powers", rejectedList);
        return tag;
    }

    public static OriginInheritanceData fromNbt(NbtCompound tag) {
        if (tag == null || !tag.getBoolean("initialized")) {
            return uninitialized();
        }
        Identifier origin = Identifier.tryParse(tag.getString("origin"));
        if (origin == null) {
            origin = HUMAN_ORIGIN_ID;
        }
        Identifier secondary = null;
        if (tag.contains("secondary_origin", NbtElement.STRING_TYPE)) {
            secondary = Identifier.tryParse(tag.getString("secondary_origin"));
        }
        List<Identifier> inherited = readIdList(tag.getList("inherited_powers", NbtElement.STRING_TYPE));
        List<Identifier> rejected = readIdList(tag.getList("rejected_powers", NbtElement.STRING_TYPE));
        return new OriginInheritanceData(true, origin, secondary, inherited, rejected);
    }

    public static void writeIntoParentNbt(NbtCompound parentNbt, OriginInheritanceData data) {
        if (parentNbt != null && data != null && data.isInitialized()) {
            parentNbt.put(NBT_ROOT_KEY, data.toNbt());
        }
    }

    @Nullable
    public static OriginInheritanceData readFromParentNbt(@Nullable NbtCompound parentNbt) {
        if (parentNbt == null || !parentNbt.contains(NBT_ROOT_KEY, NbtElement.COMPOUND_TYPE)) {
            return null;
        }
        OriginInheritanceData data = fromNbt(parentNbt.getCompound(NBT_ROOT_KEY));
        return data.isInitialized() ? data : null;
    }

    private static List<Identifier> readIdList(NbtList list) {
        List<Identifier> result = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            Identifier parsed = Identifier.tryParse(list.getString(i));
            if (parsed != null) {
                result.add(parsed);
            }
        }
        return result;
    }

    private static List<Identifier> deduplicate(List<Identifier> input) {
        if (input == null || input.isEmpty()) {
            return List.of();
        }
        Set<Identifier> unique = new LinkedHashSet<>();
        for (Identifier id : input) {
            if (id != null) {
                unique.add(id);
            }
        }
        return Collections.unmodifiableList(new ArrayList<>(unique));
    }
}

package com.infinitystones.tensura.compat.create.space;

import com.simibubi.create.foundation.blockEntity.behaviour.inventory.VersionedInventoryWrapper;
import com.simibubi.create.foundation.fluid.SmartFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.*;

/** Shared storage of the Space Tank / Vault "link" slot: every tank (or vault) whose slot holds the same item uses one
 *  storage, in any dimension. Keys are per owner (who placed the controller) unless the key item has an anvil name,
 *  which makes it a password anyone can use. Lives on the overworld so it survives dimensions unloading. */
public final class SpaceLinks extends SavedData {
    public static final int SHARED_SLOTS = 1620;   // the slots of the largest Create vault (3x3x9 x 20)
    private static final String ID = "infinity_space_links";
    private final Map<String, SmartFluidTank> fluids = new HashMap<>();
    private final Map<String, SpaceVaultBlockEntity.Endless> items = new HashMap<>();
    private final Map<String, VersionedInventoryWrapper> wrappers = new HashMap<>();
    private final Map<String, Set<Runnable>> watchers = new HashMap<>();
    /** Elevator network: link key → sorted list of floor positions (by Y). Rebuilt on register/unregister. */
    private final Map<String, List<ElevatorFloor>> elevators = new HashMap<>();
    private HolderLookup.Provider reg;

    /** A single floor in an elevator network. */
    public record ElevatorFloor(BlockPos pos, String dimension) implements Comparable<ElevatorFloor> {
        @Override public int compareTo(ElevatorFloor o) { return Integer.compare(pos.getY(), o.pos.getY()); }
    }

    public static SpaceLinks get(Level any) {
        if (!(any instanceof ServerLevel sl)) return null;
        ServerLevel ow = sl.getServer().overworld();
        SpaceLinks d = ow.getDataStorage().computeIfAbsent(new Factory<>(SpaceLinks::new, SpaceLinks::load, null), ID);
        d.reg = ow.registryAccess();
        return d;
    }

    /** The storage key for a link item, or null (= private) when the slot is empty. */
    public static String key(ItemStack link, UUID owner, HolderLookup.Provider reg) {
        if (link.isEmpty()) return null;
        String item = link.copyWithCount(1).save(reg).toString();
        return link.has(DataComponents.CUSTOM_NAME) ? "g|" + item : "p|" + owner + "|" + item;
    }

    public SmartFluidTank fluid(String key) {
        return fluids.computeIfAbsent(key, k -> new SmartFluidTank(SpaceTankBlockEntity.CAPACITY, fs -> changed(k)));
    }

    public VersionedInventoryWrapper items(String key) {
        return wrappers.computeIfAbsent(key, k -> new VersionedInventoryWrapper(endless(k)));
    }

    private SpaceVaultBlockEntity.Endless endless(String key) {
        return items.computeIfAbsent(key, k -> new SpaceVaultBlockEntity.Endless(SHARED_SLOTS) {
            @Override protected void onContentsChanged(int slot) { changed(k); }
        });
    }

    /** Run {@code r} whenever the storage behind {@code key} changes (to resync linked tanks). Weakly held via the owner. */
    public void watch(String key, Runnable r) { watchers.computeIfAbsent(key, k -> Collections.newSetFromMap(new WeakHashMap<>())).add(r); }
    public void unwatch(String key, Runnable r) { var s = watchers.get(key); if (s != null) s.remove(r); }
    private void changed(String key) {
        setDirty();
        var s = watchers.get(key);
        if (s != null) for (Runnable r : List.copyOf(s)) r.run();
    }

    // ------------------------------------------------------------------ elevator network
    /** Register an elevator floor in the network identified by {@code linkKey}. Floors are sorted by Y. */
    public void registerElevator(String linkKey, BlockPos pos, String dimension) {
        var list = elevators.computeIfAbsent(linkKey, k -> new ArrayList<>());
        ElevatorFloor floor = new ElevatorFloor(pos, dimension);
        if (!list.contains(floor)) { list.add(floor); Collections.sort(list); setDirty(); }
    }

    /** Remove an elevator floor from its network. */
    public void unregisterElevator(String linkKey, BlockPos pos, String dimension) {
        var list = elevators.get(linkKey);
        if (list != null && list.remove(new ElevatorFloor(pos, dimension))) {
            if (list.isEmpty()) elevators.remove(linkKey);
            setDirty();
        }
    }

    /** All floors in the network, sorted bottom-to-top. Empty list when no network or key is null. */
    public List<ElevatorFloor> elevatorFloors(String linkKey) {
        return linkKey == null ? List.of() : elevators.getOrDefault(linkKey, List.of());
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        CompoundTag f = new CompoundTag(), i = new CompoundTag();
        fluids.forEach((k, t) -> { if (!t.isEmpty()) f.put(k, t.getFluid().save(reg)); });
        items.forEach((k, h) -> i.put(k, h.serializeNBT(reg)));
        tag.put("Fluids", f);
        tag.put("Items", i);
        // Save elevator networks
        CompoundTag e = new CompoundTag();
        elevators.forEach((k, list) -> {
            ListTag floors = new ListTag();
            for (ElevatorFloor floor : list) {
                CompoundTag ft = new CompoundTag();
                ft.putIntArray("Pos", new int[]{floor.pos().getX(), floor.pos().getY(), floor.pos().getZ()});
                ft.putString("Dim", floor.dimension());
                floors.add(ft);
            }
            e.put(k, floors);
        });
        tag.put("Elevators", e);
        return tag;
    }

    private static SpaceLinks load(CompoundTag tag, HolderLookup.Provider reg) {
        SpaceLinks d = new SpaceLinks();
        CompoundTag f = tag.getCompound("Fluids"), i = tag.getCompound("Items");
        for (String k : f.getAllKeys()) d.fluid(k).setFluid(FluidStack.parseOptional(reg, f.getCompound(k)));
        for (String k : i.getAllKeys()) d.endless(k).deserializeNBT(reg, i.getCompound(k));
        // Load elevator networks
        CompoundTag e = tag.getCompound("Elevators");
        for (String k : e.getAllKeys()) {
            ListTag floors = e.getList(k, Tag.TAG_COMPOUND);
            List<ElevatorFloor> list = new ArrayList<>();
            for (int j = 0; j < floors.size(); j++) {
                CompoundTag ft = floors.getCompound(j);
                int[] pos = ft.getIntArray("Pos");
                if (pos.length == 3) {
                    list.add(new ElevatorFloor(new BlockPos(pos[0], pos[1], pos[2]), ft.getString("Dim")));
                }
            }
            Collections.sort(list);
            d.elevators.put(k, list);
        }
        return d;
    }
}
package com.infinitystones.tensura.compat.create;

import com.simibubi.create.content.equipment.clipboard.ClipboardBlockItem;
import com.simibubi.create.content.equipment.clipboard.ClipboardEntry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Reads a Create clipboard (a schematic's material list) for the Creation Chest. Only called when Create is loaded. */
public final class ClipboardList {

    /** The first clipboard the player carries, hands first; empty if none. */
    public static ItemStack find(ServerPlayer p) {
        if (p.getMainHandItem().getItem() instanceof ClipboardBlockItem) return p.getMainHandItem();
        if (p.getOffhandItem().getItem() instanceof ClipboardBlockItem) return p.getOffhandItem();
        for (ItemStack s : p.getInventory().items) if (s.getItem() instanceof ClipboardBlockItem) return s;
        return ItemStack.EMPTY;
    }

    /** Every listed item with its amount, in page order (lines without an item are skipped). */
    public static List<ItemStack> read(ItemStack clipboard) {
        List<ItemStack> out = new ArrayList<>();
        for (List<ClipboardEntry> page : ClipboardEntry.readAll(clipboard))
            for (ClipboardEntry e : page)
                if (e.icon != null && !e.icon.isEmpty() && e.itemAmount > 0) out.add(e.icon.copyWithCount(e.itemAmount));
        return out;
    }

    private ClipboardList() {}
}

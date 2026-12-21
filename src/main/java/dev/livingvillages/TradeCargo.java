package dev.livingvillages;

import java.util.ArrayList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** Сохраняет материалы стройки вместе с её курсором, в том числе при смене строителя. */
final class TradeCargo extends SimpleContainer {
    private final CompoundTag project;
    private final RegistryOps<net.minecraft.nbt.Tag> ops;

    TradeCargo(ServerLevel level, CompoundTag project) {
        super(108);
        this.project = project;
        ops = RegistryOps.create(NbtOps.INSTANCE, level.registryAccess());
        var saved = project.read("cargo", ItemStack.OPTIONAL_CODEC.listOf(), ops).orElse(java.util.List.of());
        for (int i = 0; i < Math.min(saved.size(), getContainerSize()); i++) setItem(i, saved.get(i));
    }

    void save() {
        var contents = new ArrayList<ItemStack>(getContainerSize());
        for (int i = 0; i < getContainerSize(); i++) contents.add(getItem(i));
        while (!contents.isEmpty() && contents.getLast().isEmpty()) contents.removeLast();
        project.store("cargo", ItemStack.OPTIONAL_CODEC.listOf(), ops, contents);
    }

}

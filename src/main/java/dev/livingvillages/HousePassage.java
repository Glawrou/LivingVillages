package dev.livingvillages;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.DoorBlock;

/** Отделяет комнаты от двора по этажам чертежа и соединяет вход с полосой дороги. */
final class HousePassage {
    private static final java.util.Map<Blueprint, LongOpenHashSet> ROOMS = new java.util.IdentityHashMap<>();
    private final PlotLayout lot;
    private final BlockPos roadMin;
    private final BlockPos roadMax;
    private final LongOpenHashSet rooms = new LongOpenHashSet();
    private BlockPos door;
    private Direction inward;
    private boolean present;
    private boolean building;
    private int tier;
    private ConstructionSite site;

    void observeBuilder(net.minecraft.world.entity.npc.villager.Villager worker, CompoundTag data) {
        if (!data.contains("grade") && !data.contains("moving") && !data.contains("building")) site = null;
        else if (site == null || !site.owns(worker)) site = new ConstructionSite(lot.origin(), worker);
    }

    ConstructionSite siteAt(BlockPos pos) {
        return site != null && HomeEntry.within(pos, lot.origin()) && site.active() ? site : null;
    }

    HousePassage(PlotLayout lot) {
        this.lot = lot;
        var a = lot.at(0, 0, -PlotLayout.CELL);
        var b = lot.at(PlotLayout.SIZE - 1, 0, -1);
        roadMin = new BlockPos(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()));
        roadMax = new BlockPos(Math.max(a.getX(), b.getX()), a.getY(), Math.max(a.getZ(), b.getZ()));
    }

    int tier() { return tier; }

    boolean building() { return building; }

    CompoundTag snapshot() {
        var tag = new CompoundTag();
        tag.putInt("turn", lot.turn());
        tag.putInt("tier", tier);
        tag.putLong("door", door.asLong());
        tag.putBoolean("present", present);
        tag.putBoolean("building", building);
        tag.putLongArray("rooms", rooms.toLongArray());
        return tag;
    }

    void restore(CompoundTag tag) {
        int savedTier = tag.getIntOr("tier", 0);
        if (savedTier < 1 || savedTier > Blueprint.LAST || tag.getIntOr("turn", -1) != lot.turn()
            || !tag.contains("door")) return;
        var entrance = BlockPos.of(tag.getLongOr("door", 0));
        var floors = tag.getLongArray("rooms").orElse(null);
        if (floors == null || !lot.contains(entrance)) return;
        for (long floor : floors) if (!lot.contains(BlockPos.of(floor))) return;
        tier = savedTier;
        door = entrance;
        inward = Rotation.values()[lot.turn()].rotate(Direction.SOUTH);
        present = tag.getBooleanOr("present", false);
        building = tag.getBooleanOr("building", false);
        for (long floor : floors) rooms.add(floor);
    }

    void update(ServerLevel level, Blueprint home, boolean building) {
        this.building = building;
        tier = home.tier();
        door = lot.origin().offset(home.entry());
        inward = home.front().getOpposite();
        present = level.isLoaded(door) && level.getBlockState(door).getBlock() instanceof DoorBlock;
        rooms.clear();
        for (long floor : rooms(home)) rooms.add(lot.origin().offset(BlockPos.of(floor)).asLong());
    }

    static boolean plannedRoom(Blueprint home, BlockPos feet) {
        if (!rooms(home).contains(feet.asLong())) return false;
        var door = home.entry();
        var inward = home.front().getOpposite();
        return Math.abs(feet.getY() - door.getY()) > 1
            || (feet.getX() - door.getX()) * inward.getStepX() + (feet.getZ() - door.getZ()) * inward.getStepZ() > 0;
    }

    private static LongOpenHashSet rooms(Blueprint home) {
        return ROOMS.computeIfAbsent(home, HousePassage::computeRooms);
    }

    private static LongOpenHashSet computeRooms(Blueprint home) {
        // У комнаты есть пол и перекрытие. Свес крыши над двором сам по себе комнатой не считается.
        int width = home.trade() == null ? PlotLayout.SIZE : home.trade().width();
        var ceiling = new int[width * width];
        java.util.Arrays.fill(ceiling, Integer.MIN_VALUE);
        for (var part : home.parts()) {
            if (part.state().isAir()) continue;
            var p = part.offset();
            int column = p.getZ() * width + p.getX();
            ceiling[column] = Math.max(ceiling[column], p.getY());
        }
        var result = new LongOpenHashSet();
        for (var part : home.parts()) {
            if (part.state().isAir()) continue;
            var p = part.offset();
            if (ceiling[p.getZ() * width + p.getX()] >= p.getY() + 3) result.add(p.above().asLong());
        }
        return result;
    }

    boolean doorChanged(ServerLevel level, BlockPos pos) {
        if (!pos.equals(door)) return false;
        boolean exists = level.getBlockState(pos).getBlock() instanceof DoorBlock;
        if (present == exists) return false;
        present = exists;
        return true;
    }

    boolean indoors(BlockPos feet) {
        if (door == null || !rooms.contains(feet.asLong())) return false;
        // Под навесом крыльца тоже есть пол и потолок, в том числе в старых сохранениях.
        if (Math.abs(feet.getY() - door.getY()) > 1) return true;
        return depth(feet.getX(), feet.getZ()) > 0;
    }

    private int depth(int x, int z) {
        return (x - door.getX()) * inward.getStepX() + (z - door.getZ()) * inward.getStepZ();
    }

    int preference(int x, int y, int z) {
        if (Math.abs(y - lot.origin().getY()) <= 1) {
            if (x >= roadMin.getX() && x <= roadMax.getX() && z >= roadMin.getZ() && z <= roadMax.getZ()) return 100;
            if (present || building) {
                int dx = x - door.getX(), dz = z - door.getZ();
                if (dx * inward.getStepZ() == dz * inward.getStepX() && depth(x, z) <= 1
                    && x >= lot.origin().getX() && x < lot.origin().getX() + PlotLayout.SIZE
                    && z >= lot.origin().getZ() && z < lot.origin().getZ() + PlotLayout.SIZE) return 100;
            }
        }
        return rooms.contains(BlockPos.asLong(x, y, z)) ? 50 : 0;
    }
}

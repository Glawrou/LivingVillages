package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.Blocks;

import java.util.UUID;

/** Хранит жильцов и координаты мест с учётом поворота дома. */
final class VillageHouse {
    enum Role { LUMBERJACK, ARCHER }
    record Vacancy(BlockPos plot, Role role, BlockPos bed, BlockPos station) {
        boolean present(ServerLevel level) {
            return level.isLoaded(bed) && level.getBlockState(bed).getBlock() instanceof AbstractBedBlock
                && stationPresent(level);
        }

        boolean stationPresent(ServerLevel level) {
            if (!level.isLoaded(station)) return false;
            var state = level.getBlockState(station);
            return role == Role.ARCHER ? state.is(Blocks.FLETCHING_TABLE) : state.is(LivingVillages.WORKSTATIONS.chopping.get());
        }
    }

    private final BlockPos plot;
    private final CompoundTag house;

    VillageHouse(BlockPos plot, CompoundTag house) {
        this.plot = plot;
        this.house = house;
    }

    boolean alignSavedBeds() {
        var wood = house.getCompoundOrEmpty(Role.LUMBERJACK.name());
        var bow = house.getCompoundOrEmpty(Role.ARCHER.name());
        if (!wood.contains("bed") || !bow.contains("bed") || !wood.contains("station") || !bow.contains("station"))
            return false;
        long first = wood.getLongOr("bed", 0), second = bow.getLongOr("bed", 0);
        if (!HouseAllocation.swapNeeded(BlockPos.of(first), BlockPos.of(second),
            BlockPos.of(wood.getLongOr("station", 0)), BlockPos.of(bow.getLongOr("station", 0)))) return false;
        wood.putLong("bed", second);
        bow.putLong("bed", first);
        return true;
    }

    void update(Blueprint plan, int rotation, UUID owner) {
        house.putInt("tier", plan.tier());
        plan.rememberCatalog(house);
        house.putInt("rotation", rotation);
        house.putLong("entry", plot.offset(plan.entry()).asLong());
        var seat = seat(Role.LUMBERJACK);
        seat.putString("resident", owner.toString());
        seat.putLong("station", plot.offset(plan.table().offset()).asLong());
        if (!plan.beds().isEmpty()) seat.putLong("bed", plot.offset(plan.beds().getFirst()).asLong());
        if (plan.tier() >= 6 && plan.beds().size() >= 2) {
            for (var part : plan.parts()) {
                if (!part.state().is(Blocks.FLETCHING_TABLE)) continue;
                var archer = seat(Role.ARCHER);
                archer.putLong("station", plot.offset(part.offset()).asLong());
                archer.putLong("bed", plot.offset(plan.beds().get(1)).asLong());
                return;
            }
        }
        house.remove(Role.ARCHER.name());
    }

    private CompoundTag seat(Role role) {
        if (!house.contains(role.name())) house.put(role.name(), new CompoundTag());
        return house.getCompoundOrEmpty(role.name());
    }

    void release(UUID resident) {
        for (var role : Role.values()) {
            var seat = house.getCompoundOrEmpty(role.name());
            if (!resident.toString().equals(seat.getStringOr("resident", ""))) continue;
            seat.remove("resident");
            seat.remove("shift");
            seat.remove("first");
            seat.remove("last");
        }
    }

    Vacancy vacancy(Role role) {
        var seat = house.getCompoundOrEmpty(role.name());
        if (seat.contains("resident") || !seat.contains("bed") || !seat.contains("station")) return null;
        return new Vacancy(plot, role, BlockPos.of(seat.getLongOr("bed", 0)), BlockPos.of(seat.getLongOr("station", 0)));
    }
}

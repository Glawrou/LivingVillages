package dev.livingvillages.site;

import dev.livingvillages.forestry.Wood;
import dev.livingvillages.math.geometry.SquareSpiral;
import dev.livingvillages.navigation.Access;
import dev.livingvillages.navigation.DryRoute;
import dev.livingvillages.resident.Activity;
import dev.livingvillages.resident.WorkAction;
import dev.livingvillages.resident.Workplace;
import dev.livingvillages.village.Plots;
import dev.livingvillages.workstation.Workstations;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;

/// Сохраняет разведку между тактами. Резервирует участок только после возвращения к верстаку.
public final class SiteSurvey {
    private static final int LIMIT = 3;
    private static final int CANDIDATES = 17 * 17 * 4;

    // При исчерпании вариантов показываем, до какого этапа дошёл хотя бы один участок.
    private enum Check {
        /// Проверка рельефа и препятствий.
        TERRAIN("terrain or obstacles"),
        /// Проверка плотности поселения.
        DENSITY("needs density 1-16"),
        /// Проверка доступности участка.
        AVAILABLE("plots occupied"),
        /// Проверка пригодности почвы.
        SOIL("unsuitable soil"),
        /// Проверка сухого подхода.
        OUTBOUND("no dry route"),
        /// Проверка обратного пути.
        RETURN("no return route"),
        /// Проверка мест для посадки.
        PLANTING("no planting spot"),
        /// Повторная проверка участка перед закреплением.
        RECHECK("site changed");

        private final String reason;

        Check(String reason) { this.reason = reason; }

        void reached(CompoundTag data) {
            if (ordinal() > data.getIntOr("surveyCheck", -1)) data.putInt("surveyCheck", ordinal());
        }

        static String reason(CompoundTag data) {
            return values()[Math.clamp(data.getIntOr("surveyCheck", 0), 0, values().length - 1)].reason;
        }
    }

    /// Находит рабочее место лесоруба и запускает очередной такт разведки участка.
    /// @param worker Лесоруб, которому нужен участок.
    /// @param level Серверное измерение.
    /// @param data Сохраняемое состояние лесоруба.
    /// @return true, когда участок уже закреплён или разведка завершилась закреплением.
    public static boolean settle(Villager worker, ServerLevel level, CompoundTag data) {
        if (data.contains("plot")) return true;
        Workplace.remember(worker, level, data);
        if (!data.contains("bench")) return false;
        var bench = BlockPos.of(data.getLongOr("bench", 0));
        if (!level.isLoaded(bench) || !Workstations.lumberjack(level.getBlockState(bench))) return false;
        return advance(worker, level, data, bench);
    }

    private static boolean advance(Villager worker, ServerLevel level, CompoundTag data, BlockPos source) {
        if (data.contains("clearing")) {
            var clearing = data.getCompoundOrEmpty("clearing");
            if (!PlotClearing.advance(worker, level, data, clearing, source)) return false;
            data.remove("clearing");
            if (!settle(worker, level, data, source, clearing)) return false;
            finish(data, data.getIntOr("search", 0));
            return true;
        }
        if (level.getGameTime() < data.getLongOr("searchAfter", 0)) {
            patrol(worker, level, source);
            return false;
        }
        if (!data.contains("survey")) {
            data.put("survey", new CompoundTag());
            data.remove("blocked");
        }
        var survey = data.getCompoundOrEmpty("survey");
        Activity.set(data, "scouting");
        if (survey.contains("visit")) {
            visit(worker, level, source, data, survey);
            return false;
        }
        int cursor = data.getIntOr("search", 0);
        int count = survey.getIntOr("count", 0);
        if (count >= LIMIT || cursor >= Math.min(CANDIDATES, survey.getIntOr("end", CANDIDATES))) {
            if (!DryRoute.approach(worker, level, Territory.around(source), source)) return false;
            data.remove("survey");
            if (survey.contains("best") && settle(worker, level, data, source, survey.getCompoundOrEmpty("best"))) {
                finish(data, cursor);
                return true;
            }
            if (data.contains("clearing")) return false;
            if (cursor >= CANDIDATES) {
                data.remove("search");
                data.putLong("searchAfter", level.getGameTime() + 100);
                data.putString("blocked", Check.reason(data));
                data.remove("surveyCheck");
            }
            return false;
        }
        patrol(worker, level, source);
        int end = Math.min(Math.min(CANDIDATES, survey.getIntOr("end", CANDIDATES)), cursor + 6);
        while (cursor < end && !survey.contains("visit")) {
            data.putInt("search", cursor + 1);
            consider(worker, level, source, data, survey, count, cursor++);
        }
        return false;
    }

    private static PlotLayout candidate(Villager worker, ServerLevel level, BlockPos bench, int candidate) {
        int cursor = candidate / 4;
        var offset = SquareSpiral.offset(cursor);
        int dx = offset.x(), dz = offset.y();
        int px = PlotLayout.align(bench.getX()) + (dx - 1) * PlotLayout.CELL;
        int pz = PlotLayout.align(bench.getZ()) + (dz - 2) * PlotLayout.CELL;
        int rotation = worker.getPersistentData().getIntOr("testTurn", (candidate + worker.getId()) & 3);
        var site = new PlotLayout(new BlockPos(px, bench.getY(), pz), rotation);
        if (site.bench().distSqr(bench) > 16 * 16) return null;
        if (!level.hasChunkAt(site.minX(), site.minZ()) || !level.hasChunkAt(site.maxX(), site.maxZ())
            || !level.hasChunkAt(site.maxX(), site.minZ()) || !level.hasChunkAt(site.minX(), site.maxZ())) return null;
        var ground = Groundwork.ground(level, site.bench(), bench);
        if (Math.abs(ground.getY() - bench.getY()) > 4) return null;
        var lot = new PlotLayout(site.origin().atY(ground.getY()), rotation);
        if (Groundwork.survey(level, lot, bench) != null) return lot;
        return ground.getY() != bench.getY() && Groundwork.survey(level, site, bench) != null ? site : null;
    }

    private static void finish(CompoundTag data, int cursor) {
        if (data.getLongOr("bench", 0) != PlotLayout.of(data).bench().asLong())
            data.putInt("surveyResume", cursor);
        data.remove("search");
        data.remove("searchAfter");
        data.remove("surveyCheck");
        data.remove("blocked");
    }

    private static void patrol(Villager worker, ServerLevel level, BlockPos source) {
        var nav = worker.getNavigation();
        if (!nav.isDone() || worker.tickCount % 10 != 0) return;
        var area = Territory.around(source);
        var random = worker.getRandom();
        for (int i = 0; i < 4; i++) {
            int x = source.getX() + random.nextInt(21) - 10;
            int z = source.getZ() + random.nextInt(21) - 10;
            if (!level.hasChunkAt(x, z)) continue;
            var pos = TerrainSurface.above(level, x, z);
            if (!Access.stand(level, pos) || worker.blockPosition().distSqr(pos) < 16) continue;
            var path = nav.createPath(pos, 0);
            if (DryRoute.safe(level, area, path)) {
                nav.moveTo(path, Territory.speed(1));
                return;
            }
        }
    }

    private static void consider(Villager worker, ServerLevel level, BlockPos source, CompoundTag data, CompoundTag survey,
                                 int count, int cursor) {
        var lot = candidate(worker, level, source, cursor);
        if (lot == null) return;
        Check.DENSITY.reached(data);
        var plots = Plots.of(level);
        if (!plots.villages().lumberjackSite(source, lot) || !plots.villages().lumberjackFrontage(level, plots, source, lot)) return;
        Check.AVAILABLE.reached(data);
        if (!Plots.of(level).available(worker.getUUID(), lot)) return;
        for (int i = 0; i < count; i++) {
            if (lot.bench().distSqr(BlockPos.of(survey.getLongOr("stop" + i, 0))) < 9) return;
        }
        Check.SOIL.reached(data);
        if (!ForestrySite.preparable(level, lot.bench(), localWood(level, source, lot))) return;
        Check.OUTBOUND.reached(data);
        var target = ForestrySite.scoutTarget(worker, level, lot, source, localWood(level, source, lot), null);
        if (target == null) return;
        var visit = new CompoundTag();
        visit.putLong("plot", lot.origin().asLong());
        visit.putInt("rotation", lot.turn());
        visit.putLong("scoutTarget", target.asLong());
        survey.put("visit", visit);
        survey.putInt("remaining", 400);
        worker.getNavigation().stop();
    }

    /// Возвращает жителя к разведке, если прежняя площадка перестала подходить.
    /// @param worker Житель, выполняющий действие.
    /// @param level Серверное измерение.
    /// @param data Состояние жителя.
    public static void reconsider(Villager worker, ServerLevel level, CompoundTag data) {
        if (!data.contains("surveyResume") || data.contains("carryingBench")
            || !Plots.of(level).cancelSurvey(worker.getUUID(), PlotLayout.of(data))) return;
        Plots.of(level).villages().cancelPlan(data);
        DirtGathering.finish(data);
        data.remove("gradeSeed");
        data.putInt("search", data.getIntOr("surveyResume", 0));
        for (String key : new String[]{"surveyResume", "plot", "rotation", "wood", "benchTarget", "benchTicks",
            "grade", "cutCount", "earthIndex", "earthTime", "blocked"}) data.remove(key);
        data.putString("task", "idle");
    }

    private static Wood localWood(ServerLevel level, BlockPos source, PlotLayout lot) {
        return Plots.of(level).villages().wood(level, source, lot);
    }

    private static void visit(Villager worker, ServerLevel level, BlockPos source, CompoundTag data, CompoundTag survey) {
        var visit = survey.getCompoundOrEmpty("visit");
        var lot = PlotLayout.of(visit);
        int remaining = survey.getIntOr("remaining", 0);
        if (remaining <= 0 || !level.isLoaded(lot.bench())) {
            worker.getNavigation().stop();
            survey.remove("visit");
            return;
        }
        survey.putInt("remaining", remaining - 1);
        var area = Territory.around(source);
        var target = BlockPos.of(visit.getLongOr("scoutTarget", lot.bench().asLong()));
        if (!DryRoute.approach(worker, level, area, target)) return;
        WorkAction.look(worker, survey, lot.at(4, 0, 4));
        int pause = visit.getIntOr("pause", 0);
        if (pause < 15) {
            visit.putInt("pause", pause + 1);
            return;
        }
        survey.remove("visit");
        int count = survey.getIntOr("count", 0);
        survey.putLong("stop" + count, lot.bench().asLong());
        survey.putInt("count", count + 1);
        var plan = inspect(worker, level, source, lot);
        if (plan == null) return;
        var wood = localWood(level, source, lot);
        if (ForestrySite.scoutTarget(worker, level, lot, source, wood, plan) == null) return;
        Check.RETURN.reached(data);
        if (DryRoute.to(worker, level, area, source) == null) return;
        Check.PLANTING.reached(data);
        int spots = ForestrySite.plantingSpots(worker, level, lot, wood, plan);
        if (spots == 0) return;
        Check.RECHECK.reached(data);
        int score = 4 * spots - plan.effort() - 5 * plan.shortage(worker.getInventory().countItem(Blocks.DIRT.asItem())) - lot.bench().distManhattan(source);
        if (score > survey.getIntOr("score", Integer.MIN_VALUE)) {
            survey.putInt("score", score);
            survey.put("best", visit);
            if (!survey.contains("end")) survey.putInt("end", data.getIntOr("search", 0) + 48);
        }
    }

    private static Groundwork inspect(Villager worker, ServerLevel level, BlockPos source, PlotLayout lot) {
        if (!level.hasChunkAt(lot.minX(), lot.minZ()) || !level.hasChunkAt(lot.maxX(), lot.maxZ())
            || !level.hasChunkAt(lot.maxX(), lot.minZ()) || !level.hasChunkAt(lot.minX(), lot.maxZ())) return null;
        var plan = Groundwork.survey(level, lot, source);
        if (plan != null) plan.addTrees(SiteTrees.roots(level, lot.footprint(), lot.origin(), worker.getUUID()));
        return plan;
    }

    private static boolean settle(Villager worker, ServerLevel level, CompoundTag data, BlockPos source, CompoundTag best) {
        var lot = PlotLayout.of(best);
        var plan = inspect(worker, level, source, lot);
        if (plan == null) return false;
        var wood = localWood(level, source, lot);
        var plots = Plots.of(level);
        if (!plots.villages().lumberjackSite(source, lot) || !plots.villages().lumberjackFrontage(level, plots, source, lot)
            || !Plots.of(level).available(worker.getUUID(), lot)
            || ForestrySite.scoutTarget(worker, level, lot, source, wood, plan) == null
            || ForestrySite.plantingSpots(worker, level, lot, wood, plan) == 0) return false;
        if (plan.queueTrees(data, lot, wood)) return false;
        if (!Plots.of(level).reserve(worker.getUUID(), lot)) return false;
        plan.save(level, source, data);
        data.putLong("plot", lot.origin().asLong());
        data.putInt("rotation", lot.turn());
        Plots.of(level).villages().assign(level, source, lot, data);
        return true;
    }
}

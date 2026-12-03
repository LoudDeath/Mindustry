import arc.*;
import arc.files.*;
import arc.struct.*;
import arc.util.*;
import arc.util.io.PropertiesUtils;
import mindustry.content.*;
import mindustry.core.GameState.*;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.io.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.blocks.defense.turrets.*;
import mindustry.world.blocks.production.*;
import mindustry.world.blocks.units.UnitFactory.*;
import mindustry.world.consumers.*;
import org.junit.jupiter.api.*;

import java.util.Locale;

import static mindustry.Vars.*;
import static mindustry.content.Blocks.*;
import static mindustry.content.Items.*;
import static org.junit.jupiter.api.Assertions.*;

public class SoloCampaignTests{
    @BeforeAll
    static void launch(){
        ApplicationTests.launchApplication();
        Core.settings.setJson(JsonIO.json);
    }

    @BeforeEach
    void reset(){
        Time.setDeltaProvider(() -> 1f);
        logic.reset();
        state.set(State.menu);
    }

    @Test
    void soloForcesEradicationUntilEitherOriginalFinale(){
        Core.settings.remove("solo-campaign-opened");
        assertTrue(Planets.solo.alwaysUnlocked);
        assertFalse(SoloCampaign.allDifficultiesUnlocked());
        Planets.solo.campaignRules.difficulty = Difficulty.easy;
        assertEquals(Difficulty.eradication, Planets.solo.campaignDifficulty());
        world.loadSector(SoloCampaign.landing.sector);
        logic.play();
        assertEquals(Difficulty.eradication.enemyHealthMultiplier, Team.malis.rules().unitHealthMultiplier);
        assertEquals(state.rules.initialWaveSpacing * Difficulty.eradication.waveTimeMultiplier, state.wavetime);
        assertEquals(Difficulty.easy, Planets.solo.campaignRules.difficulty);
        logic.runWave();
        assertEquals(4, Groups.unit.count(unit -> unit.team == Team.malis && unit.type == UnitTypes.dagger));

        for(var finale : new SectorPreset[]{SectorPresets.planetaryTerminal, SectorPresets.origin}){
            finale.sector.info.wasCaptured = true;
            assertTrue(SoloCampaign.allDifficultiesUnlocked());
            for(Difficulty selected : Difficulty.all){
                Planets.solo.campaignRules.difficulty = selected;
                assertEquals(selected, Planets.solo.campaignDifficulty());
            }
            finale.sector.info.wasCaptured = false;
            assertTrue(SoloCampaign.allDifficultiesUnlocked());
            Core.settings.remove("solo-campaign-opened");
        }
        Planets.solo.campaignRules.difficulty = Difficulty.normal;
    }

    @Test
    void everyGameLanguageDefinesAndLoadsTheSoloAndPromoText() throws Exception{
        Fi base = Core.files.internal("bundles/bundle");
        var original = readBundle(Core.files.internal("bundles/bundle.properties"));
        var required = original.keys().toSeq().select(key -> key.startsWith("solo.") ||
            key.startsWith("sector.solo-") || key.startsWith("status.solo-") || key.startsWith("unit.solo-") ||
            key.startsWith("menu.survivor.") || key.equals("planet.solo.name") || key.equals("techtree.solo"));
        assertFalse(required.isEmpty());

        Locale previous = Locale.getDefault();
        try{
            for(String code : Core.files.internal("locales").readString("UTF-8").strip().split("\\R")){
                Locale locale = Locale.forLanguageTag(code.replace('_', '-'));
                Locale.setDefault(locale);
                String suffix = code.equals("en") ? "" : "_" + code;
                var local = readBundle(Core.files.internal("bundles/bundle" + suffix + ".properties"));
                var runtime = I18NBundle.createBundle(base, locale);
                for(String key : required){
                    assertTrue(local.containsKey(key), code + " falls back for " + key);
                    assertFalse(local.get(key).isBlank(), code + " has an empty " + key);
                    assertEquals(local.get(key), runtime.get(key), code + " loads the wrong " + key);
                }
                String objective = runtime.format("solo.objective.citadel", "111", "222");
                assertTrue(objective.contains("111") && objective.contains("222") && objective.contains("\n"), code);
            }
        }finally{
            Locale.setDefault(previous);
        }
    }

    private static StringMap readBundle(Fi file) throws Exception{
        var values = new StringMap();
        try(var reader = file.reader("UTF-8")){
            PropertiesUtils.load(values, reader);
        }
        return values;
    }

    @Test
    void mapsProvideResourcesAndSpaceForTheEntireProductionChain(){
        for(var preset : new SectorPreset[]{SoloCampaign.landing, SoloCampaign.industry, SoloCampaign.citadel}){
            load(preset);
            assertNotNull(Team.sharded.core());

            for(Block block : content.blocks()){
                if(!SoloCampaign.availableInSector(block, preset.sector)) continue;
                assertTrue(block.supportsEnv(state.rules.env), block.name);
                for(var stack : block.requirements) assertLocalItem(preset, stack.item);
                for(var consume : block.consumers){
                    if(consume instanceof ConsumeItems items){
                        for(var stack : items.items) assertLocalItem(preset, stack.item);
                    }
                }
                if(block instanceof ItemTurret turret){
                    assertTrue(turret.ammoTypes.keys().toSeq().contains(item ->
                        SoloCampaign.availableInSector(item, preset.sector) && preset.sector.info.resources.contains(item)),
                        "No local ammunition for " + block.name);
                }
            }
            for(var child : preset.techNode.children){
                for(var stack : child.requirements) assertLocalItem(preset, stack.item);
            }

            assertDrill(mechanicalDrill, copper);
            assertDrill(mechanicalDrill, lead);
            assertDrill(mechanicalDrill, coal);
            if(preset != SoloCampaign.landing){
                assertDrill(mechanicalDrill, Items.sand);
                assertDrill(pneumaticDrill, beryllium);
                assertTrue(turbineCondenser.canPlaceOn(world.tile(40, 58), Team.sharded, 0));
                assertTrue(turbineCondenser.canPlaceOn(world.tile(47, 58), Team.sharded, 0));
            }
        }
        var factory = (mindustry.world.blocks.units.UnitFactory)tankFabricator;
        for(var stack : factory.plans.first().requirements) assertLocalItem(SoloCampaign.citadel, stack.item);
    }

    @Test
    void mapRulesUseExpectedWavesAndAWorkingEnemyFactory(){
        load(SoloCampaign.landing);
        assertEquals(9, state.rules.winWave);
        assertTrue(state.rules.spawns.contains(group -> group.getSpawned(7) > 0));
        assertFalse(state.rules.spawns.contains(group -> group.type.flying && group.getSpawned(0) > 0));

        load(SoloCampaign.industry);
        assertEquals(16, state.rules.winWave);
        assertTrue(state.rules.spawns.contains(group -> group.type == UnitTypes.stell && group.getSpawned(6) > 0));
        assertTrue(state.rules.spawns.contains(group -> group.type == UnitTypes.flare && group.getSpawned(6) > 0));
        assertTrue(world.tile(123, 20).floor().isDeep());
        assertTrue(world.tile(39, 20).floor().isDeep());

        load(SoloCampaign.citadel);
        assertEquals(2, Team.malis.cores().size);
        UnitFactoryBuild factory = (UnitFactoryBuild)world.build(105, 56);
        state.tick = 181f * Time.toSeconds;
        for(int tick = 0; tick < 3200; tick++) logic.update();
        assertTrue(Groups.unit.contains(unit -> unit.type == UnitTypes.stell && unit.team == Team.malis),
            () -> "Factory plan=" + factory.currentPlan + ", tick=" + state.tick + ", delay=" + state.rules.unitActivationDelay(Team.malis) +
                ", time=" + Time.delta + ", progress=" + factory.progress + ", efficiency=" + factory.efficiency +
                ", enabled=" + factory.enabled + ", payload=" + factory.payload + ", power=" + factory.power.status);
    }

    @Test
    void forgeAndReinforcementsSurviveReloadAndGateCapture(){
        var preset = SoloCampaign.citadel;
        load(preset);
        state.wavetime = 0f;
        logic.update();
        assertEquals(2, state.wave);
        reload(preset);
        assertEquals(2, state.wave);
        assertEquals(0, countForge());

        world.build(100, 55).kill();
        logic.update();
        assertEquals(1, countForge());
        reload(preset);
        logic.update();
        assertEquals(1, countForge());
        Unit forge = Groups.unit.find(unit -> unit.type == SoloCampaign.forge);
        var production = forge.abilities()[0];
        Time.delta = 35f * Time.toSeconds;
        production.update(forge);
        assertTrue(Groups.unit.contains(unit -> unit.type == UnitTypes.stell && unit.flag() != 0));
        var escort = Groups.unit.find(unit -> unit.type == UnitTypes.stell && unit.flag() != 0);
        assertEquals(8f * Time.toSeconds, escort.getDuration(SoloCampaign.launchSurge));

        var victim = UnitTypes.stell.spawn(Team.sharded, forge.x + 40f, forge.y);
        var shell = forge.type.weapons.first().bullet;
        var bullet = shell.create(forge, forge.team, forge.x, forge.y, 0f);
        shell.hitEntity(bullet, victim, victim.health);
        assertEquals(4f * Time.toSeconds, victim.getDuration(SoloCampaign.phaseInterference));
        reload(preset);
        assertTrue(Groups.unit.contains(unit -> unit.team == Team.sharded && unit.getDuration(SoloCampaign.phaseInterference) > 0f));
        forge = Groups.unit.find(unit -> unit.type == SoloCampaign.forge);
        production = forge.abilities()[0];
        Time.delta = 35f * Time.toSeconds;
        production.update(forge);
        assertTrue(Groups.unit.contains(unit -> unit.type == UnitTypes.dagger && unit.flag() != 0));
        for(int i = 0; i < 8; i++) production.update(forge);
        assertEquals(6, Groups.unit.count(unit -> unit.flag() != 0));

        world.build(153, 55).kill();
        logic.update();
        assertTrue(state.rules.attackMode);
        assertFalse(preset.attackComplete.get());
        forge.kill();
        logic.update();
        assertFalse(state.rules.attackMode);
        assertTrue(preset.attackComplete.get());
        reload(preset);
        assertFalse(state.rules.attackMode);
        assertEquals(0, countForge());
    }

    private static void load(SectorPreset preset){
        Core.settings.put("solo-campaign-opened", true);
        Planets.solo.campaignRules.difficulty = Difficulty.normal;
        logic.reset();
        state.set(State.menu);
        world.loadSector(preset.sector);
        logic.play();
    }

    private static void reload(SectorPreset preset){
        Fi file = Core.settings.getDataDirectory().child("solo-regression.msav");
        SaveIO.write(file);
        logic.reset();
        SaveIO.load(file, world.makeSectorContext(preset.sector));
        state.set(State.playing);
    }

    private static int countForge(){
        return Groups.unit.count(unit -> unit.type == SoloCampaign.forge);
    }

    private static void assertLocalItem(SectorPreset preset, Item item){
        assertTrue(preset.sector.info.resources.contains(item) || item == graphite ||
            item == silicon && preset != SoloCampaign.landing, "No local source for " + item.name + " in " + preset.name);
    }

    private static void assertDrill(Block block, Item item){
        Drill drill = (Drill)block;
        for(Tile tile : world.tiles){
            if(tile.x > 60 || tile.drop() != item || !drill.canMine(tile)) continue;
            if(Build.validPlaceIgnoreUnits(drill, Team.sharded, tile.x, tile.y, 0, true, false) &&
                tile.getLinkedTilesAs(drill, new arc.struct.Seq<>()).count(other -> other.drop() == item) == 4) return;
        }
        fail("No clear 2x2 drill site for " + item.name);
    }
}

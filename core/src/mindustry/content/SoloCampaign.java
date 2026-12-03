package mindustry.content;

import arc.*;
import arc.graphics.*;
import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import arc.util.*;
import arc.util.noise.*;
import mindustry.ctype.*;
import mindustry.entities.*;
import mindustry.game.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.graphics.g3d.*;
import mindustry.maps.generators.*;
import mindustry.type.*;
import mindustry.world.*;
import mindustry.world.meta.*;

import static mindustry.Vars.*;
import static mindustry.content.Blocks.*;
import static mindustry.content.Items.*;
import static mindustry.content.TechTree.*;

/** The authored Solo sectors and their independent research and encounter rules. */
public class SoloCampaign{
    private static final String opened = "solo-campaign-opened", forgeDeployed = "solo-forge-deployed",
        forgeDefeated = "solo-forge-defeated", warned = "solo-pincer-warned";
    private static final int firstCoordinatedWave = 7, finalWaveCount = 4;
    private static final ObjectSet<UnlockableContent> basics = new ObjectSet<>(),
        industryKit = new ObjectSet<>(), assaultKit = new ObjectSet<>();

    public static SectorPreset landing, industry, citadel;
    public static UnitType forge;
    public static StatusEffect phaseInterference, launchSurge;

    public static void load(){
        phaseInterference = new StatusEffect("solo-phase-interference"){{
            color = Color.valueOf("80d9fb");
            reloadMultiplier = 0.78f;
            effect = Fx.electrified;
            allDatabaseTabs = false;
        }

            @Override
            public void loadIcon(){
                uiIcon = fullIcon = StatusEffects.electrified.uiIcon;
            }
        };
        launchSurge = new StatusEffect("solo-launch-surge"){{
            color = Color.valueOf("ffaf6d");
            speedMultiplier = 1.20f;
            damageMultiplier = 0.85f;
            effect = Fx.overclocked;
            allDatabaseTabs = false;
        }

            @Override
            public void loadIcon(){
                uiIcon = fullIcon = StatusEffects.overclock.uiIcon;
            }
        };
        forge = new SoloForge();
        basics.addAll(copper, lead, coal, graphite, Items.sand, mechanicalDrill, conveyor,
            router, junction, graphitePress, copperWall, copperWallLarge, duo, scatter);
        industryKit.addAll(silicon, beryllium, pneumaticDrill, turbineCondenser, beamNode, siliconSmelter,
            duct, ductRouter, ductBridge, berylliumWall, berylliumWallLarge, breach);
        assaultKit.addAll(tankFabricator, UnitTypes.stell);

        Planets.solo = new Planet("solo", Planets.sun, 0.86f, 2){{
            generator = new BlankPlanetGenerator(){
                final Color rock = Color.valueOf("34394a"), mineral = Color.valueOf("4f998f"),
                    ridge = Color.valueOf("a6b2ae");

                @Override
                public float getHeight(Vec3 pos){
                    return Simplex.noise3d(71, 4, 0.58, 2.7, pos.x, pos.y, pos.z) * 0.13f;
                }

                @Override
                public void getColor(Vec3 pos, Color out){
                    float height = getHeight(pos) / 0.13f;
                    out.set(rock).lerp(mineral, Mathf.clamp((height - 0.24f) * 2.6f));
                    out.lerp(ridge, Mathf.clamp((height - 0.66f) * 3f)).a(0.7f);
                }

                @Override
                public Sector findLaunchCandidate(Sector destination, Sector selected){
                    return null; //each map has an authored core and locally supplied starting stock
                }
            };
            meshLoader = () -> new HexMesh(this, 5);
            atmosphereColor = Color.valueOf("49aaa2");
            iconColor = Color.valueOf("75ddc7");
            landCloudColor = Color.valueOf("438f8a").a(0.65f);
            defaultCore = coreBastion;
            defaultEnv = Env.terrestrial | Env.oxygen;
            startSector = 10;
            allowLaunchToNumbered = false;
            alwaysUnlocked = true;
            allowCampaignRules = true;
            allowWaves = true;
            clearSectorOnLose = true;
            updateLighting = false;
            campaignRuleDefaults.fog = true;
            campaignRuleDefaults.clearSectorOnLose = true;
            showRtsAIRule = true;
            campaignRuleDefaults.rtsAI = true;
            ruleSetter = SoloCampaign::applyRules;
        }

            @Override
            public Difficulty campaignDifficulty(){
                return allDifficultiesUnlocked() ? super.campaignDifficulty() : Difficulty.eradication;
            }
        };
        phaseInterference.shownPlanets.add(Planets.solo);
        launchSurge.shownPlanets.add(Planets.solo);

        landing = new SectorPreset("solo-landing", Planets.solo, 10){{
            alwaysUnlocked = true;
            showHidden = true;
            addStartingItems = true;
            captureWave = 8;
            difficulty = 2;
            rules = r -> {
                r.winWave = captureWave + 1; //state.wave is the next wave after spawning
                r.spawns = Seq.with(
                    wave(UnitTypes.dagger, 1, 8, 2, 2.6f, 92, 44),
                    wave(UnitTypes.mace, 5, 8, 1, 4f, 92, 44),
                    wave(UnitTypes.flare, 4, 8, 2, 3f, 42, 74)
                );
            };
        }};
        industry = new SectorPreset("solo-industry", Planets.solo, 41){{
            addStartingItems = true;
            captureWave = 15;
            difficulty = 4;
            rules = r -> {
                r.winWave = captureWave + 1;
                r.spawns = Seq.with(
                    wave(UnitTypes.dagger, 1, 6, 3, 2.5f, 131, 57),
                    wave(UnitTypes.stell, firstCoordinatedWave, 15, 3, 3f, 131, 57),
                    wave(UnitTypes.flare, firstCoordinatedWave, 15, 3, 3f, 36, 94),
                    wave(UnitTypes.risso, 5, 15, 1, 4f, 123, 20),
                    wave(UnitTypes.locus, 12, 15, 1, 4f, 131, 57)
                );
            };
        }};
        citadel = new SectorPreset("solo-citadel", Planets.solo, 88){{
            addStartingItems = true;
            difficulty = 7;
            isLastSector = true;
            attackComplete = () -> state.rules.objectiveFlags.contains(forgeDefeated);
            rules = r -> {
                r.winWave = 0;
                r.waves = false;
                r.attackMode = true;
                r.spawns = Seq.with(
                    wave(UnitTypes.dagger, 1, finalWaveCount, 4, 2f, 124, 56),
                    wave(UnitTypes.flare, 1, finalWaveCount, 3, 2f, 48, 93)
                );
            };
        }};
        Planets.solo.techTree = nodeRoot("solo", landing, true, () ->
            node(industry, ItemStack.with(copper, 160, graphite, 100), () ->
                node(citadel, ItemStack.with(graphite, 400, silicon, 300, beryllium, 200), () -> {})
            )
        );

        Events.on(UnitDestroyEvent.class, e -> {
            if(!net.client() && inCitadel() && e.unit.type == forge && e.unit.team == state.rules.waveTeam){
                state.rules.objectiveFlags.add(forgeDefeated);
            }
        });
    }

    private static SpawnGroup wave(UnitType type, int first, int last, int amount, float scaling, int x, int y){
        return new SpawnGroup(type){{
            begin = first - 1;
            end = last - 1;
            unitAmount = amount;
            unitScaling = scaling;
            spawn = Point2.pack(x, y);
        }};
    }

    private static void applyRules(Rules rules){
        rules.waveTeam = Team.malis;
        rules.coreDestroyClear = true;
        rules.dropZoneRadius = 6f * tilesize;
        rules.enemyCoreBuildRadius = 22f * tilesize;
        rules.wavesSpawnAtCores = false;
        rules.airUseSpawns = true;
        rules.waveSending = rules.sector != null && rules.sector.preset == landing;
        rules.hideBannedBlocks = true;
        rules.bannedBlocks.clear();
        if(rules.sector != null){
            for(var block : content.blocks()){
                if(!availableInSector(block, rules.sector)) rules.bannedBlocks.add(block);
            }
        }
        if(rules.sector != null && rules.sector.preset == citadel){
            rules.waveTeam.rules().unitFactoryActivationDelay = 180f * Time.toSeconds;
        }
    }

    public static boolean catalogContent(UnlockableContent content){
        return content instanceof Block || content instanceof Item || content instanceof Liquid || content instanceof UnitType;
    }

    public static boolean inCatalog(UnlockableContent content){
        return basics.contains(content) || industryKit.contains(content) || assaultKit.contains(content);
    }

    public static boolean availableInSector(UnlockableContent content, Sector sector){
        return basics.contains(content) || (sector.preset == industry || sector.preset == citadel) && industryKit.contains(content) ||
            sector.preset == citadel && assaultKit.contains(content);
    }

    private static boolean originalFinale(Sector sector){
        return sector.preset == SectorPresets.planetaryTerminal || sector.preset == SectorPresets.origin;
    }

    private static boolean finished(SectorPreset finale){
        Sector sector = finale.sector;
        if(sector.info.wasCaptured || sector.hasBase() && sector.isCaptured()) return true;

        //An imported campaign save may not have the original profile's sector info.
        var meta = sector.save == null ? null : sector.save.meta;
        return meta != null && meta.rules != null && !meta.rules.waves && !meta.rules.attackMode &&
            !meta.tags.getBool("nocores");
    }

    public static boolean allDifficultiesUnlocked(){
        if(Core.settings.getBool(opened)) return true;
        if(finished(SectorPresets.planetaryTerminal) || finished(SectorPresets.origin)){
            Core.settings.put(opened, true);
            return true;
        }
        return false;
    }

    public static void onCapture(SectorCaptureEvent event){
        if(!net.client() && originalFinale(event.sector) && !Core.settings.getBool(opened)){
            Core.settings.put(opened, true);
            warn("solo.warning.unlocked");
        }
    }

    private static boolean inCitadel(){
        return state.isCampaign() && state.rules.sector.preset == citadel && citadel != null;
    }

    public static String citadelObjective(){
        int cores = state.rules.waveTeam.cores().size;
        String forgeStatus = state.rules.objectiveFlags.contains(forgeDefeated) ? "defeated" :
            state.rules.objectiveFlags.contains(forgeDeployed) ? "active" : "waiting";
        return Core.bundle.format("solo.objective.citadel", cores, Core.bundle.get("solo.objective.forge." + forgeStatus));
    }

    public static void update(){
        if(!state.isCampaign() || !state.isPlaying() || state.gameOver || net.client()) return;
        var rules = state.rules;
        if(rules.sector.preset == industry && rules.waves && state.wave >= firstCoordinatedWave &&
            state.wavetime <= 22f * Time.toSeconds && rules.objectiveFlags.add(warned)){
            warn("solo.warning.pincer");
        }

        if(!inCitadel() || !rules.attackMode) return;
        if(rules.waveTeam.cores().size < 2 && rules.objectiveFlags.add(forgeDeployed)){
            Unit boss = forge.spawn(rules.waveTeam, 143f * tilesize, 55f * tilesize, 180f);
            boss.apply(StatusEffects.boss);
            Units.notifyUnitSpawn(boss);
            Fx.spawn.at(boss);
            warn("solo.warning.forge");
        }
        if(state.wave <= finalWaveCount && !rules.waveTeam.cores().isEmpty()){
            state.wavetime -= Time.delta;
            if(state.wavetime <= 0f) logic.runWave();
        }
    }

    private static void warn(String key){
        if(!headless && ui != null) ui.hudfrag.showToast(Icon.warning, Core.bundle.get(key));
    }
}

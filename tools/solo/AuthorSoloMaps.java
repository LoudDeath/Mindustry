import arc.*;
import arc.backend.headless.HeadlessApplication;
import arc.files.Fi;
import arc.math.geom.Vec2;
import arc.struct.StringMap;
import arc.util.Time;
import arc.util.noise.Simplex;
import mindustry.Vars;
import mindustry.core.*;
import mindustry.game.*;
import mindustry.io.MapIO;
import mindustry.maps.Map;
import mindustry.net.Net;
import mindustry.world.*;
import mindustry.world.blocks.units.UnitFactory.UnitFactoryBuild;

import static mindustry.Vars.*;
import static mindustry.content.Blocks.*;
import static mindustry.content.Items.*;

public class AuthorSoloMaps{
    public static void main(String[] args){
        new HeadlessApplication(new ApplicationCore(){
            public void setup(){
                Core.settings.setDataDirectory(new Fi("build/solo-map-author/profile"));
                headless = true;
                net = new Net(null);
                tree = new FileTree();
                Vars.init();
                add(logic = new Logic());
                content.createBaseContent();
                content.init();
            }

            public void init(){
                super.init();
                try{
                    author(0, "solo-landing", 108, 88);
                    author(1, "solo-industry", 150, 108);
                    author(2, "solo-citadel", 176, 108);
                    System.exit(0);
                }catch(Throwable ex){
                    ex.printStackTrace();
                    System.exit(1);
                }
            }
        }, ex -> {ex.printStackTrace(); System.exit(1);});
    }

    static void author(int phase, String name, int width, int height) throws Exception{
        logic.reset();
        var rules = state.rules = new Rules();
        rules.defaultTeam = Team.sharded;
        rules.waveTeam = Team.malis;
        rules.waves = phase < 2;
        rules.attackMode = phase == 2;
        rules.initialWaveSpacing = (phase == 2 ? 240 : 185) * Time.toSeconds;
        rules.waveSpacing = (phase == 0 ? 65 : 75) * Time.toSeconds;
        rules.loadout.clear();
        rules.loadout.add(new mindustry.type.ItemStack(copper, 320 + phase * 240));
        rules.loadout.add(new mindustry.type.ItemStack(lead, 180 + phase * 120));
        if(phase > 0){
            rules.loadout.add(new mindustry.type.ItemStack(graphite, phase == 1 ? 60 : 120));
            rules.loadout.add(new mindustry.type.ItemStack(beryllium, phase == 1 ? 75 : 160));
        }
        if(phase == 2) rules.loadout.add(new mindustry.type.ItemStack(silicon, 100));

        world.loadGenerator(width, height, tiles -> {
            for(int y = 0; y < height; y++){
                for(int x = 0; x < width; x++){
                    double field = Simplex.noise2d(31 + phase, 3, 0.61, 0.067, x, y);
                    boolean edge = x < 6 || y < 6 || x >= width - 6 || y >= height - 6;
                    Block floor = field > 0.67 ? ferricStone : field < 0.31 ? basalt : stone;
                    Block wall = edge || (field > 0.75 && (y < 21 || y > height - 18)) ? floor.asFloor().wall : air;
                    if(phase == 1 && x > 13 && x < width - 7 && y >= 10 && y <= 30 + 3 * Math.sin(x / 18f)){
                        floor = y < 15 || y > 27 ? sandWater : deepwater;
                        wall = air;
                    }
                    if(phase == 1 && y >= 26 && y <= 43 && Math.abs(x - 28) <= (y <= 37 ? 6 : 4)){
                        floor = y == 43 ? sandWater : deepwater;
                        wall = air;
                    }
                    if(phase == 2 && x > 64 && (y < 34 || y > 74) && field > 0.48){
                        wall = floor.asFloor().wall;
                    }
                    tiles.set(x, y, new Tile(x, y, floor, air, wall));
                }
            }

            int cy = phase == 0 ? 44 : 55;
            world.tile(26, cy).setBlock(coreBastion, Team.sharded);
            patch(16, cy + 13, 5, oreCopper, false);
            patch(36, cy + 15, 5, oreLead, false);
            patch(17, cy - 13, 5, oreCoal, false);
            patch(38, cy - 13, 5, mindustry.content.Blocks.sand, true);
            patch(49, cy + 6, 5, oreCopper, false);
            patch(49, cy - 7, 4, oreCoal, false);
            if(phase > 0){
                patch(25, cy + 26, 5, oreBeryllium, false);
                patch(50, cy + 23, 5, oreBeryllium, false);
                vent(40, cy + 3);
                vent(47, cy + 3);
            }

            if(phase == 0){
                spawn(92, 44);
                spawn(42, 74);
                cliff(59, 19, 63, 33);
                cliff(59, 55, 63, 70);
                cliff(79, 23, 84, 30);
                cliff(81, 60, 85, 69);
            }else if(phase == 1){
                spawn(131, 57);
                spawn(36, 94);
                spawn(123, 20);
                cliff(69, 36, 79, 43);
                cliff(72, 70, 81, 85);
                cliff(94, 43, 104, 48);
                cliff(101, 68, 108, 80);
            }else{
                spawn(124, 56);
                spawn(48, 93);
                cliff(74, 35, 94, 43);
                cliff(74, 66, 94, 73);
                cliff(110, 34, 122, 43);
                cliff(110, 66, 122, 75);
                fort(100, 55, false);
                fort(153, 55, true);
            }
        });

        var file = new Fi("build/solo-map-author/maps/" + name + ".msav");
        Map map = new Map(file, width, height, StringMap.of("name", name, "author", "Mindustry Solo"), false);
        state.map = map;
        MapIO.writeMap(file, map, false);
        System.out.println("Wrote " + file + " (" + width + "x" + height + ")");
    }

    static void patch(int cx, int cy, int radius, Block ore, boolean floor){
        for(int y = cy - radius; y <= cy + radius; y++){
            for(int x = cx - radius; x <= cx + radius; x++){
                if((x - cx)*(x - cx) + (y - cy)*(y - cy) > radius * radius) continue;
                Tile tile = world.tile(x, y);
                tile.setBlock(air);
                if(floor) tile.setFloor(ore.asFloor());
                else tile.setOverlay(ore);
            }
        }
    }

    static void spawn(int x, int y){
        world.tile(x, y).setBlock(air);
        world.tile(x, y).setOverlay(spawn);
    }

    static void vent(int cx, int cy){
        for(int x = cx - 1; x <= cx + 1; x++){
            for(int y = cy - 1; y <= cy + 1; y++){
                Tile tile = world.tile(x, y);
                tile.setBlock(air);
                tile.setFloor(basaltVent.asFloor());
            }
        }
    }

    static void cliff(int x0, int y0, int x1, int y1){
        for(int y = y0; y <= y1; y++){
            for(int x = x0; x <= x1; x++){
                if(Simplex.noise2d(40, 2, 0.65, 0.16, x, y) > 0.32){
                    world.tile(x, y).setBlock(ferricStoneWall);
                }
            }
        }
    }

    static void turret(int x, int y, Block block, mindustry.type.Item ammo){
        Tile tile = world.tile(x, y);
        tile.setBlock(block, Team.malis);
        for(int i = 0; i < 40 && tile.build.acceptItem(tile.build, ammo); i++){
            tile.build.handleItem(tile.build, ammo);
        }
    }

    static void fort(int x, int y, boolean citadel){
        for(int dy = -14; dy <= 14; dy++){
            for(int dx = -10; dx <= 10; dx++){
                Tile tile = world.tile(x + dx, y + dy);
                tile.setFloor(metalFloor.asFloor());
                tile.setBlock(air);
            }
        }

        world.tile(x, y).setBlock(coreBastion, Team.malis);
        for(int dy = -10; dy <= 10; dy++){
            if(Math.abs(dy) >= 3) world.tile(x - 8, y + dy).setBlock(berylliumWall, Team.malis);
        }
        turret(x - 5, y - 6, salvo, graphite);
        turret(x - 5, y + 6, breach, beryllium);
        if(citadel) turret(x - 8, y + 11, scatter, lead);

        vent(x + 5, y - 2);
        world.tile(x + 5, y - 2).setBlock(turbineCondenser, Team.malis);
        Tile factory = world.tile(x + 5, y + 1);
        factory.setBlock(tankFabricator, Team.malis, 0);
        world.tile(x + 3, y).setBlock(unloader, Team.malis);
        world.tile(x + 3, y + 2).setBlock(unloader, Team.malis);
        ((mindustry.world.blocks.storage.Unloader.UnloaderBuild)world.build(x + 3, y)).sortItem = beryllium;
        ((mindustry.world.blocks.storage.Unloader.UnloaderBuild)world.build(x + 3, y + 2)).sortItem = silicon;
        UnitFactoryBuild build = (UnitFactoryBuild)factory.build;
        build.currentPlan = 0;
        build.commandPos = new Vec2(26 * tilesize, y * tilesize);
    }
}





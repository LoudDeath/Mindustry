package mindustry.content;

import arc.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.util.*;
import mindustry.ai.types.*;
import mindustry.entities.*;
import mindustry.entities.abilities.*;
import mindustry.entities.bullet.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.type.*;
import mindustry.type.unit.*;

import static mindustry.Vars.*;

/** The Citadel's mobile factory, based on the heavy tank chassis. */
class SoloForge extends TankUnitType{
    private TextureRegion factoryRegion;

    SoloForge(){
        super("solo-forge");
        constructor = TankUnit::create;
        controller = u -> new GroundAI();
        hitSize = 43f;
        speed = 0.31f;
        rotateSpeed = 0.8f;
        health = 5200f;
        armor = 9f;
        crushFragile = true;
        targetPriority = 5f;
        drawItems = false;
        itemCapacity = 0;
        treadRects = UnitTypes.conquer.treadRects;
        tankMoveSound = Sounds.tankMoveHeavy;

        abilities.add(new EscortProduction());
        weapons.add(new Weapon("locus-weapon"){{
            reload = 80f;
            x = 0f;
            y = 8f;
            rotate = true;
            rotateSpeed = 2f;
            mirror = false;
            shootSound = Sounds.shootStell;
            bullet = new BasicBulletType(4f, 36f){{
                lifetime = 28f;
                width = 7f;
                height = 10f;
                status = SoloCampaign.phaseInterference;
                statusDuration = 4f * Time.toSeconds;
            }};
        }});
    }

    @Override
    public void loadIcon(){
        fullIcon = UnitTypes.conquer.fullIcon;
        uiIcon = UnitTypes.conquer.uiIcon;
    }

    @Override
    public void load(){
        super.load();
        var chassis = UnitTypes.conquer;
        region = chassis.region;
        cellRegion = chassis.cellRegion;
        previewRegion = chassis.previewRegion;
        treadRegion = chassis.treadRegion;
        treadRegions = chassis.treadRegions;
        outlineRegion = chassis.outlineRegion;
        wreckRegions = chassis.wreckRegions;
        clipSize = chassis.clipSize;
        factoryRegion = Core.atlas.find("tank-fabricator-top");
    }

    @Override
    public void drawBody(Unit unit){
        super.drawBody(unit);
        if(factoryRegion.found()){
            Tmp.v1.trns(unit.rotation, -9f);
            Draw.rect(factoryRegion, unit.x + Tmp.v1.x, unit.y + Tmp.v1.y, unit.rotation - 90f);
        }
    }

    private static class EscortProduction extends Ability{
        private static final int capacity = 6;
        private static final double escortFlag = 731620;
        private static final float interval = 35f * Time.toSeconds;

        EscortProduction(){
            display = false;
            data = 1f;
        }

        @Override
        public void update(Unit boss){
            if(net.client()) return;

            // Ability.data is serialized. The sign tracks the next unit, the magnitude tracks the cooldown.
            float elapsed = Math.min(interval + 1f, Math.abs(data) + Time.delta);
            data = Math.copySign(elapsed, data);
            if(elapsed < interval + 1f) return;

            int alive = Groups.unit.count(unit -> unit.team == boss.team && unit.flag() == escortFlag && !unit.dead());
            if(alive >= capacity) return;

            UnitType type = data > 0f ? UnitTypes.stell : UnitTypes.dagger;
            Tmp.v1.trns(boss.rotation, -boss.hitSize * 0.65f);
            float x = boss.x + Tmp.v1.x, y = boss.y + Tmp.v1.y;
            var tile = world.tileWorld(x, y);
            if(tile == null || tile.solid() || tile.floor().isDeep()) return;

            Unit escort = type.spawn(boss.team, x, y, boss.rotation);
            escort.flag(escortFlag);
            escort.apply(SoloCampaign.launchSurge, 8f * Time.toSeconds);
            Events.fire(new UnitCreateEvent(escort, null, boss));
            Units.notifyUnitSpawn(escort);
            Fx.spawn.at(escort);
            data = data > 0f ? -1f : 1f;
        }
    }
}

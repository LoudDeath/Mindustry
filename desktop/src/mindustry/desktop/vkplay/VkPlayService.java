package mindustry.desktop.vkplay;

import arc.ApplicationListener;
import arc.Core;
import arc.struct.*;
import arc.util.*;
import com.sun.jna.*;
import mindustry.*;
import mindustry.service.*;

import java.nio.file.*;
import java.util.concurrent.*;

/** Achievement-only client for the VK Play Steam emulation DLL. */
public class VkPlayService extends GameService implements ApplicationListener{
    private static final int statsReceived = 1101, statsStored = 1102, resultOk = 1;
    private static final int pending = 1, confirmed = 2;
    private static final long retryDelay = TimeUnit.MINUTES.toNanos(2);
    // The emulation DLL can leave native threads running even if initialization fails.
    private static Api loadedApi;

    private final Api api;
    private final Pointer user, stats;
    private final int pipe, appId;
    private final long account;
    private final String prefix;
    private final Memory callback;
    private final ObjectSet<String> submitted = new ObjectSet<>(), rejected = new ObjectSet<>();
    private long nextSync = System.nanoTime();
    private boolean ready, closed, storeTimedOut;

    public static void start(){
        Api api = null;
        boolean initialized = false;
        VkPlayService vk = null;
        try{
            Path launcher = VkPlayGraphics.launcher();
            Path directory = launcher == null ? Path.of("") : launcher.getParent();
            int appId = Integer.parseInt(Files.readString(directory.resolve("steam_appid.txt")).trim());
            if(appId <= 0 || appId > 0xffffff){
                throw new IllegalArgumentException("Invalid VK Play Steam emulation AppID");
            }
            Path dll = directory.resolve("steam_api64.dll").toRealPath();
            api = loadedApi = Native.load(dll.toString(), Api.class);
            initialized = api.SteamAPI_Init() != 0;
            if(!initialized){
                Log.warn("VK Play achievements unavailable. Launch the game through VK Play.");
                return;
            }

            vk = new VkPlayService(api, appId);
            Vars.service = vk;
            vk.init();
            Core.app.addListener(vk);
        }catch(Exception | LinkageError error){
            if(vk != null){
                vk.dispose();
                Vars.service = new GameService();
            }else if(initialized){
                api.SteamAPI_Shutdown();
            }
            Log.warn("VK Play achievements unavailable: @", error.toString());
        }
    }

    private VkPlayService(Api api, int appId){
        this.api = api;
        this.appId = appId;
        Pointer utils = api.SteamAPI_SteamUtils_v010();
        user = api.SteamAPI_SteamUser_v023();
        stats = api.SteamAPI_SteamUserStats_v012();
        pipe = api.SteamAPI_GetHSteamPipe();
        if(utils == null || user == null || stats == null || pipe == 0
            || api.SteamAPI_ISteamUtils_GetAppID(utils) != appId){
            throw new IllegalStateException("VK Play AppID or Steam emulation DLL does not match the build");
        }
        account = api.SteamAPI_ISteamUser_GetSteamID(user);
        if(account == 0 || api.SteamAPI_ISteamUser_BLoggedOn(user) == 0){
            throw new IllegalStateException("No signed-in VK Play player");
        }
        prefix = "vkplay-" + appId + "-" + Long.toUnsignedString(account) + "-";
        api.SteamAPI_ManualDispatch_Init();
        callback = new Memory(24);
    }

    @Override
    public boolean enabled(){
        return !closed;
    }

    @Override
    protected String achievementHistoryKey(String name){
        return prefix + name;
    }

    @Override
    public int getStat(String name, int def){
        return Core.settings.getInt(prefix + "stat-" + name, def);
    }

    @Override
    public void setStat(String name, int amount){
        if(!closed){
            Core.settings.put(prefix + "stat-" + name, amount);
        }
    }

    @Override
    public boolean isAchieved(String name){
        return Core.settings.getInt(prefix + "achievement-" + name, 0) != 0;
    }

    @Override
    public void completeAchievement(String name){
        if(!closed && supported(name) && !isAchieved(name)){
            Core.settings.put(prefix + "achievement-" + name, pending);
            Core.settings.manualSave();
        }
    }

    private static boolean supported(String name){
        return !name.equals(Achievement.downloadMapWorkshop.name()) && !name.equals(Achievement.publishMap.name());
    }

    @Override
    public void update(){
        if(closed) return;

        try{
            long current = api.SteamAPI_ISteamUser_GetSteamID(user);
            if(current != account){
                Log.warn("VK Play account is no longer available. Restart the game to resume achievement tracking.");
                dispose();
                return;
            }
            if(api.SteamAPI_ISteamUser_BLoggedOn(user) == 0) return;

            pollCallbacks();
            long now = System.nanoTime();
            if(now - nextSync >= 0){
                if(!submitted.isEmpty()){
                    if(!storeTimedOut){
                        storeTimedOut = true;
                        Log.warn("VK Play has not confirmed achievements. They will be retried on the next launch.");
                    }
                    return;
                }
                if(ready){
                    submitPending();
                }else{
                    api.SteamAPI_ISteamUserStats_RequestCurrentStats(stats);
                }
                nextSync = now + retryDelay;
            }
        }catch(RuntimeException | LinkageError error){
            Log.warn("VK Play achievement sync stopped: @", error.toString());
            dispose();
        }
    }

    private void submitPending(){
        for(Achievement achievement : Achievement.all){
            String name = achievement.name();
            if(!supported(name) || rejected.contains(name)
                || Core.settings.getInt(prefix + "achievement-" + name, 0) != pending) continue;

            if(api.SteamAPI_ISteamUserStats_SetAchievement(stats, name) != 0){
                submitted.add(name);
            }else{
                // Missing or unpublished definitions can be retried on the next launch.
                rejected.add(name);
                Log.warn("VK Play did not accept achievement @", name);
            }
        }
        if(!submitted.isEmpty() && api.SteamAPI_ISteamUserStats_StoreStats(stats) == 0){
            submitted.clear();
        }
    }

    private void pollCallbacks(){
        api.SteamAPI_ManualDispatch_RunFrame(pipe);
        while(api.SteamAPI_ManualDispatch_GetNextCallback(pipe, callback) != 0){
            try{
                // CallbackMsg_t on Windows x64: user, callback ID, payload pointer, payload size.
                int type = callback.getInt(4), size = callback.getInt(16);
                Pointer data = callback.getPointer(8);
                if(data == null || size < 12 || (data.getLong(0) & 0xffffffL) != appId) continue;

                int result = data.getInt(8);
                if(type == statsReceived && size >= 24 && data.getLong(16) == account && result == resultOk){
                    ready = true;
                    nextSync = System.nanoTime();
                }else if(type == statsStored && !submitted.isEmpty()){
                    if(result == resultOk){
                        for(String name : submitted){
                            Core.settings.put(prefix + "achievement-" + name, confirmed);
                        }
                        Core.settings.manualSave();
                    }else{
                        ready = false;
                        Log.warn("VK Play could not save achievements (result @).", result);
                    }
                    submitted.clear();
                    storeTimedOut = false;
                }
            }finally{
                api.SteamAPI_ManualDispatch_FreeLastCallback(pipe);
            }
        }
    }

    @Override
    public void dispose(){
        if(closed) return;

        closed = true;
        callback.close();
        api.SteamAPI_Shutdown();
    }

    // Steamworks flat API for VK Play's v012 stats interface. C++ bool is one byte.
    public interface Api extends Library{
        byte SteamAPI_Init();
        void SteamAPI_Shutdown();
        int SteamAPI_GetHSteamPipe();
        Pointer SteamAPI_SteamUtils_v010();
        Pointer SteamAPI_SteamUser_v023();
        Pointer SteamAPI_SteamUserStats_v012();
        int SteamAPI_ISteamUtils_GetAppID(Pointer self);
        long SteamAPI_ISteamUser_GetSteamID(Pointer self);
        byte SteamAPI_ISteamUser_BLoggedOn(Pointer self);
        byte SteamAPI_ISteamUserStats_RequestCurrentStats(Pointer self);
        byte SteamAPI_ISteamUserStats_SetAchievement(Pointer self, String name);
        byte SteamAPI_ISteamUserStats_StoreStats(Pointer self);
        void SteamAPI_ManualDispatch_Init();
        void SteamAPI_ManualDispatch_RunFrame(int pipe);
        byte SteamAPI_ManualDispatch_GetNextCallback(int pipe, Pointer callback);
        void SteamAPI_ManualDispatch_FreeLastCallback(int pipe);
    }
}

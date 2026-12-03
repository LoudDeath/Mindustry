package mindustry.desktop.vkplay;

import arc.util.*;
import com.sun.jna.*;
import mindustry.core.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Restarts the packaged Windows client with software OpenGL after a graphics initialization failure. */
public final class VkPlayGraphics{
    private static final String glLibrary = "SDL_OPENGL_LIBRARY";
    private static NativeLibrary softwareGl;

    public static void loadSoftwareRenderer(){
        Path launcher = launcher();
        if(launcher == null) return;

        Path renderer = renderer(launcher);
        if(renderer.toString().equals(System.getenv(glLibrary))){
            // Keep the DLL loaded so GLEW and SDL use the same OpenGL implementation.
            softwareGl = NativeLibrary.getInstance(renderer.toString());
        }
    }

    public static boolean retry(Throwable error, String[] args){
        Path launcher = launcher();
        if(launcher == null || System.getenv(glLibrary) != null) return false;

        String message = Strings.getFinalMessage(error).toLowerCase(Locale.ROOT);
        if(!message.contains("glew failed to initialize") && !message.contains("could not create gl context")
            && !message.contains("could not initialize opengl") && !message.contains("opengl 2.0 or higher")) return false;

        Path renderer = renderer(launcher);
        if(!Files.isRegularFile(renderer)) return false;

        List<String> command = new ArrayList<>(args.length + 1);
        command.add(launcher.toString());
        Collections.addAll(command, args);
        ProcessBuilder process = new ProcessBuilder(command).directory(launcher.getParent().toFile()).inheritIO();
        process.environment().put(glLibrary, renderer.toString());
        try{
            Log.warn("OpenGL initialization failed. Restarting with software OpenGL: @", message);
            System.exit(process.start().waitFor());
            return true;
        }catch(IOException failure){
            Log.err("Could not start the software OpenGL client.", failure);
            return false;
        }catch(InterruptedException interrupted){
            Thread.currentThread().interrupt();
            return false;
        }
    }

    static Path launcher(){
        if(!OS.isWindows || !"vkplay".equals(Version.modifier)) return null;
        String executable = System.getProperty("mindustry.vkplay.launcher");
        return executable == null ? null : Path.of(executable).toAbsolutePath();
    }

    private static Path renderer(Path launcher){
        return launcher.resolveSibling("software-gl").resolve("opengl32.dll");
    }
}

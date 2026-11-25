package edu.utd.cs4361.lumen.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import edu.utd.cs4361.lumen.LumenLabyrinth;

/** Desktop entry point for CS4361 Team 11's Lumen Labyrinth. */
public final class DesktopLauncher {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Lumen Labyrinth | Team 11");
        config.setWindowedMode(1440, 900);
        config.useVsync(true);
        config.setForegroundFPS(144);
        new Lwjgl3Application(new LumenLabyrinth(), config);
    }
}

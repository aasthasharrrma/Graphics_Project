package edu.utd.cs4361.lumen.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3WindowAdapter;
import edu.utd.cs4361.lumen.LumenLabyrinth;

/** Desktop entry point for CS4361 Team 11's Lumen Labyrinth. */
public final class DesktopLauncher {
    public static void main(String[] args) {
        if (MacStartup.relaunchIfNeeded(args)) return;
        LumenLabyrinth game = new LumenLabyrinth();
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Lumen Labyrinth | Team 11");
        config.setWindowedMode(1440, 900);
        config.useVsync(true);
        config.setForegroundFPS(144);
        // A key released while another window has focus never sends keyUp, which used to
        // leave the player walking on their own after Cmd+Tab. Clear input on focus loss.
        config.setWindowListener(new Lwjgl3WindowAdapter() {
            @Override public void focusLost() { game.releaseInput(); }
            @Override public void iconified(boolean isIconified) { if (isIconified) game.releaseInput(); }
        });
        new Lwjgl3Application(game, config);
    }
}

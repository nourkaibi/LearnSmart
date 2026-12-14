package com.learnsmart.gui;

import com.learnsmart.LearnSmart;
import com.learnsmart.ai.AISettingsStore;
import com.learnsmart.app.AppContext;
import com.learnsmart.storage.FileDataStore;
import javax.swing.SwingUtilities;

/** Entry point of the graphical version. */
public final class GuiApp {
    private GuiApp() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(GuiApp::start);
    }

    private static void start() {
        Theme.install();
        AISettingsStore settings = AISettingsStore.defaultLocation();
        AppContext context = AppContext.open(FileDataStore.defaultLocation(),
                LearnSmart.startingAIConfig(settings));
        if (context.startupMessage() != null) Widgets.info(null, context.startupMessage());
        openWindow(context, settings);
    }

    /** Asks for a profile and opens the main window, or exits. */
    static void openWindow(AppContext context, AISettingsStore settings) {
        if (new ProfileDialog(context).choose() == null) {
            context.save();
            System.exit(0);
        }
        new MainWindow(context, settings).setVisible(true);
    }
}

package com.learnsmart;

import com.learnsmart.ai.AIConfig;
import com.learnsmart.ai.AISettingsStore;
import com.learnsmart.app.AppContext;
import com.learnsmart.gui.GuiApp;
import com.learnsmart.storage.FileDataStore;
import com.learnsmart.ui.AssistantScreen;
import com.learnsmart.ui.Console;
import com.learnsmart.ui.LibraryScreen;
import com.learnsmart.ui.ProgressScreen;
import com.learnsmart.ui.QuizScreen;
import com.learnsmart.ui.StudentsScreen;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Entry point. Without arguments: the console version. --gui opens the window
 * and --demo runs the scripted scenarios.
 */
public final class LearnSmart {
    private LearnSmart() { }

    public static void main(String[] args) {
        String mode = args.length > 0 ? args[0] : "";
        if (mode.equals("--demo")) {
            DemoScenarios.run(System.out);
        } else if (mode.equals("--gui")) {
            GuiApp.main(args);
        } else {
            runConsole(new Console(new Scanner(System.in), System.out));
        }
    }

    /** Saved AI settings, else a key from the environment, else the simulated AI. */
    public static AIConfig startingAIConfig(AISettingsStore settings) {
        return settings.load().orElseGet(() -> AIConfig.fromEnvironment(System.getenv()));
    }

    private static void runConsole(Console console) {
        console.print("LEARNSMART - your study assistant");
        AISettingsStore settings = AISettingsStore.defaultLocation();
        AppContext context = AppContext.open(FileDataStore.defaultLocation(), startingAIConfig(settings));
        if (context.startupMessage() != null) console.print(context.startupMessage());
        console.print("Data file: " + context.storageLocation());
        console.print("AI: " + context.ai().getName());
        context.setAIStatusListener(console::print);
        try {
            StudentsScreen profiles = new StudentsScreen(console, context);
            while (profiles.chooseProfile()) {
                if (!mainMenu(console, context, settings)) break;
            }
        } catch (NoSuchElementException inputClosed) {
            console.print("\nInput closed.");
        }
        context.save();
        console.print("Your data is saved. Goodbye and good luck with your studies!");
    }

    /** Returns true to go back to the profiles, false to exit. */
    private static boolean mainMenu(Console console, AppContext context, AISettingsStore settings) {
        QuizScreen quizzes = new QuizScreen(console, context);
        LibraryScreen library = new LibraryScreen(console, context);
        ProgressScreen progress = new ProgressScreen(console, context);
        AssistantScreen assistant = new AssistantScreen(console, context, settings);

        console.print("Welcome, " + context.student().getName() + "!");
        while (true) {
            int choice = console.menu("MAIN MENU", "Exit", "Quizzes", "Courses and notes",
                    "Progress and goals", "Study assistant (AI)", "Switch profile");
            switch (choice) {
                case 0 -> { return false; }
                case 1 -> quizzes.show();
                case 2 -> library.show();
                case 3 -> progress.show();
                case 4 -> assistant.show();
                case 5 -> { return true; }
                default -> { }
            }
        }
    }
}

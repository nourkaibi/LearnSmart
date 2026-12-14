package com.learnsmart.ui;

import com.learnsmart.ai.AIConfig;
import com.learnsmart.ai.AIProvider;
import com.learnsmart.ai.AISettingsStore;
import com.learnsmart.app.AppContext;
import com.learnsmart.app.TextReports;
import com.learnsmart.models.Course;
import com.learnsmart.models.Difficulty;
import com.learnsmart.models.LearningResource;
import com.learnsmart.models.Quiz;
import com.learnsmart.services.RecommendationService;
import com.learnsmart.strategies.GoalBasedStrategy;
import com.learnsmart.strategies.Recommendation;
import com.learnsmart.strategies.RecommendationStrategy;
import com.learnsmart.strategies.WeaknessBasedStrategy;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/** Recommendations, AI practice quizzes, questions, summaries and AI settings. */
public class AssistantScreen extends Screen {
    private final AISettingsStore settings;

    public AssistantScreen(Console console, AppContext context, AISettingsStore settings) {
        super(console, context);
        this.settings = settings;
    }

    @Override
    public void show() {
        int choice;
        while ((choice = console.menu("STUDY ASSISTANT - AI: " + TextReports.aiStatus(context),
                "Back", "What should I review? (quiz weaknesses)", "Which goal can I finish next?",
                "Ask a question", "Create an AI practice quiz", "Summarise a note",
                "AI settings (provider and key)",
                "Switch the AI " + (context.provider().isOnline() ? "off" : "on")
                        + " (outage demo)")) != 0) {
            switch (choice) {
                case 1 -> recommend(new WeaknessBasedStrategy());
                case 2 -> recommend(new GoalBasedStrategy());
                case 3 -> attempt(() -> console.print("\n" + TextReports.answer(
                        context, console.readText("Your question: "))));
                case 4 -> attempt(this::practise);
                case 5 -> summarise();
                case 6 -> attempt(this::configure);
                case 7 -> context.provider().setOnline(!context.provider().isOnline());
                default -> { }
            }
        }
    }

    /** Shows a recommendation and offers to create its practice quiz. */
    public void recommend(RecommendationStrategy strategy) {
        context.recommendations().setStrategy(strategy);
        Recommendation result = context.recommendations().recommend(student());
        console.title("RECOMMENDATION");
        console.print(TextReports.recommendation(result));
        if (result.hasPractice() && console.confirm("Create a practice quiz on "
                + result.practiceTopic() + " now?"))
            attempt(() -> showPractice(context.recommendations().practiceFor(student(), result).orElseThrow()));
    }

    /** Prints a generated quiz and saves it. */
    public void showPractice(Quiz quiz) {
        saveChanges();
        console.print("\n" + TextReports.practiceQuiz(context, quiz));
    }

    private void practise() {
        Course course = chooseCourse("PRACTICE FOR WHICH COURSE?");
        if (course == null) return;
        if (!course.getTopics().isEmpty())
            console.print("Topics: " + String.join(", ", course.getTopics()));
        String topic = console.readText("Topic: ");
        Difficulty level = console.choose("DIFFICULTY", Arrays.asList(Difficulty.values()));
        if (level == null) return;
        int count = console.readInt("How many questions (1-10)? ", 1, 10);
        console.print("Asking " + context.ai().getName() + "...");
        RecommendationService service = context.recommendations();
        showPractice(service.createPracticeQuiz(student(), course, topic, level, count));
    }

    private void summarise() {
        List<LearningResource> notes = student().getCourses().stream()
                .flatMap(c -> c.getResources().stream()).toList();
        LearningResource note = console.choose("SUMMARISE WHICH NOTE?", notes);
        if (note != null) console.print("\n" + TextReports.summary(context, note));
    }

    private void configure() {
        AIConfig current = context.aiConfig();
        console.print("Current provider: " + current.provider() + ", model " + current.model()
                + ", key " + current.keyStatus() + ".");
        AIProvider provider = console.choose("CHOOSE A PROVIDER", Arrays.asList(AIProvider.values()));
        if (provider == null) return;
        String key = "";
        String model = "";
        String baseUrl = "";
        if (provider.isReal()) {
            String fromEnvironment = System.getenv(provider.keyVariable());
            if (fromEnvironment != null && !fromEnvironment.isBlank()) {
                console.print("Using the key from the environment variable " + provider.keyVariable() + ".");
                key = fromEnvironment;
            } else {
                key = console.readLine("API key (Enter = none" + (provider.usesBaseUrl()
                        ? ", fine for a local Ollama server" : "") + "): ");
            }
            model = console.readOrKeep("Model", provider.defaultModel());
            if (provider.usesBaseUrl())
                baseUrl = console.readOrKeep("Base URL (Ollama: http://localhost:11434/v1)",
                        provider.defaultBaseUrl());
        }
        AIConfig config = new AIConfig(provider, key, model, baseUrl);
        context.configureAI(config);
        boolean remember = provider.isReal() && !key.isEmpty()
                && console.confirm("Remember the key on this computer (stored as plain text in your home folder)?");
        try {
            settings.save(config, remember);
        } catch (IOException ex) {
            console.print("The settings could not be saved: " + ex.getMessage());
        }
        console.print("AI provider: " + context.ai().getName());
        if (provider.isReal()) {
            console.print("Testing the connection...");
            String reply = context.ai().answerQuestion("Reply with the single word OK.", List.of());
            console.print(context.ai().usedFallback()
                    ? "The test failed: " + context.ai().getLastProblem() + " The offline fallback will be used."
                    : "Connection works. Reply: " + reply);
        }
    }
}

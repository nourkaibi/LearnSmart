package com.learnsmart.app;

import com.learnsmart.ai.AIConfig;
import com.learnsmart.ai.AIServiceFactory;
import com.learnsmart.ai.OfflineAIService;
import com.learnsmart.ai.ResilientAIService;
import com.learnsmart.ai.SwitchableAIService;
import com.learnsmart.data.CourseCatalog;
import com.learnsmart.data.CourseExporter;
import com.learnsmart.data.CourseImporter;
import com.learnsmart.data.SampleData;
import com.learnsmart.models.Student;
import com.learnsmart.models.StudentRegistry;
import com.learnsmart.services.NoteSearch;
import com.learnsmart.services.ProgressTracker;
import com.learnsmart.services.RecommendationService;
import com.learnsmart.storage.DataStore;
import com.learnsmart.storage.MemoryDataStore;
import com.learnsmart.strategies.WeaknessBasedStrategy;
import java.io.IOException;

/**
 * Creates the shared objects once, for both the console and the window: the
 * saved profiles, the AI chain and the services. AI chain:
 * Resilient( Switchable( chosen provider ), Offline ).
 */
public class AppContext {
    private final DataStore store;
    private final StudentRegistry registry;
    private final AIServiceFactory aiFactory;
    private final SwitchableAIService provider;
    private final ResilientAIService ai;
    private final RecommendationService recommendations;
    private final ProgressTracker tracker = new ProgressTracker();
    private final NoteSearch noteSearch = new NoteSearch();
    private final CourseImporter importer = new CourseImporter();
    private final CourseExporter exporter = new CourseExporter();
    private final com.learnsmart.data.LectureImporter lectureImporter = new com.learnsmart.data.LectureImporter();
    private com.learnsmart.catalog.CatalogService catalog;
    private AIConfig aiConfig;
    private Student student;
    private String startupMessage;
    private String saveProblem;

    public AppContext(DataStore store, StudentRegistry registry, AIServiceFactory aiFactory,
                      AIConfig aiConfig) {
        if (store == null || registry == null || aiFactory == null)
            throw new IllegalArgumentException("Store, registry and AI factory are required.");
        this.store = store;
        this.registry = registry;
        this.aiFactory = aiFactory;
        this.aiConfig = aiConfig == null ? AIConfig.simulated() : aiConfig;
        this.provider = new SwitchableAIService(aiFactory.create(this.aiConfig));
        this.ai = new ResilientAIService(provider, fallbackFor(this.aiConfig));
        this.recommendations = new RecommendationService(new WeaknessBasedStrategy(), ai);
    }

    /** A context for one student, kept in memory, with the simulated AI (demo and tests). */
    public AppContext(Student student) {
        this(new MemoryDataStore(), new StudentRegistry(), new AIServiceFactory(), AIConfig.simulated());
        if (student == null) throw new IllegalArgumentException("A student is required.");
        registry.add(student);
        this.student = student;
    }

    /** Loads the saved profiles. On the first run the demo student is created. */
    public static AppContext open(DataStore store, AIConfig aiConfig) {
        StudentRegistry registry = null;
        String message = null;
        try {
            registry = store.load().orElse(null);
        } catch (IOException ex) {
            try {
                message = store.recoverFromUnreadableData();
            } catch (IOException moveFailed) {
                message = "The saved data could not be read: " + ex.getMessage();
            }
        }
        if (registry == null) {
            registry = new StudentRegistry();
            registry.add(SampleData.createSampleStudent(registry.nextId()));
        }
        AppContext context = new AppContext(store, registry, new AIServiceFactory(), aiConfig);
        context.startupMessage = message;
        context.save();
        return context;
    }

    // ---------- students ----------

    public StudentRegistry registry() { return registry; }

    /** The student who is using the program. */
    public Student student() {
        if (student == null) throw new IllegalStateException("No student is selected.");
        return student;
    }

    public boolean hasStudent() { return student != null; }

    public void selectStudent(Student selected) {
        if (selected == null || !registry.getStudents().contains(selected))
            throw new IllegalArgumentException("Unknown student.");
        this.student = selected;
    }

    /** Creates a profile, optionally with the six sample courses, selects it and saves. */
    public Student createStudent(String name, String email, boolean includeSamples) {
        Student created = registry.register(name, email);
        if (includeSamples) CourseCatalog.createCourses().forEach(created::enrollInCourse);
        selectStudent(created);
        save();
        return created;
    }

    /** Recreates the demo student with its original data. */
    public Student resetDemoStudent() {
        registry.findByEmail(SampleData.DEMO_EMAIL).ifPresent(registry::remove);
        Student demo = SampleData.createSampleStudent(registry.nextId());
        registry.add(demo);
        selectStudent(demo);
        save();
        return demo;
    }

    public void deleteStudent(Student removed) {
        registry.remove(removed);
        if (student == removed) student = null;
        save();
    }

    // ---------- saving ----------

    /** Saves everything. Returns false (and keeps the reason) if it failed. */
    public boolean save() {
        try {
            store.save(registry);
            saveProblem = null;
            return true;
        } catch (IOException | RuntimeException ex) {
            saveProblem = "Could not save: " + ex.getMessage();
            return false;
        }
    }

    /** The reason the last save failed, or null. */
    public String saveProblem() { return saveProblem; }

    /** A message to show once after starting, or null. */
    public String startupMessage() { return startupMessage; }

    public String storageLocation() { return store.describe(); }

    // ---------- AI ----------

    /** Replaces the AI provider. The outage switch and the fallback stay in place. */
    public void configureAI(AIConfig config) {
        provider.setProvider(aiFactory.create(config));
        ai.setFallback(fallbackFor(config));
        aiConfig = config;
    }

    /**
     * When a real provider fails, the simulated AI takes over (it still uses the
     * student's notes). When the simulated AI itself is switched off, the fixed
     * offline answers are used.
     */
    private static com.learnsmart.ai.AIService fallbackFor(AIConfig config) {
        return config.provider().isReal() ? new com.learnsmart.ai.SimulatedAIService() : new OfflineAIService();
    }

    public AIConfig aiConfig() { return aiConfig; }

    /** Receives progress messages from the AI, such as "busy, trying again in 10 s". */
    public void setAIStatusListener(java.util.function.Consumer<String> listener) {
        aiFactory.setStatusListener(listener);
    }

    /** The outage switch around the chosen provider. */
    public SwitchableAIService provider() { return provider; }

    /** The AI used by the screens: falls back to offline answers automatically. */
    public ResilientAIService ai() { return ai; }

    // ---------- services ----------

    public RecommendationService recommendations() { return recommendations; }
    public ProgressTracker tracker() { return tracker; }
    public NoteSearch noteSearch() { return noteSearch; }
    public CourseImporter importer() { return importer; }
    public CourseExporter exporter() { return exporter; }
    public com.learnsmart.data.LectureImporter lectureImporter() { return lectureImporter; }

    /** The school programmes included in the application (read once, when first needed). */
    public com.learnsmart.catalog.CatalogService catalog() {
        if (catalog == null) catalog = com.learnsmart.catalog.CatalogService.included();
        return catalog;
    }
}

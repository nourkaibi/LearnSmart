# LearnSmart

A Java 17 study assistant with a console and a desktop (Swing) interface. It manages students, courses and lecture notes, generates quizzes, tracks progress, builds mind maps, and includes a Pomodoro focus timer and a study coach. AI features work with Google Gemini, Anthropic Claude or any OpenAI-compatible API (e.g. Groq), and fall back to a built-in simulated AI when no key is set.

## Run

Requires Java 17+ and Maven.

```bash
mvn package
mvn exec:java -Dexec.mainClass=com.learnsmart.LearnSmart                 # console
mvn exec:java -Dexec.mainClass=com.learnsmart.LearnSmart -Dexec.args=--gui # desktop app
mvn exec:java -Dexec.mainClass=com.learnsmart.LearnSmart -Dexec.args=--demo # scripted demo
mvn test
```

You can also open the project in IntelliJ / Eclipse and run `com.learnsmart.LearnSmart`.

## AI setup (optional)

Set one of these environment variables, or enter a key in the app's AI settings:

- `GEMINI_API_KEY` (free tier available)
- `ANTHROPIC_API_KEY`
- `GROQ_API_KEY`

Without a key the app uses its offline simulated AI. Keys and user data are stored in `~/.learnsmart/`, outside the repository.

## Project structure

| Package | Purpose |
|---|---|
| `models` | Students, courses, goals, quiz attempts |
| `ai` | AI providers, fallback and settings |
| `catalog` | Programme catalogue (`resources/programmes`) |
| `storage`, `data` | Saving and loading user data |
| `questions`, `strategies`, `services` | Quiz generation and recommendations |
| `coach`, `focus` | Study coach and Pomodoro timer |
| `ui` / `gui` | Console screens / Swing desktop app |

## Documentation

- `LearnSmart Final Report .pdf` – project report
- `LearnSmart-UML.drawio` and the PNG exports – UML diagrams
- `examples/` – sample course files to import

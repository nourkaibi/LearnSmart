package com.learnsmart.gui;

import com.learnsmart.ai.AIConfig;
import com.learnsmart.ai.AIProvider;
import com.learnsmart.ai.AISettingsStore;
import com.learnsmart.app.AppContext;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.util.List;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/** Choose the AI provider, paste a key and test the connection. */
class AISettingsDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private final transient AppContext context;
    private final transient AISettingsStore store;
    private final JComboBox<AIProvider> provider = new JComboBox<>(AIProvider.values());
    private final JPasswordField key = new JPasswordField(30);
    private final JComboBox<String> model = new JComboBox<>();
    private final JTextField baseUrl = new JTextField(30);
    private final JCheckBox remember = new JCheckBox("Remember the key on this computer (plain text in your home folder)");
    private final JLabel help = Widgets.label("", Theme.SMALL, Theme.MUTED);
    private final JLabel result = Widgets.label(" ", Theme.BOLD, Theme.INK);
    private JLabel baseUrlLabel;
    private boolean changed;

    private AISettingsDialog(Component parent, AppContext context, AISettingsStore store) {
        super(SwingUtilities.getWindowAncestor(parent), "AI settings", ModalityType.APPLICATION_MODAL);
        this.context = context;
        this.store = store;
        remember.setOpaque(false);
        AIConfig current = context.aiConfig();
        provider.setSelectedItem(current.provider());
        key.setText(current.apiKey());
        model.setEditable(true);
        current.provider().suggestedModels().forEach(model::addItem);
        model.setSelectedItem(current.model());
        baseUrl.setText(current.baseUrl());
        provider.addActionListener(e -> providerChanged(true));

        JPanel form = Widgets.transparent(new GridBagLayout());
        int row = 0;
        row = add(form, row, "Provider", provider);
        row = add(form, row, "API key", key);
        row = add(form, row, "Model", model);
        row = add(form, row, "Base URL", baseUrl);
        baseUrlLabel = (JLabel) form.getComponent(form.getComponentCount() - 2);
        row = add(form, row, "", remember);
        row = add(form, row, "", help);
        add(form, row, "", result);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.BACKGROUND);
        root.setBorder(Theme.padding(18));
        root.add(Widgets.header("AI provider", "Use the simulated AI, or connect a real one with your own key.",
                Theme.PINK), BorderLayout.NORTH);
        root.add(Widgets.card(null, form), BorderLayout.CENTER);
        JPanel buttons = Widgets.transparent(new BorderLayout());
        buttons.add(Widgets.row(new PillButton("Test connection", Theme.SKY, true, this::test)), BorderLayout.WEST);
        buttons.add(Widgets.row(new PillButton("Cancel", Theme.LINE, true, this::dispose),
                new PillButton("Save", Theme.PINK, this::save)), BorderLayout.EAST);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);
        providerChanged(false);
        pack();
        setLocationRelativeTo(parent);
    }

    /** Shows the dialog; returns true if the provider was changed. */
    static boolean show(Component parent, AppContext context, AISettingsStore store) {
        AISettingsDialog dialog = new AISettingsDialog(parent, context, store);
        dialog.setVisible(true);
        return dialog.changed;
    }

    private void providerChanged(boolean resetFields) {
        AIProvider chosen = (AIProvider) provider.getSelectedItem();
        if (resetFields) {
            model.removeAllItems();
            chosen.suggestedModels().forEach(model::addItem);
            model.setSelectedItem(chosen.defaultModel());
            baseUrl.setText(chosen.defaultBaseUrl());
            String fromEnvironment = chosen.isReal() ? System.getenv(chosen.keyVariable()) : null;
            key.setText(fromEnvironment == null ? "" : fromEnvironment);
        }
        key.setEnabled(chosen.isReal());
        model.setEnabled(chosen.isReal());
        baseUrl.setVisible(chosen.usesBaseUrl());
        baseUrlLabel.setVisible(chosen.usesBaseUrl());
        remember.setEnabled(chosen.isReal());
        help.setText("<html>" + switch (chosen) {
            case SIMULATED -> "Works offline. Questions are built from your own notes.";
            case GEMINI -> "Free key from Google AI Studio, or set GEMINI_API_KEY.<br>gemini-3.5-flash-lite is"
                    + " lighter and its free tier allows more requests than the Flash models.";
            case CLAUDE -> "Key from the Claude Console. Or set the variable ANTHROPIC_API_KEY.";
            case OPENAI_COMPATIBLE -> "Groq has a free key (console.groq.com), or set GROQ_API_KEY."
                    + "<br>For OpenAI use https://api.openai.com/v1; for Ollama on this computer"
                    + " use http://localhost:11434/v1 and no key.";
        } + "</html>");
        result.setText(" ");
        pack();
    }

    private AIConfig config() {
        return new AIConfig((AIProvider) provider.getSelectedItem(), new String(key.getPassword()),
                String.valueOf(model.getEditor().getItem()), baseUrl.getText());
    }

    private void apply() {
        context.configureAI(config());
        changed = true;
    }

    private void test() {
        try {
            apply();
        } catch (IllegalArgumentException ex) {
            Widgets.error(this, ex.getMessage());
            return;
        }
        result.setText("Testing...");
        context.setAIStatusListener(message -> javax.swing.SwingUtilities.invokeLater(
                () -> result.setText("<html>" + message + "</html>")));
        Widgets.inBackground(this,
                () -> context.ai().answerQuestion("Reply with the single word OK.", List.of()),
                reply -> result.setText("<html>" + (context.ai().usedFallback()
                        ? "Not working: " + context.ai().getLastProblem()
                        : "Connected. " + context.ai().getName() + " replied: " + shorten(reply)) + "</html>"),
                () -> { });
    }

    private static String shorten(String text) {
        return text.length() > 60 ? text.substring(0, 60) + "..." : text;
    }

    private void save() {
        try {
            apply();
            store.save(config(), remember.isSelected());
            dispose();
        } catch (IllegalArgumentException ex) {
            Widgets.error(this, ex.getMessage());
        } catch (IOException ex) {
            Widgets.error(this, "The provider is in use, but the settings could not be saved: " + ex.getMessage());
            dispose();
        }
    }

    private static int add(JPanel form, int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 4, 5, 8);
        c.gridy = row;
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        form.add(Widgets.label(label, Theme.BOLD, Theme.INK), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(field, c);
        return row + 1;
    }
}

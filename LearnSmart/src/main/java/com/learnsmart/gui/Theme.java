package com.learnsmart.gui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.UIManager;
import javax.swing.border.Border;

/** Colours, fonts and Swing defaults of the LearnSmart design. */
final class Theme {
    private Theme() { }

    // The four brand colours.
    static final Color MINT = new Color(0xA8EDC7);
    static final Color SKY = new Color(0xC5F0FF);
    static final Color PINK = new Color(0xF4AAFF);
    static final Color PEACH = new Color(0xFFD28F);

    // Neutrals chosen to keep dark text readable on every brand colour.
    static final Color INK = new Color(0x2E2A3D);
    static final Color MUTED = new Color(0x6E6982);
    static final Color BACKGROUND = new Color(0xFAF8FD);
    static final Color CARD = Color.WHITE;
    static final Color LINE = new Color(0xE9E4F2);
    static final Color DANGER = new Color(0xFFB3B3);

    static final String FAMILY = pickFamily();

    /**
     * Size factor for the current screen: 1.0 on a 900-pixel-high screen, smaller on
     * small laptops and bigger on large monitors, so the window always fits and reads well.
     */
    static final double SCALE = screenScale();

    static Font font(int style, float size) {
        return new Font(FAMILY, style, (int) Math.round(size * SCALE));
    }

    /** A length in pixels adjusted to the screen. */
    static int px(int pixels) { return (int) Math.round(pixels * SCALE); }

    private static double screenScale() {
        try {
            if (GraphicsEnvironment.isHeadless()) return 1.0;
            java.awt.Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getMaximumWindowBounds();
            return Math.max(0.8, Math.min(1.4, screen.height / 900.0));
        } catch (java.awt.HeadlessException ex) {
            return 1.0;
        }
    }

    static final Font BODY = font(Font.PLAIN, 14);
    static final Font SMALL = font(Font.PLAIN, 12);
    static final Font BOLD = font(Font.BOLD, 14);
    static final Font TITLE = font(Font.BOLD, 24);
    static final Font HEADING = font(Font.BOLD, 16);

    /** A slightly darker version of a colour, for borders and hover states. */
    static Color darker(Color color, double factor) {
        return new Color((int) (color.getRed() * factor), (int) (color.getGreen() * factor),
                (int) (color.getBlue() * factor));
    }

    /** A lighter tint of a colour (mixed with white). */
    static Color tint(Color color, double amount) {
        return new Color(mix(color.getRed(), amount), mix(color.getGreen(), amount),
                mix(color.getBlue(), amount));
    }

    private static int mix(int channel, double amount) {
        return (int) Math.round(channel + (255 - channel) * amount);
    }

    static Border padding(int size) {
        int p = px(size);
        return BorderFactory.createEmptyBorder(p, p, p, p);
    }

    /** Applies the design to the standard Swing components. Call before creating windows. */
    static void install() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels())
                if (info.getName().equals("Nimbus")) {
                    UIManager.put("control", BACKGROUND);
                    UIManager.put("nimbusBase", new Color(0x9C86B8));
                    UIManager.put("nimbusBlueGrey", new Color(0xD9D2E6));
                    UIManager.put("nimbusFocus", darker(PINK, 0.8));
                    UIManager.put("nimbusSelectionBackground", darker(SKY, 0.75));
                    UIManager.put("nimbusSelection", darker(SKY, 0.75));
                    UIManager.put("text", INK);
                    UIManager.put("textForeground", INK);
                    UIManager.put("nimbusLightBackground", CARD);
                    UIManager.put("info", CARD);
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            // keep the default look; the custom components still use the theme
        }
        for (String key : new String[]{"Label.font", "Button.font", "TextField.font",
                "PasswordField.font", "TextArea.font", "ComboBox.font", "List.font", "Table.font",
                "TableHeader.font", "CheckBox.font", "RadioButton.font", "Spinner.font",
                "OptionPane.messageFont", "OptionPane.buttonFont", "ToolTip.font"})
            UIManager.put(key, BODY);
        UIManager.put("Table.alternateRowColor", tint(SKY, 0.7));
        UIManager.put("OptionPane.background", BACKGROUND);
        UIManager.put("Panel.background", BACKGROUND);
    }

    private static String pickFamily() {
        String[] installed = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getAvailableFontFamilyNames();
        for (String wanted : new String[]{"Segoe UI", "SF Pro Text", "Helvetica Neue",
                "Inter", "DejaVu Sans", "Arial"})
            if (Arrays.asList(installed).contains(wanted)) return wanted;
        return Font.SANS_SERIF;
    }
}

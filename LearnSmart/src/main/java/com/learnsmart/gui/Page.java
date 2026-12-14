package com.learnsmart.gui;

import com.learnsmart.app.AppContext;
import com.learnsmart.models.Student;
import java.awt.BorderLayout;
import java.awt.Color;
import javax.swing.JPanel;

/** Base class of the four pages: a coloured header and access to the shell. */
abstract class Page extends JPanel implements Refreshable {
    private static final long serialVersionUID = 1L;

    protected final transient Shell shell;
    protected final Color accent;

    protected Page(Shell shell, String title, String subtitle, Color accent) {
        super(new BorderLayout(0, 16));
        this.shell = shell;
        this.accent = accent;
        setBackground(Theme.BACKGROUND);
        setBorder(Theme.padding(20));
        add(Widgets.header(title, subtitle, accent), BorderLayout.NORTH);
    }

    protected AppContext context() { return shell.context(); }

    protected Student student() { return shell.context().student(); }

    /** Runs a change, saves it and refreshes; shows validation errors instead of crashing. */
    protected boolean change(Runnable action) {
        try {
            action.run();
            shell.changed();
            refresh();
            return true;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            Widgets.error(this, ex.getMessage());
            return false;
        }
    }
}

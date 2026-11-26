package gui;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Application entry point for the CloudCluster Scheduler desktop UI. */
public final class Main {
    private Main() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ignored) { }
            MainFrame.configureThemeDefaults();
            new MainFrame().setVisible(true);
        });
    }
}

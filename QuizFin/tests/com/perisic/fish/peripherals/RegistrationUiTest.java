package com.perisic.fish.peripherals;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;

/** Account form validation and resize checks, without touching a real account database. */
public final class RegistrationUiTest {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                RegistrationView view = new RegistrationView("");
                check(!view.feedback.isVisible(), "Empty feedback must be hidden");
                render(view, 560, 860, "registration-default.png");
                render(view, 480, 520, "registration-small.png");
                render(view, 1000, 800, "registration-wide.png");
                check(!view.validateInput(), "Blank username must be rejected");
                view.username.setText("bad name");
                check(!view.validateInput(), "Spaces must not be accepted in usernames");
                view.username.setText("Student_01");
                view.password.setText("short");
                check(!view.validateInput(), "Short passwords must be rejected");
                view.password.setText("sample123");
                view.confirmation.setText("different");
                check(!view.validateInput(), "Mismatched passwords must be rejected");
                check(view.feedback.isVisible(), "Validation feedback must be visible");
                check(view.match.getText().contains("do not match"), "Mismatch guidance must update while typing");
                render(view, 560, 860, "registration-error.png");
                view.confirmation.setText("sample123");
                check("Passwords match".equals(view.match.getText()), "Matching passwords must be confirmed");
                check(view.validateInput(), "Valid matching details must be accepted");
                check(!view.feedback.isVisible(), "Valid retry must clear the error");
                render(view, 560, 860, "registration-matching.png");
                JToggleButton toggle = findToggle(view.password.getParent());
                char mask = view.password.getEchoChar();
                toggle.doClick();
                check(view.password.getEchoChar() == '\0', "Show password must reveal the password");
                view.setBusy(true);
                check(!view.submit.isEnabled() && !view.cancel.isEnabled(), "Actions must be disabled while saving");
                check(!toggle.isEnabled(), "Visibility controls must be disabled while saving");
                check(!view.validateInput(), "A second submission must be blocked while busy");
                render(view, 560, 860, "registration-loading.png");
                view.setBusy(false);
                check(view.submit.isEnabled() && view.cancel.isEnabled(), "Actions must recover after saving");
                view.clearPasswords();
                check(view.password.getPassword().length == 0 && view.confirmation.getPassword().length == 0,
                        "Both password fields must be cleared");
                check(view.password.getEchoChar() == mask && !toggle.isSelected(), "Clearing must restore password masking");
                check(" ".equals(view.match.getText()), "Password match feedback must reset");
                System.out.println("RegistrationUiTest passed: responsive layout, validation, match guidance, password controls and busy-state recovery.");
            } catch (Exception e) { throw new RuntimeException(e); }
        });
    }

    private static void render(RegistrationView view, int width, int height, String name) throws Exception {
        view.setSize(width, height);
        layout(view);
        JScrollPane scroll = (JScrollPane) view.getComponent(0);
        check(!scroll.getHorizontalScrollBar().isVisible(), "Form must fit without horizontal scrolling");
        for (JComponent control : new JComponent[] {view.username, view.password, view.confirmation, view.submit, view.cancel}) {
            Rectangle bounds = SwingUtilities.convertRectangle(control.getParent(), control.getBounds(), scroll.getViewport().getView());
            check(bounds.x >= 0 && bounds.x + bounds.width <= scroll.getViewport().getView().getWidth(), "Controls must fit the content width");
            check(bounds.y >= 0 && bounds.y + bounds.height <= scroll.getViewport().getView().getHeight(), "All controls must be reachable");
            check(control.getWidth() > 0 && control.getHeight() > 0, "Control must have visible bounds");
        }
        checkLabels(view);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        view.printAll(g);
        g.dispose();
        Path output = Path.of("target/ui-preview", name);
        Files.createDirectories(output.getParent());
        ImageIO.write(image, "png", output.toFile());
        if (scroll.getVerticalScrollBar().isVisible()) {
            scroll.getVerticalScrollBar().setValue(scroll.getVerticalScrollBar().getMaximum());
            layout(scroll);
            Rectangle bottom = SwingUtilities.convertRectangle(view.cancel.getParent(), view.cancel.getBounds(), scroll.getViewport());
            check(bottom.y >= 0 && bottom.y + bottom.height <= scroll.getViewport().getHeight(), "Back to sign in must be reachable at the bottom");
            scroll.getVerticalScrollBar().setValue(0);
        }
    }

    private static void layout(Container root) {
        root.invalidate();
        root.doLayout();
        for (Component child : root.getComponents()) if (child instanceof Container c) layout(c);
    }
    private static void checkLabels(Container root) {
        if (!root.isVisible()) return;
        for (Component child : root.getComponents()) {
            if (child instanceof JLabel label && label.getText() != null)
                check(label.getWidth() >= label.getFontMetrics(label.getFont()).stringWidth(label.getText()), "Clipped label: " + label.getText());
            if (child instanceof Container c) checkLabels(c);
        }
    }
    private static JToggleButton findToggle(Container root) {
        for (Component child : root.getComponents()) if (child instanceof JToggleButton toggle) return toggle;
        throw new AssertionError("Password toggle missing");
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}

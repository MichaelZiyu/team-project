package game.controller;

import common.InputBuffer;
import java.awt.Component;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.Locale;
import javax.swing.JPanel;

/** Creates ordered synthetic key and mouse-button events for tests. */
public class TestInputFactory {

    /** Creates a fresh buffer containing one signed key or mouse-button event. */
    public static InputBuffer createInput(String command) {
        return createInput(new String[] {command});
    }

    /**
     * Converts commands in order into a fresh input buffer.
     * A leading + presses a key or button, and a leading - releases it.
     * Key names match KeyEvent VK constants, ignoring case, with esc and ctrl aliases.
     * Mouse names are mouse1/2/3 or mouseleft/mousemiddle/mouseright.
     * Mouse coordinates are (0, 0). Each call uses an undisplayed panel as its event source.
     *
     * @param commands signed names such as +k, -left, +esc and -mouseleft
     * @return a buffer containing all events in the supplied order
     * @throws IllegalArgumentException if the array or an entry is null, or a command is invalid
     */
    public static InputBuffer createInput(String[] commands) {
        if (commands == null) {
            throw new IllegalArgumentException("Commands must not be null");
        }
        InputBuffer input = new InputBuffer();
        Component source = new JPanel();
        for (String command : commands) {
            if (command == null || command.trim().length() < 2) {
                throw new IllegalArgumentException("Expected a command such as +k or -mouse1");
            }
            String normalized = command.trim().toLowerCase(Locale.ROOT);
            char action = normalized.charAt(0);
            if (action != '+' && action != '-') {
                throw new IllegalArgumentException("Command must start with + or -: " + command);
            }
            boolean pressed = action == '+';
            String name = normalized.substring(1).trim();
            long when = System.currentTimeMillis();
            if (name.startsWith("mouse")) {
                int button = mouseButton(name);
                int id = pressed ? MouseEvent.MOUSE_PRESSED : MouseEvent.MOUSE_RELEASED;
                int modifiers = pressed ? MouseEvent.getMaskForButton(button) : 0;
                // InputBuffer exposes its event queue but does not implement MouseListener.
                input.getInput().offer(new MouseEvent(
                        source, id, when, modifiers, 0, 0, 1, false, button));
            } else {
                int code = keyCode(name);
                int id = pressed ? KeyEvent.KEY_PRESSED : KeyEvent.KEY_RELEASED;
                KeyEvent event = new KeyEvent(source, id, when, 0, code, KeyEvent.CHAR_UNDEFINED);
                if (pressed) {
                    input.keyPressed(event);
                } else {
                    input.keyReleased(event);
                }
            }
        }
        return input;
    }

    /** Resolves mouse aliases to AWT button numbers, rejecting unknown names. */
    private static int mouseButton(String name) {
        switch (name) {
            case "mouse1":
            case "mouseleft":
                return MouseEvent.BUTTON1;
            case "mouse2":
            case "mousemiddle":
                return MouseEvent.BUTTON2;
            case "mouse3":
            case "mouseright":
                return MouseEvent.BUTTON3;
            default:
                throw new IllegalArgumentException("Unknown mouse button: " + name);
        }
    }

    /** Resolves VK constant names and esc/ctrl aliases, rejecting undefined keys. */
    private static int keyCode(String name) {
        if (name.equals("esc")) {
            name = "escape";
        } else if (name.equals("ctrl")) {
            name = "control";
        }
        try {
            int code = KeyEvent.class.getField("VK_" + name.toUpperCase(Locale.ROOT)).getInt(null);
            if (code == KeyEvent.VK_UNDEFINED) {
                throw new IllegalArgumentException("Undefined key is not supported");
            }
            return code;
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Unknown key: " + name, e);
        }
    }
}

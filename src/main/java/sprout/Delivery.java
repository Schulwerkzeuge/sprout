package sprout;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Eine vorgemerkte Zustellung: welche Figur ({@link #receiver}) welchen Auftrag ({@link #message}) bekommt.
 * Je nach Auftrag ist der Tastenname, das getippte Zeichen oder der Klickort belegt.
 *
 * <p>Hier stehen auch die Regeln, wer eine Eingabe bekommt ({@link #collect}). Ausgeführt wird eine
 * Zustellung von {@code World.deliver}, damit die Aufruffolge im Debugger kurz und lesbar bleibt.</p>
 */
final class Delivery {

    /** Welchen Auftrag eine Figur bekommt. */
    enum Message { UPDATE, CLICK, KEY, FIELD_CLICK, FIELD_KEY, FIELD_TYPED }

    final Message message;
    final Shape receiver;
    String key;
    char character;
    double clickX;
    double clickY;

    private Delivery(Message message, Shape receiver) {
        this.message = message;
        this.receiver = receiver;
    }

    static Delivery update(Shape receiver) {
        return new Delivery(Message.UPDATE, receiver);
    }

    private static Delivery click(Shape receiver) {
        return new Delivery(Message.CLICK, receiver);
    }

    private static Delivery key(Message message, Shape receiver, String key) {
        Delivery delivery = new Delivery(message, receiver);
        delivery.key = key;
        return delivery;
    }

    private static Delivery typed(TextField receiver, char character) {
        Delivery delivery = new Delivery(Message.FIELD_TYPED, receiver);
        delivery.character = character;
        return delivery;
    }

    private static Delivery fieldClick(TextField receiver, double x, double y) {
        Delivery delivery = new Delivery(Message.FIELD_CLICK, receiver);
        delivery.clickX = x;
        delivery.clickY = y;
        return delivery;
    }

    // ------------------------------------------------------------------ Wer bekommt was?

    /** Legt für jede Eingabe fest, wer sie bekommt, und hängt die Zustellungen an. Unter World.LOCK aufrufen. */
    static void collect(World world, List<Input> inputs, List<Delivery> deliveries) {
        for (Input input : inputs) {
            if (input instanceof Input.Click click) {
                forClick(world, click.x(), click.y(), deliveries);
            } else if (input instanceof Input.Key key) {
                forKey(world, key.name(), deliveries);
            } else if (input instanceof Input.Typed typed) {
                forTyped(world, typed.character(), deliveries);
            }
        }
    }

    /**
     * Ein Klick geht an die innerste Figur unter der Maus, die onClick() überschreibt, sonst an ihre Gruppe
     * usw. So bekommt ein Knopf in einer Gruppe seinen Klick, und eine Ampel aus einfachen Kreisen den ihren.
     * Ein Klick auf ein Textfeld gibt ihm die Tastatur, ein Klick daneben nimmt sie ihm wieder.
     */
    private static void forClick(World world, double x, double y, List<Delivery> deliveries) {
        Shape hit = world.innermostAt(x, y);
        TextField field = null;
        for (Shape shape = hit; shape != null; shape = shape.parent()) {
            if (shape instanceof TextField textField) {
                field = textField;
                break;
            }
        }
        if (field != world.focusRaw()) {
            world.setFocus(field);
        }
        if (field != null) {
            deliveries.add(fieldClick(field, x, y));
        }
        for (Shape shape = hit; shape != null; shape = shape.parent()) {
            if (shape instanceof Button button && !button.isEnabled()) {
                return; // ausgeschalteter Knopf: kein Klick, auch nicht für die Gruppe
            }
            if (overridesOnClick(shape.getClass())) {
                if (!shape.isConstructing()) {
                    deliveries.add(click(shape));
                }
                return;
            }
        }
    }

    /** Tasten gehen an das Textfeld mit der Tastatur, sonst an alle Figuren. */
    private static void forKey(World world, String name, List<Delivery> deliveries) {
        TextField focus = world.focusRaw();
        if (focus != null && focus.getWorldRaw() == world && focus.isVisibleRaw()) {
            deliveries.add(key(Message.FIELD_KEY, focus, name));
            deliveries.add(key(Message.KEY, focus, name));
            return;
        }
        for (Shape shape : world.allShapes()) {
            if (!shape.isConstructing()) {
                deliveries.add(key(Message.KEY, shape, name));
            }
        }
    }

    /** Getippte Zeichen bekommt nur das Textfeld mit der Tastatur. */
    private static void forTyped(World world, char character, List<Delivery> deliveries) {
        TextField focus = world.focusRaw();
        if (focus != null && focus.getWorldRaw() == world) {
            deliveries.add(typed(focus, character));
        }
    }

    /** Für jede Klasse nur einmal nachsehen, ob sie onClick() überschreibt. */
    private static final Map<Class<?>, Boolean> OVERRIDES_ON_CLICK = new ConcurrentHashMap<>();

    private static boolean overridesOnClick(Class<?> shapeClass) {
        return OVERRIDES_ON_CLICK.computeIfAbsent(shapeClass, Delivery::declaresOnClick);
    }

    /** onClick ist in Shape protected; eine Unterklasse darf es public oder protected überschreiben. */
    private static boolean declaresOnClick(Class<?> shapeClass) {
        for (Class<?> type = shapeClass; type != null && type != Shape.class; type = type.getSuperclass()) {
            try {
                type.getDeclaredMethod("onClick");
                return true;
            } catch (NoSuchMethodException e) {
                // weiter in der Oberklasse suchen
            }
        }
        return false;
    }
}

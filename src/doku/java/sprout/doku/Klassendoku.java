package sprout.doku;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;

import jdk.javadoc.doclet.Doclet;
import jdk.javadoc.doclet.DocletEnvironment;
import jdk.javadoc.doclet.Reporter;

/**
 * Erzeugt aus den Javadoc-Kommentaren eine Klassendokumentation für Lernende, aufgebaut wie die
 * Dokumentation der Abiturklassen: je Klasse Beschreibung, Konstruktoren, Aufträge und Anfragen.
 *
 * <p>Anders als die übliche Javadoc stehen die gemeinsamen Methoden aller Figuren einmal vollständig bei
 * Shape, und Technisches aus java.lang.Object fehlt. Ergebnis ist eine einzige HTML-Datei, die sich im
 * Browser lesen und ausdrucken lässt. Aufruf über {@code ./gradlew klassendoku}.</p>
 */
public final class Klassendoku implements Doclet {

    /** Reihenfolge der Klassen im Dokument: erst die Grundlagen, dann Figuren, dann Bedienelemente und Eingabe. */
    private static final List<String> ORDER = List.of("World", "Shape", "Circle", "Rectangle", "Triangle", "Line",
        "Text", "Picture", "Pen", "Group", "Button", "TextField", "TextArea", "Keyboard", "Mouse");

    private Path target;
    private Elements elements;

    @Override
    public void init(Locale locale, Reporter reporter) {
    }

    @Override
    public String getName() {
        return "Klassendoku";
    }

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latest();
    }

    @Override
    public Set<? extends Option> getSupportedOptions() {
        // -d ist der Zielordner; die übrigen gibt Gradle immer mit, sie werden nicht gebraucht
        return Set.of(
            option("-d", 1, arguments -> target = Path.of(arguments.get(0))),
            option("-doctitle", 1, arguments -> { }),
            option("-windowtitle", 1, arguments -> { }),
            option("-notimestamp", 0, arguments -> { }));
    }

    private static Option option(String name, int argumentCount, java.util.function.Consumer<List<String>> action) {
        return new Option() {
            @Override
            public int getArgumentCount() {
                return argumentCount;
            }

            @Override
            public String getDescription() {
                return name;
            }

            @Override
            public Kind getKind() {
                return Kind.STANDARD;
            }

            @Override
            public List<String> getNames() {
                return List.of(name);
            }

            @Override
            public String getParameters() {
                return argumentCount == 0 ? "" : "Wert";
            }

            @Override
            public boolean process(String option, List<String> arguments) {
                action.accept(arguments);
                return true;
            }
        };
    }

    @Override
    public boolean run(DocletEnvironment environment) {
        elements = environment.getElementUtils();
        StringBuilder html = new StringBuilder();
        html.append(head());
        html.append(introduction());
        html.append("<h2 id=\"stufe12\">Teil 1: Figuren, Welt und Eingabe (Paket sprout)</h2>\n");
        html.append(classes(environment, "sprout", true));
        html.append("<h2 id=\"viz\" class=\"neu\">Teil 2: Ansichten für Datenstrukturen (Paket sprout.viz, Q-Phase)</h2>\n");
        html.append("<p>Die Ansichten lesen eine Datenstruktur, ohne sie zu verändern. Im Quelltext der Lernenden "
            + "steht dafür keine Zeile Sprout; eine Ansicht wird in einer Vorführklasse oder in BlueJ erzeugt.</p>\n");
        html.append(classes(environment, "sprout.viz", false));
        html.append("</main></body></html>\n");
        try {
            Path dir = target == null ? Path.of(".") : target;
            Files.createDirectories(dir);
            try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(dir.resolve("Sprout-Klassen.html"),
                StandardCharsets.UTF_8))) {
                out.print(html);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Die Klassendokumentation konnte nicht geschrieben werden.", e);
        }
        return true;
    }

    // ------------------------------------------------------------------
    // Aufbau des Dokuments

    private String classes(DocletEnvironment environment, String packageName, boolean withContents) {
        List<TypeElement> types = new ArrayList<>();
        for (Element e : environment.getIncludedElements()) {
            if (e instanceof TypeElement type && type.getModifiers().contains(Modifier.PUBLIC)
                && elements.getPackageOf(type).getQualifiedName().contentEquals(packageName)) {
                types.add(type);
            }
        }
        types.sort(Comparator.comparingInt((TypeElement t) -> rank(t)).thenComparing(t -> t.getSimpleName().toString()));
        StringBuilder html = new StringBuilder();
        if (withContents) {
            html.append("<nav class=\"inhalt\"><strong>Klassen:</strong> ");
            for (TypeElement type : types) {
                html.append("<a href=\"#").append(type.getSimpleName()).append("\">").append(type.getSimpleName()).append("</a> ");
            }
            html.append("</nav>\n");
        }
        for (TypeElement type : types) {
            html.append(oneClass(type));
        }
        return html.toString();
    }

    private static int rank(TypeElement type) {
        int index = ORDER.indexOf(type.getSimpleName().toString());
        return index < 0 ? ORDER.size() : index;
    }

    private String oneClass(TypeElement type) {
        String name = type.getSimpleName().toString();
        StringBuilder html = new StringBuilder("<section class=\"klasse\" id=\"" + name + "\">\n");
        String superName = superclassName(type);
        html.append("<h3>").append(type.getModifiers().contains(Modifier.ABSTRACT) ? "Abstrakte Klasse " : "Klasse ")
            .append(name).append("</h3>\n");
        if (superName != null) {
            html.append("<p class=\"erbt\">erbt von <a href=\"#").append(superName).append("\">").append(superName)
                .append("</a>").append(inheritedHint(superName)).append("</p>\n");
        }
        html.append(text(comment(type)));

        List<ExecutableElement> constructors = new ArrayList<>();
        List<ExecutableElement> commands = new ArrayList<>();
        List<ExecutableElement> queries = new ArrayList<>();
        List<ExecutableElement> toOverride = new ArrayList<>();
        for (Element member : type.getEnclosedElements()) {
            if (!(member instanceof ExecutableElement method) || comment(method).isBlank()) {
                continue;
            }
            Set<Modifier> modifiers = method.getModifiers();
            boolean visible = modifiers.contains(Modifier.PUBLIC) || modifiers.contains(Modifier.PROTECTED);
            boolean internal = comment(method).trim().startsWith("Intern");
            if (!visible || internal || method.getSimpleName().contentEquals("toString")) {
                continue;
            }
            if (method.getKind() == ElementKind.CONSTRUCTOR) {
                if (modifiers.contains(Modifier.PUBLIC)) {
                    constructors.add(method);
                }
            } else if (modifiers.contains(Modifier.PROTECTED)) {
                toOverride.add(method);
            } else if (method.getReturnType().getKind() == TypeKind.VOID) {
                commands.add(method);
            } else {
                queries.add(method);
            }
        }
        html.append(group("Konstruktoren", constructors));
        html.append(group("Aufträge", commands));
        html.append(group("Anfragen", queries));
        html.append(group("Zum Überschreiben in eigenen Klassen", toOverride));
        return html.append("</section>\n").toString();
    }

    private String inheritedHint(String superName) {
        if (superName.equals("Shape")) {
            return " und hat deshalb auch alle Methoden der Figuren (moveBy, setColor, touches …)";
        }
        if (superName.equals("Group")) {
            return " und hat deshalb auch alle Methoden der Gruppen und der Figuren";
        }
        return "";
    }

    private String superclassName(TypeElement type) {
        TypeMirror superclass = type.getSuperclass();
        if (superclass.getKind() != TypeKind.DECLARED) {
            return null;
        }
        TypeElement parent = (TypeElement) ((DeclaredType) superclass).asElement();
        String qualified = parent.getQualifiedName().toString();
        return qualified.startsWith("sprout.") && parent.getModifiers().contains(Modifier.PUBLIC)
            ? parent.getSimpleName().toString() : null;
    }

    private String group(String heading, List<ExecutableElement> methods) {
        if (methods.isEmpty()) {
            return "";
        }
        StringBuilder html = new StringBuilder("<h4>").append(heading).append("</h4>\n<dl>\n");
        for (ExecutableElement method : methods) {
            html.append("<dt><code>").append(signature(method)).append("</code></dt>\n<dd>")
                .append(text(comment(method))).append("</dd>\n");
        }
        return html.append("</dl>\n").toString();
    }

    private String signature(ExecutableElement method) {
        StringBuilder text = new StringBuilder();
        if (method.getModifiers().contains(Modifier.STATIC)) {
            text.append("static ");
        }
        if (method.getKind() == ElementKind.CONSTRUCTOR) {
            text.append(method.getEnclosingElement().getSimpleName());
        } else {
            text.append(simpleType(method.getReturnType())).append(' ').append(method.getSimpleName());
        }
        text.append('(');
        List<? extends VariableElement> parameters = method.getParameters();
        for (int i = 0; i < parameters.size(); i++) {
            VariableElement parameter = parameters.get(i);
            text.append(i > 0 ? ", " : "").append(simpleType(parameter.asType())).append(' ').append(parameter.getSimpleName());
        }
        return escape(text.append(')').toString());
    }

    /** Typnamen ohne Paket: String statt java.lang.String, Shape statt sprout.Shape. */
    private static String simpleType(TypeMirror type) {
        return type.toString().replaceAll("\\b[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)*\\.(?=[A-Z])", "");
    }

    private String comment(Element element) {
        String raw = elements.getDocComment(element);
        return raw == null ? "" : raw;
    }

    // ------------------------------------------------------------------
    // Kommentartext in HTML

    private static final Pattern INLINE = Pattern.compile("\\{@(code|link|linkplain)\\s+([^}]*)\\}");

    /** Javadoc-Text ohne Block-Tags (@param …); {@code x} wird zu Code, {@link X} zum Namen. */
    private static String text(String raw) {
        String body = raw.split("\\n\\s*@(param|return|throws|see|since|author)\\b")[0].trim();
        if (body.isEmpty()) {
            return "";
        }
        Matcher matcher = INLINE.matcher(body);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String content = matcher.group(2).trim();
            if (!matcher.group(1).equals("code")) {
                content = content.replaceAll("^[\\w.]*#", "").replaceAll("\\(.*\\)$", "()").replaceAll("^sprout\\.(viz\\.)?", "");
            }
            matcher.appendReplacement(result, Matcher.quoteReplacement("<code>" + escape(content) + "</code>"));
        }
        matcher.appendTail(result);
        String html = result.toString();
        return html.startsWith("<p>") ? html + "\n" : "<p>" + html + "</p>\n";
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    // ------------------------------------------------------------------
    // Rahmen

    private static String head() {
        return """
            <!DOCTYPE html>
            <html lang="de"><head><meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>Sprout – Dokumentation der Klassen</title>
            <style>
              body { font-family: system-ui, "Segoe UI", sans-serif; line-height: 1.45; color: #1d2733; margin: 0; background: #fff; }
              main { max-width: 52rem; margin: 0 auto; padding: 1.5rem 1rem 4rem; }
              h1 { font-size: 1.9rem; margin: 0 0 .2rem; }
              h2 { font-size: 1.35rem; margin-top: 2.5rem; border-bottom: 2px solid #1565c0; padding-bottom: .2rem; }
              h3 { font-size: 1.2rem; margin: 0 0 .3rem; color: #0d47a1; }
              h4 { font-size: .95rem; margin: 1rem 0 .3rem; text-transform: uppercase; letter-spacing: .04em; color: #546e7a; }
              .klasse { border-top: 1px solid #cfd8dc; padding-top: 1.2rem; margin-top: 1.6rem; }
              .erbt { margin: 0 0 .5rem; color: #546e7a; font-size: .95rem; }
              dl { margin: 0; }
              dt { margin-top: .6rem; }
              dt code { font-weight: 600; background: #e3f2fd; padding: .1rem .35rem; border-radius: 3px; }
              dd { margin: .2rem 0 0 1.2rem; }
              dd p { margin: 0 0 .3rem; }
              code { font-family: "Cascadia Mono", Consolas, "DejaVu Sans Mono", monospace; font-size: .92em; }
              .inhalt { background: #f5f7f9; padding: .6rem .8rem; border-radius: 4px; }
              .inhalt a { margin-right: .5rem; white-space: nowrap; }
              .regeln { background: #fff8e1; border-left: 4px solid #ffb300; padding: .6rem 1rem; }
              .regeln li { margin: .2rem 0; }
              a { color: #1565c0; }
              @media print {
                body { font-size: 10.5pt; }
                main { max-width: none; padding: 0; }
                .inhalt { display: none; }
                .klasse { break-inside: avoid-page; }
                h2.neu { break-before: page; }
                a { color: inherit; text-decoration: none; }
              }
            </style></head><body><main>
            """;
    }

    private static String introduction() {
        return """
            <h1>Sprout – Dokumentation der Klassen</h1>
            <p>Diese Übersicht ist wie die Dokumentation der Abiturklassen aufgebaut: <strong>Aufträge</strong> verändern etwas
            und liefern nichts zurück, <strong>Anfragen</strong> liefern einen Wert. Im Programm steht vor jeder Klasse
            <code>import sprout.*;</code>, in der Direkteingabe von BlueJ ebenfalls.</p>
            <div class="regeln"><ul>
            <li>Koordinaten in Pixeln, der Ursprung (0|0) liegt <strong>oben links</strong>, y zeigt <strong>nach unten</strong>.</li>
            <li>Figuren werden über ihren <strong>Mittelpunkt</strong> positioniert.</li>
            <li>Farben als englischer Name (<code>"red"</code>, <code>"darkgreen"</code>) oder Hexwert (<code>"#FF8800"</code>).</li>
            <li>Winkel in Grad: 0 rechts, 90 unten, 180 links, 270 oben.</li>
            <li>Die erste Figur öffnet die Welt von selbst (800 × 600 Pixel).</li>
            </ul></div>
            """;
    }
}

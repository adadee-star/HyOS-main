package com.adam;

//────────────import statments────────────────────────────────────────────────────────────
import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebHistory;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.URLEncoder;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Collections;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

public class HyOS extends Application {

    private static final String TRANSLATION_PROPERTY = "hyos.translation";
    private static final String STORE_APP_PROPERTY = "hyos.storeApp";
    private static final String STORE_STATUS_PROPERTY = "hyos.storeStatus";
    private static final String DESKTOP_ICON_PROPERTY = "hyos.desktopIcon";
    private static final String DESKTOP_ICON_OPTIONS_PROPERTY = "hyos.desktopIconOptions";
    private static final String LAUNCHER_NAME_PROPERTY = "hyos.launcherName";
    private static final String TERMINAL_PROPERTY = "hyos.terminal";
    private static final String TERMINAL_BANNER_PROPERTY = "hyos.terminalBanner";
    private static final String SAVED_FILENAME_PROPERTY = "hyos.savedFilename";
    private static final Object BASE_FONT_SIZE_PROPERTY = new Object();
    private static final Pattern FONT_SIZE_PATTERN = Pattern.compile("-fx-font-size\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)");
    private static final Pattern FONT_SIZE_DECLARATION_PATTERN = Pattern.compile("-fx-font-size\\s*:\\s*[0-9]+(?:\\.[0-9]+)?(?:px)?\\s*;?");

    private Pane desktop;
    private StackPane root;
    private HBox dock;
    private HBox dockItems;
    private ScrollPane dockScroll;
    private VBox loginScreen;
    private Label loginTitle;
    private PasswordField loginPassword;
    private Button loginButton;
    private Button systemClock;
    private ZoneId clockTimeZone = ZoneId.systemDefault();
    private javafx.animation.Timeline clockTimeline;
    private javafx.animation.Timeline focusTimeline;
    private Label dateTimeDetails;
    private Label focusTimerDisplay;
    private long focusSecondsRemaining;

    private boolean isRoot = false;
    private String currentUser = "admin";
    private String osName = "hyOS Apex v10.2";
    private final ObservableList<String> virtualDisk = FXCollections.observableArrayList(
            "kernel.sys", "config.cfg", "media_cache.tmp", "readme.txt");

    private final Set<String> installedApps = new HashSet<>();
    private final Set<String> desktopIconApps = new HashSet<>(List.of("Terminal", "Browser", "Files"));
    private final List<HyWindow> appWindows = new ArrayList<>();
    private String loginPasswordValue = "admin";

    private static final List<String> BUILT_IN_DESKTOP_APPS = List.of(
            "Terminal", "Browser", "Files", "Media", "Paint", "Store");
    private static final List<String> STORE_APP_IDS = List.of(
            "Snake", "Notepad", "hyStat", "Themes", "Password");

    public enum Language {
        ENGLISH("English"),
        SPANISH("Español"),
        FRENCH("Francais"),
        GERMAN("Deutsch");

        public final String label;

        Language(String label) {
            this.label = label;
        }
    }

    private Language currentLanguage = Language.ENGLISH;
    private double textScale = 1.0;
    private boolean highContrast = false;
    private boolean reducedMotion = false;
    private boolean performanceMode = false;

    private final Map<Language, Map<String, String>> translations = createTranslations();

    // Stores actual text content for .txt files saved by the user
    private final java.util.Map<String, String> virtualDiskContents = new java.util.HashMap<>();

    // ── Theme state ─────────────────────────────────────────────────────────────
    public enum Theme {
        DARK("Dark", "#0f172a", "#1e293b", "#334155", "#38bdf8", "#94a3b8"),
        LIGHT("Light", "#e2e8f0", "#f8fafc", "#cbd5e1", "#0284c7", "#1e293b"),
        DRACULA("Dracula", "#282a36", "#44475a", "#6272a4", "#bd93f9", "#f8f8f2"),
        SOLARIZED("Solar", "#002b36", "#073642", "#586e75", "#2aa198", "#839496");

        public final String label, bg, surface, border, accent, text;

        Theme(String label, String bg, String surface, String border, String accent, String text) {
            this.label = label;
            this.bg = bg;
            this.surface = surface;
            this.border = border;
            this.accent = accent;
            this.text = text;
        }
    }

    private Theme currentTheme = Theme.DARK;

    private Map<Language, Map<String, String>> createTranslations() {
        Map<Language, Map<String, String>> result = new HashMap<>();

        Map<String, String> en = new HashMap<>();
        en.put("Start", "Start");
        en.put("Terminal", "Terminal");
        en.put("Browser", "Browser");
        en.put("Files", "Files");
        en.put("Media", "Media");
        en.put("Paint", "Paint");
        en.put("Store", "Store");
        en.put("Lock Screen", "Lock Screen");
        en.put("Shutdown", "Shutdown");
        en.put("Settings", "Settings");
        en.put("hyOS Settings", "hyOS Settings");
        en.put("Settings help", "Install apps from the Store. Use Lock Screen or Shutdown from Start.");
        en.put("Desktop icons", "Desktop icons");
        en.put("Desktop icons help", "Choose which apps appear on the desktop.");
        en.put("Accessibility", "Accessibility");
        en.put("Performance", "Performance");
        en.put("Performance help", "Reduce visual effects by disabling window shadows for smoother performance.");
        en.put("Performance mode", "Performance mode");
        en.put("Text size", "Text size");
        en.put("High contrast", "High contrast");
        en.put("Reduce motion", "Reduce motion");
        en.put("Language", "Language");
        en.put("LOG IN", "LOG IN");
        en.put("Password", "Password (admin)");

        Map<String, String> es = new HashMap<>();
        es.put("Start", "Inicio");
        es.put("Terminal", "Terminal");
        es.put("Browser", "Navegador");
        es.put("Files", "Archivos");
        es.put("Media", "Multimedia");
        es.put("Paint", "Pintura");
        es.put("Store", "Tienda");
        es.put("Lock Screen", "Bloquear pantalla");
        es.put("Shutdown", "Apagar");
        es.put("Settings", "Configuracion");
        es.put("hyOS Settings", "Configuracion de hyOS");
        es.put("Settings help", "Instala aplicaciones desde la Tienda. Usa Bloquear pantalla o Apagar desde Inicio.");
        es.put("Desktop icons", "Iconos del escritorio");
        es.put("Desktop icons help", "Elige qué aplicaciones aparecen en el escritorio.");
        es.put("Accessibility", "Accesibilidad");
        es.put("Performance", "Rendimiento");
        es.put("Performance help", "Reduce los efectos visuales desactivando las sombras de las ventanas para mejorar el rendimiento.");
        es.put("Performance mode", "Modo de rendimiento");
        es.put("Text size", "Tamano del texto");
        es.put("High contrast", "Alto contraste");
        es.put("Reduce motion", "Reducir movimiento");
        es.put("Language", "Idioma");
        es.put("LOG IN", "INICIAR SESION");
        es.put("Password", "Contraseña (admin)");

        Map<String, String> fr = new HashMap<>();
        fr.put("Start", "Demarrer");
        fr.put("Terminal", "Terminal");
        fr.put("Browser", "Navigateur");
        fr.put("Files", "Fichiers");
        fr.put("Media", "Multimedia");
        fr.put("Paint", "Dessiner");
        fr.put("Store", "Magasin");
        fr.put("Lock Screen", "Verrouiller");
        fr.put("Shutdown", "Eteindre");
        fr.put("Settings", "Parametres");
        fr.put("hyOS Settings", "Parametres hyOS");
        fr.put("Settings help", "Installez des applications depuis le Magasin. Utilisez Verrouiller ou Eteindre depuis Demarrer.");
        fr.put("Desktop icons", "Icônes du bureau");
        fr.put("Desktop icons help", "Choisissez les applications affichées sur le bureau.");
        fr.put("Accessibility", "Accessibilite");
        fr.put("Performance", "Performances");
        fr.put("Performance help", "Réduisez les effets visuels en désactivant les ombres des fenêtres pour améliorer les performances.");
        fr.put("Performance mode", "Mode performances");
        fr.put("Text size", "Taille du texte");
        fr.put("High contrast", "Contraste eleve");
        fr.put("Reduce motion", "Reduire les animations");
        fr.put("Language", "Langue");
        fr.put("LOG IN", "CONNEXION");
        fr.put("Password", "Mot de passe (admin)");

        Map<String, String> de = new HashMap<>();
        de.put("Start", "Start");
        de.put("Terminal", "Terminal");
        de.put("Browser", "Browser");
        de.put("Files", "Dateien");
        de.put("Media", "Medien");
        de.put("Paint", "Malprogramm");
        de.put("Store", "Store");
        de.put("Lock Screen", "Bildschirm sperren");
        de.put("Shutdown", "Herunterfahren");
        de.put("Settings", "Einstellungen");
        de.put("hyOS Settings", "hyOS-Einstellungen");
        de.put("Settings help", "Installiere Apps im Store. Verwende Bildschirm sperren oder Herunterfahren im Startmenü.");
        de.put("Desktop icons", "Desktop-Symbole");
        de.put("Desktop icons help", "Wähle die Apps aus, die auf dem Desktop angezeigt werden.");
        de.put("Accessibility", "Barrierefreiheit");
        de.put("Performance", "Leistung");
        de.put("Performance help", "Reduziere visuelle Effekte durch deaktivierte Fensterschatten für eine bessere Leistung.");
        de.put("Performance mode", "Leistungsmodus");
        de.put("Text size", "Textgröße");
        de.put("High contrast", "Hoher Kontrast");
        de.put("Reduce motion", "Bewegung reduzieren");
        de.put("Language", "Sprache");
        de.put("LOG IN", "ANMELDEN");
        de.put("Password", "Passwort (admin)");

        addTranslation(en, es, fr, de, "Software Store", "Software Store", "Tienda de software", "Magasin de logiciels", "Software-Store");
        addTranslation(en, es, fr, de, "Install", "Install", "Instalar", "Installer", "Installieren");
        addTranslation(en, es, fr, de, "Snake app", "Snake", "Snake", "Snake", "Snake");
        addTranslation(en, es, fr, de, "Notepad app", "Notepad", "Bloc de notas", "Bloc-notes", "Editor");
        addTranslation(en, es, fr, de, "System Monitor app", "System Monitor", "Monitor del sistema", "Moniteur système", "Systemmonitor");
        addTranslation(en, es, fr, de, "Themes app", "Themes", "Temas", "Thèmes", "Designs");
        addTranslation(en, es, fr, de, "Change Password app", "Change Password", "Cambiar contraseña",
                "Changer le mot de passe", "Passwort ändern");
        addTranslation(en, es, fr, de, "Current password", "Current password", "Contraseña actual",
                "Mot de passe actuel", "Aktuelles Passwort");
        addTranslation(en, es, fr, de, "New password", "New password", "Nueva contraseña",
                "Nouveau mot de passe", "Neues Passwort");
        addTranslation(en, es, fr, de, "Confirm new password", "Confirm new password", "Confirmar contraseña nueva",
                "Confirmer le nouveau mot de passe", "Neues Passwort bestätigen");
        addTranslation(en, es, fr, de, "Change password", "Change password", "Cambiar contraseña",
                "Changer le mot de passe", "Passwort ändern");
        addTranslation(en, es, fr, de, "Password changed.", "Password changed.", "Contraseña cambiada.",
                "Mot de passe modifié.", "Passwort geändert.");
        addTranslation(en, es, fr, de, "Current password is incorrect.", "Current password is incorrect.",
                "La contraseña actual es incorrecta.", "Le mot de passe actuel est incorrect.",
                "Das aktuelle Passwort ist falsch.");
        addTranslation(en, es, fr, de, "Passwords do not match.", "Passwords do not match.",
                "Las contraseñas no coinciden.", "Les mots de passe ne correspondent pas.",
                "Die Passwörter stimmen nicht überein.");
        addTranslation(en, es, fr, de, "Enter a new password.", "Enter a new password.", "Introduce una contraseña nueva.",
                "Saisissez un nouveau mot de passe.", "Gib ein neues Passwort ein.");
        addTranslation(en, es, fr, de, "Installed", "Installed", "Instalado", "Installé", "Installiert");
        addTranslation(en, es, fr, de, "All apps installed. No more items to add.", "All apps installed. No more items to add.",
                "Todas las aplicaciones están instaladas. No hay más elementos.", "Toutes les applications sont installées. Aucun autre élément à ajouter.",
                "Alle Apps installiert. Es gibt keine weiteren Elemente.");
        addTranslation(en, es, fr, de, "apps installed", "apps installed", "aplicaciones instaladas", "applications installées", "Apps installiert");
        addTranslation(en, es, fr, de, "of", "of", "de", "sur", "von");
        addTranslation(en, es, fr, de, "Type 'help' for available commands.", "Type 'help' for available commands.",
                "Escribe 'help' para ver los comandos disponibles.", "Tapez 'help' pour afficher les commandes disponibles.",
                "Gib 'help' ein, um verfügbare Befehle anzuzeigen.");
        addTranslation(en, es, fr, de, "Commands: help, ls, pwd, whoami, date, apps, open [app], clear, sudo su, neofetch",
                "Commands: help, ls, pwd, whoami, date, apps, open [app], clear, sudo su, neofetch",
                "Comandos: help, ls, pwd, whoami, date, apps, open [app], clear, sudo su, neofetch",
                "Commandes : help, ls, pwd, whoami, date, apps, open [app], clear, sudo su, neofetch",
                "Befehle: help, ls, pwd, whoami, date, apps, open [app], clear, sudo su, neofetch");
        addTranslation(en, es, fr, de, "App not found or not installed: ", "App not found or not installed: ",
                "Aplicacion no encontrada o no instalada: ", "Application introuvable ou non installée : ",
                "App nicht gefunden oder nicht installiert: ");
        addTranslation(en, es, fr, de, "SUPERUSER PRIVILEGES ENABLED.", "SUPERUSER PRIVILEGES ENABLED.",
                "PRIVILEGIOS DE SUPERUSUARIO ACTIVADOS.", "PRIVILÈGES SUPERUTILISATEUR ACTIVÉS.", "SUPERUSER-RECHTE AKTIVIERT.");
        addTranslation(en, es, fr, de, "Access Denied: You must be root. Type 'sudo su'.", "Access Denied: You must be root. Type 'sudo su'.",
                "Acceso denegado: debes ser root. Escribe 'sudo su'.", "Accès refusé : vous devez être root. Tapez 'sudo su'.",
                "Zugriff verweigert: Du musst root sein. Gib 'sudo su' ein.");
        addTranslation(en, es, fr, de, "sh: unknown command: ", "sh: unknown command: ", "sh: comando desconocido: ",
                "sh : commande inconnue : ", "sh: unbekannter Befehl: ");
        addTranslation(en, es, fr, de, "Size:", "Size:", "Tamaño:", "Taille :", "Größe:");
        addTranslation(en, es, fr, de, "Paint Eraser", "⬜ Eraser", "⬜ Borrador", "⬜ Gomme", "⬜ Radierer");
        addTranslation(en, es, fr, de, "Paint Clear", "🗑 Clear", "🗑 Limpiar", "🗑 Effacer", "🗑 Leeren");
        addTranslation(en, es, fr, de, "Theme Picker", "Theme Picker", "Selector de temas", "Sélecteur de thème", "Designauswahl");
        addTranslation(en, es, fr, de, "Web Browser", "Web Browser", "Navegador web", "Navigateur web", "Webbrowser");
        addTranslation(en, es, fr, de, "Notepad", "Notepad", "Bloc de notas", "Bloc-notes", "Editor");
        addTranslation(en, es, fr, de, "Start typing...", "Start typing...", "Empieza a escribir...", "Commencez à écrire...", "Hier schreiben...");
        addTranslation(en, es, fr, de, "Save Button", "💾 Save", "💾 Guardar", "💾 Enregistrer", "💾 Speichern");
        addTranslation(en, es, fr, de, "Saved as ", "Saved as ", "Guardado como ", "Enregistré sous ", "Gespeichert als ");
        addTranslation(en, es, fr, de, "Theme title", "🎨  Choose a Theme", "🎨  Elige un tema", "🎨  Choisissez un thème", "🎨  Design auswählen");
        addTranslation(en, es, fr, de, "Apply Theme", "Apply Theme", "Aplicar tema", "Appliquer le thème", "Design anwenden");
        addTranslation(en, es, fr, de, "Dark Theme", "Dark", "Oscuro", "Sombre", "Dunkel");
        addTranslation(en, es, fr, de, "Light Theme", "Light", "Claro", "Clair", "Hell");
        addTranslation(en, es, fr, de, "Dracula Theme", "Dracula", "Dracula", "Dracula", "Dracula");
        addTranslation(en, es, fr, de, "Solar Theme", "Solar", "Solar", "Solaire", "Solar");
        addTranslation(en, es, fr, de, "Double-click a file to open it", "Double-click a file to open it", "Haz doble clic en un archivo para abrirlo",
                "Double-cliquez sur un fichier pour l'ouvrir", "Datei zum Öffnen doppelklicken");
        addTranslation(en, es, fr, de, "Opened: ", "Opened: ", "Abierto: ", "Ouvert : ", "Geöffnet: ");
        addTranslation(en, es, fr, de, "System file  •  Read-only", "System file  •  Read-only", "Archivo del sistema  •  Solo lectura",
                "Fichier système  •  Lecture seule", "Systemdatei  •  Schreibgeschützt");
        addTranslation(en, es, fr, de, "Configuration  •  Text", "Configuration  •  Text", "Configuración  •  Texto",
                "Configuration  •  Texte", "Konfiguration  •  Text");
        addTranslation(en, es, fr, de, "Temporary file  •  Cache", "Temporary file  •  Cache", "Archivo temporal  •  Caché",
                "Fichier temporaire  •  Cache", "Temporäre Datei  •  Cache");
        addTranslation(en, es, fr, de, "Plain text  •  Editable", "Plain text  •  Editable", "Texto sin formato  •  Editable",
                "Texte brut  •  Modifiable", "Klartext  •  Bearbeitbar");
        addTranslation(en, es, fr, de, "File", "File", "Archivo", "Fichier", "Datei");
        addTranslation(en, es, fr, de, "Cannot preview this file type.", "Cannot preview this file type.", "No se puede previsualizar este tipo de archivo.",
                "Impossible de prévisualiser ce type de fichier.", "Dieser Dateityp kann nicht angezeigt werden.");
        addTranslation(en, es, fr, de, "Score: ", "Score: ", "Puntuación: ", "Score : ", "Punktzahl: ");
        addTranslation(en, es, fr, de, "Snake win", "🎉 YOU WIN!", "🎉 ¡GANASTE!", "🎉 VOUS AVEZ GAGNÉ !", "🎉 DU GEWINNST!");
        addTranslation(en, es, fr, de, "Snake game over", "💀 GAME OVER", "💀 FIN DEL JUEGO", "💀 FIN DE PARTIE", "💀 SPIEL VORBEI");
        addTranslation(en, es, fr, de, "Snake high scores", "── High Scores ──", "── Mejores puntuaciones ──", "── Meilleurs scores ──", "── Bestenlisten ──");
        addTranslation(en, es, fr, de, "Snake play again", "▶  Play Again", "▶  Jugar de nuevo", "▶  Rejouer", "▶  Nochmal spielen");
        addTranslation(en, es, fr, de, "Snake settings", "Snake Settings", "Ajustes de Snake", "Paramètres de Snake", "Snake-Einstellungen");
        addTranslation(en, es, fr, de, "Controls", "Controls", "Controles", "Commandes", "Steuerung");
        addTranslation(en, es, fr, de, "Arrow keys", "Arrow keys", "Teclas de flecha", "Flèches directionnelles", "Pfeiltasten");
        addTranslation(en, es, fr, de, "Board color", "Board color", "Color del tablero", "Couleur du plateau", "Spielfeldfarbe");
        addTranslation(en, es, fr, de, "Snake color", "Snake color", "Color de la serpiente", "Couleur du serpent", "Schlangenfarbe");
        addTranslation(en, es, fr, de, "Back", "Back", "Volver", "Retour", "Zurück");
        addTranslation(en, es, fr, de, "Forward", "Forward", "Adelante", "Suivant", "Vorwärts");
        addTranslation(en, es, fr, de, "Refresh", "Refresh", "Actualizar", "Actualiser", "Aktualisieren");
        addTranslation(en, es, fr, de, "Go", "Go", "Ir", "Aller", "Los");
        addTranslation(en, es, fr, de, "Enter a URL or search term", "Enter a URL or search term",
                "Introduce una URL o término de búsqueda", "Saisissez une URL ou un terme de recherche",
                "URL oder Suchbegriff eingeben");
        addTranslation(en, es, fr, de, "Loading...", "Loading...", "Cargando...", "Chargement...", "Wird geladen...");
        addTranslation(en, es, fr, de, "Page loaded", "Page loaded", "Página cargada", "Page chargée", "Seite geladen");
        addTranslation(en, es, fr, de, "Unable to load page. Check your connection or URL.",
                "Unable to load page. Check your connection or URL.",
                "No se pudo cargar la página. Comprueba tu conexión o URL.",
                "Impossible de charger la page. Vérifiez votre connexion ou l'URL.",
                "Seite konnte nicht geladen werden. Prüfe Verbindung oder URL.");

        result.put(Language.ENGLISH, en);
        result.put(Language.SPANISH, es);
        result.put(Language.FRENCH, fr);
        result.put(Language.GERMAN, de);
        return result;
    }

    private void addTranslation(Map<String, String> en, Map<String, String> es, Map<String, String> fr,
            Map<String, String> de, String key, String english, String spanish, String french, String german) {
        en.put(key, english);
        es.put(key, spanish);
        fr.put(key, french);
        de.put(key, german);
    }

    private String tr(String key) {
        Map<String, String> language = translations.get(currentLanguage);
        return language != null && language.containsKey(key) ? language.get(key) : key;
    }

    private void applyAccessibility() {
        String base = highContrast ? "#000000" : currentTheme.bg;
        root.setStyle("-fx-background-color: " + base + ";");

        if (highContrast) {
            desktop.setStyle("-fx-background-color: #000000;");
            dock.setStyle("-fx-background-color: #111111; -fx-background-radius: 20;"
                    + "-fx-border-color: #ffffff; -fx-border-width: 2;");
            systemClock.setStyle("-fx-background-color: transparent; -fx-text-fill: #ffff00;"
                    + "-fx-font-family: monospace; -fx-font-weight: bold; -fx-font-size: "
                    + (12 * textScale) + "px; -fx-padding: 0 10;");
        } else {
            applyTheme(currentTheme);
        }
        applyTextScale(root);
    }

    private void applyWindowVisualEffects() {
        for (HyWindow window : appWindows) {
            window.updateVisualEffects();
        }
    }

    private void applyTextScale(Node node) {
        Map<Object, Object> properties = node.getProperties();
        if (node instanceof Control || node instanceof Text) {
            Object storedSize = properties.get(BASE_FONT_SIZE_PROPERTY);
            if (!(storedSize instanceof Number)) {
                Matcher matcher = FONT_SIZE_PATTERN.matcher(node.getStyle() == null ? "" : node.getStyle());
                double baseSize = matcher.find() ? Double.parseDouble(matcher.group(1)) : 12;
                properties.put(BASE_FONT_SIZE_PROPERTY, baseSize);
                storedSize = baseSize;
            }
            String style = node.getStyle() == null ? "" : node.getStyle();
            style = FONT_SIZE_DECLARATION_PATTERN.matcher(style).replaceAll("");
            String scaledSize = "-fx-font-size: "
                    + (((Number) storedSize).doubleValue() * textScale) + "px;";
            node.setStyle(style.isBlank() ? scaledSize : style + "; " + scaledSize);
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                applyTextScale(child);
            }
        }
    }

    private void applyTextScaleToUpdatedStyle(Node node) {
        Matcher matcher = FONT_SIZE_PATTERN.matcher(node.getStyle() == null ? "" : node.getStyle());
        node.getProperties().put(BASE_FONT_SIZE_PROPERTY,
                matcher.find() ? Double.parseDouble(matcher.group(1)) : 12);
        applyTextScale(node);
    }

    private void setTranslatedText(Labeled node, String key) {
        node.getProperties().put(TRANSLATION_PROPERTY, key);
        node.setText(tr(key));
    }

    private String findTranslationKey(String text) {
        for (Map<String, String> language : translations.values()) {
            for (Map.Entry<String, String> entry : language.entrySet()) {
                if (entry.getValue().equals(text)) {
                    return entry.getKey();
                }
            }
        }
        return null;
    }

    private void refreshLocalizedNode(Node node) {
        Object key = node.getProperties().get(TRANSLATION_PROPERTY);
        if (key instanceof String translationKey && node instanceof Labeled labeled) {
            labeled.setText(tr(translationKey));
        } else if (key instanceof String translationKey && node instanceof TextInputControl textInput) {
            textInput.setPromptText(tr(translationKey));
        }
        if (node instanceof Button button && node.getProperties().get(STORE_APP_PROPERTY) instanceof String appId) {
            updateStoreButton(button, appId);
        }
        if (node instanceof Label label && Boolean.TRUE.equals(node.getProperties().get(STORE_STATUS_PROPERTY))) {
            updateAppStoreStatus(label);
        }
        if (node instanceof Label label && node.getProperties().get(SAVED_FILENAME_PROPERTY) instanceof String filename) {
            label.setText(tr("Saved as ") + filename);
        }
        if (node instanceof Label label && node.getProperties().get("hyos.openedFile") instanceof String filename) {
            label.setText(tr("Opened: ") + filename);
        }
        if (node instanceof Label label && node.getProperties().get("hyos.selectedFile") instanceof String filename) {
            label.setText(filename + "  —  " + getFileMeta(filename));
        }
        if (node instanceof Label label && node.getProperties().get("hyos.score") instanceof Number score) {
            label.setText(tr("Score: ") + score.intValue());
        }
        if (node instanceof TextArea textArea && Boolean.TRUE.equals(node.getProperties().get(TERMINAL_PROPERTY))) {
            updateTerminalBanner(textArea);
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                refreshLocalizedNode(child);
            }
        }
    }

    // Apply the theme to the desktop + dock backgrounds
    private void applyTheme(Theme t) {
        currentTheme = t;
        desktop.setStyle("-fx-background-color: " + t.bg + ";");
        dock.setStyle("-fx-background-color: " + t.surface
                + "; -fx-background-radius: 20; -fx-border-color: " + t.border + ";");
        systemClock.setStyle("-fx-background-color: transparent; -fx-text-fill: " + t.accent
                + "; -fx-font-family: monospace; -fx-font-weight: bold; -fx-padding: 0 10;");
        root.setStyle("-fx-background-color: " + t.bg + ";");
        applyTextScale(root);
    }

    // ── Startup ──────────────────────────────────────────────────────────────────
    @Override
    public void start(Stage primaryStage) {
        root = new StackPane();
        root.setStyle("-fx-background-color: #0f172a;");

        desktop = new Pane();
        desktop.setVisible(true);

        dock = new HBox(8);
        dock.setAlignment(Pos.CENTER);
        dock.setPadding(new Insets(8, 15, 8, 15));
        dock.setStyle(
                "-fx-background-color: rgba(15,23,42,0.95); -fx-background-radius: 20; -fx-border-color: #334155;");
        dock.setMaxHeight(60);
        dock.setMaxWidth(Double.MAX_VALUE);
        dock.setPrefWidth(Double.MAX_VALUE);
        dock.setVisible(true);

        dockItems = new HBox(5);
        dockItems.setAlignment(Pos.CENTER_LEFT);
        dockScroll = new ScrollPane(dockItems);
        dockScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        dockScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        dockScroll.setFitToHeight(true);
        dockScroll.setPannable(true);
        dockScroll.setMinWidth(0);
        dockScroll.setStyle("-fx-background-color: transparent; -fx-border-color: transparent; -fx-background: transparent;");
        HBox.setHgrow(dockScroll, Priority.ALWAYS);

        systemClock = new Button();
        systemClock.setTooltip(new Tooltip("Date, time zone, and focus timer"));
        systemClock.setOnAction(event -> showClockPanel());
        systemClock.setStyle("-fx-background-color: transparent; -fx-text-fill: #38bdf8;"
                + " -fx-font-family: monospace; -fx-font-weight: bold; -fx-font-size: 12;"
                + " -fx-padding: 0 10;");
        dock.getChildren().addAll(dockScroll, systemClock);
        startClockUpdate();

        refreshLauncher();
        createLoginScreen();
        updateDesktopIcons();

        VBox mainLayout = new VBox(desktop, dock);
        VBox.setVgrow(desktop, Priority.ALWAYS);
        StackPane.setMargin(dock, new Insets(0, 0, 15, 0));

        root.getChildren().addAll(mainLayout, loginScreen);

        Scene scene = new Scene(root);
        applyAccessibility();
        primaryStage.setScene(scene);
        primaryStage.setTitle(osName);
        primaryStage.setFullScreenExitHint("");
        primaryStage.setFullScreen(true);
        primaryStage.show();
        try {
            loadSavedPaintings();
        } catch (IOException ex) {
            new Alert(Alert.AlertType.ERROR,
                    "Could not load saved drawings: " + ex.getMessage()).show();
        }
    }

    private Path getPaintingsDirectory() {
        return Path.of(System.getProperty("user.home"), ".hyos", "files");
    }

    private void loadSavedPaintings() throws IOException {
        Path directory = getPaintingsDirectory();
        if (!Files.isDirectory(directory))
            return;

        try (var files = Files.list(directory)) {
            files.filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(filename -> filename.toLowerCase().endsWith(".png"))
                    .sorted()
                    .forEach(filename -> {
                        if (!virtualDisk.contains(filename))
                            virtualDisk.add(filename);
                    });
        }
    }

    private void refreshLauncher() {
        dockItems.getChildren().clear();
        dockItems.getChildren().addAll(
                createStartButton(),
                createLauncher("🐚", tr("Terminal"), () -> spawnWindow(tr("Terminal"), createTerminal())),
                createLauncher("🌐", tr("Browser"),
                        () -> spawnWindow("Web Browser", createWebBrowser("https://www.google.com"))),
                createLauncher("📂", tr("Files"), () -> spawnWindow(tr("Files"), createFileManager())),
                createLauncher("🎬", tr("Media"), () -> spawnWindow(tr("Media"), createMediaPlayer())),
                createLauncher("🎨", tr("Paint"), () -> spawnWindow(tr("Paint"), createPaintApp())),
                createLauncher("🛒", tr("Store"), () -> spawnWindow(tr("Store"), createAppStore())));

        for (String appId : installedApps) {
            dockItems.getChildren().add(createLauncher(getAppIcon(appId), getLocalizedAppName(appId),
                    () -> launchInstalledApp(appId)));
        }
        updateWindowIndicators();
        updateDesktopIcons();
    }

    private List<String> getDesktopAppChoices() {
        List<String> appIds = new ArrayList<>(BUILT_IN_DESKTOP_APPS);
        appIds.addAll(STORE_APP_IDS);
        return appIds;
    }

    private void updateDesktopIcons() {
        desktop.getChildren().removeIf(node -> Boolean.TRUE.equals(node.getProperties().get(DESKTOP_ICON_PROPERTY)));
        List<Node> icons = new ArrayList<>();
        int index = 0;
        for (String appId : getDesktopAppChoices()) {
            if (!desktopIconApps.contains(appId) || (STORE_APP_IDS.contains(appId) && !installedApps.contains(appId))) {
                continue;
            }

            Button icon = new Button(getAppIcon(appId) + "\n" + getDesktopAppName(appId));
            icon.setWrapText(true);
            icon.setTooltip(new Tooltip(getDesktopAppName(appId)));
            icon.setPrefSize(82, 78);
            icon.setLayoutX(10 + (index / 5) * 90);
            icon.setLayoutY(10 + (index % 5) * 88);
            icon.setStyle("-fx-font-size: 15; -fx-text-fill: white; -fx-background-color: transparent;"
                    + "-fx-cursor: hand; -fx-padding: 4; -fx-background-radius: 8;");
            icon.getProperties().put(DESKTOP_ICON_PROPERTY, true);
            icon.setOnAction(e -> launchDesktopApp(appId));
            icons.add(icon);
            index++;
        }
        desktop.getChildren().addAll(0, icons);
    }

    private String getDesktopAppName(String appId) {
        return BUILT_IN_DESKTOP_APPS.contains(appId) ? tr(appId) : getLocalizedAppName(appId);
    }

    private String getDesktopAppNameKey(String appId) {
        return switch (appId) {
            case "Snake" -> "Snake app";
            case "Notepad" -> "Notepad app";
            case "hyStat" -> "System Monitor app";
            case "Themes" -> "Themes app";
            case "Password" -> "Change Password app";
            default -> appId;
        };
    }

    private void launchDesktopApp(String appId) {
        switch (appId) {
            case "Terminal" -> spawnWindow(tr("Terminal"), createTerminal());
            case "Browser" -> spawnWindow("Web Browser", createWebBrowser("https://www.google.com"));
            case "Files" -> spawnWindow(tr("Files"), createFileManager());
            case "Media" -> spawnWindow(tr("Media"), createMediaPlayer());
            case "Paint" -> spawnWindow(tr("Paint"), createPaintApp());
            case "Store" -> spawnWindow(tr("Store"), createAppStore());
            default -> launchInstalledApp(appId);
        }
    }

    private void refreshDesktopIconOptions(Node node) {
        Object optionValue = node.getProperties().get(DESKTOP_ICON_OPTIONS_PROPERTY);
        if (optionValue instanceof Map<?, ?> options) {
            for (String appId : getDesktopAppChoices()) {
                Object checkboxValue = options.get(appId);
                if (checkboxValue instanceof CheckBox checkbox) {
                    checkbox.setDisable(STORE_APP_IDS.contains(appId) && !installedApps.contains(appId));
                    checkbox.setSelected(desktopIconApps.contains(appId));
                }
            }
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                refreshDesktopIconOptions(child);
            }
        }
    }

    // ── Terminal ─────────────────────────────────────────────────────────────────
    private Node createTerminal() {
        TextArea ta = new TextArea(
                osName + " Shell\n" + tr("Type 'help' for available commands.") + "\n\n"
                        + currentUser + "@hyos:~$ ");
        ta.getProperties().put(TERMINAL_PROPERTY, true);
        ta.getProperties().put(TERMINAL_BANNER_PROPERTY, tr("Type 'help' for available commands."));
        ta.setStyle(
                "-fx-control-inner-background: black; -fx-text-fill: #10b981; -fx-font-family: 'Consolas', monospace;");
        ta.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                String prompt = isRoot ? "root@hyos:# " : currentUser + "@hyos:~$ ";
                String[] lines = ta.getText().split("\n");
                String input = lines[lines.length - 1].replace(prompt, "").trim().toLowerCase();
                ta.appendText("\n");

                if (input.equals("help")) {
                    ta.appendText(tr("Commands: help, ls, pwd, whoami, date, apps, open [app], clear, sudo su, neofetch"));
                } else if (input.equals("sudo su")) {
                    isRoot = true;
                    ta.setStyle("-fx-control-inner-background: #1a0000; -fx-text-fill: #ef4444;");
                    applyTextScaleToUpdatedStyle(ta);
                    ta.appendText(tr("SUPERUSER PRIVILEGES ENABLED."));
                } else if (input.equals("clear")) {
                    ta.setText(isRoot ? "root@hyos:# " : currentUser + "@hyos:~$ ");
                    e.consume();
                    return;
                } else if (input.equals("ls")) {
                    ta.appendText(virtualDisk.isEmpty() ? "fs error: empty" : String.join("  ", virtualDisk));
                } else if (input.equals("pwd")) {
                    ta.appendText(isRoot ? "/root" : "/home/" + currentUser);
                } else if (input.equals("whoami")) {
                    ta.appendText(isRoot ? "root" : currentUser);
                } else if (input.equals("date")) {
                    ta.appendText(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                } else if (input.equals("apps")) {
                    List<String> availableApps = getDesktopAppChoices().stream()
                            .filter(appId -> !STORE_APP_IDS.contains(appId) || installedApps.contains(appId))
                            .map(this::getDesktopAppName)
                            .toList();
                    ta.appendText(String.join(", ", availableApps));
                } else if (input.startsWith("open ")) {
                    String app = input.substring(5).trim();
                    if (app.isEmpty() || !handleShellLaunch(app)) {
                        ta.appendText(tr("App not found or not installed: ") + app);
                    } else {
                        ta.appendText(tr("Opened: ") + app);
                    }
                } else {
                    if (input.equals("neofetch")) {
                        ta.appendText("      hyOS\n    _______     OS: " + osName
                                + "\n   /  ___  \\    Kernel: 10.2.0-hy-stable\n  |  /   \\  |   Shell: hyBash\n   \\_______/    Resolution: 1280x800\n");
                    } else if (input.equals("sudo rm -rf /") && isRoot) {
                        virtualDisk.clear();
                        ta.setStyle("-fx-control-inner-background: #450a0a; -fx-text-fill: white;");
                        applyTextScaleToUpdatedStyle(ta);
                        ta.appendText("ERASING ROOT... SYSTEM FAILURE IMMINENT.");
                        Platform.runLater(() -> spawnWindow("RECOVERY",
                                createWebBrowser("https://www.youtube.com")));
                    } else if (input.equals("sudo rm -rf /")) {
                        ta.appendText(tr("Access Denied: You must be root. Type 'sudo su'."));
                    } else {
                        ta.appendText(tr("sh: unknown command: ") + input);
                    }
                }
                ta.appendText("\n" + (isRoot ? "root@hyos:# " : currentUser + "@hyos:~$ "));
                ta.positionCaret(ta.getText().length());
                e.consume();
            }
        });
        return ta;
    }

    private void updateTerminalBanner(TextArea textArea) {
        Object previous = textArea.getProperties().get(TERMINAL_BANNER_PROPERTY);
        String current = tr("Type 'help' for available commands.");
        if (previous instanceof String previousText) {
            String text = textArea.getText();
            int bannerStart = text.indexOf(previousText);
            if (bannerStart >= 0) {
                textArea.setText(text.substring(0, bannerStart) + current
                        + text.substring(bannerStart + previousText.length()));
            }
        }
        textArea.getProperties().put(TERMINAL_BANNER_PROPERTY, current);
    }

    private boolean handleShellLaunch(String app) {
        String appId = switch (app) {
            case "terminal", "shell" -> "Terminal";
            case "browser", "web", "web browser" -> "Browser";
            case "files", "file manager" -> "Files";
            case "media", "media player" -> "Media";
            case "paint", "drawing" -> "Paint";
            case "store", "app store" -> "Store";
            case "snake" -> "Snake";
            case "notepad", "notes" -> "Notepad";
            case "stat", "stats", "hystat", "system monitor" -> "hyStat";
            case "theme", "themes", "theme picker" -> "Themes";
            case "password", "change password" -> "Password";
            default -> null;
        };
        if (appId == null || (STORE_APP_IDS.contains(appId) && !installedApps.contains(appId))) {
            return false;
        }
        launchDesktopApp(appId);
        return true;
    }

    // ── Window chrome ─────────────────────────────────────────────────────────
    class HyWindow extends VBox {
        private final String title;
        private double x = 0, y = 0;
        private double oldX, oldY, oldW, oldH;
        private boolean isMaximized = false;

        public HyWindow(String title, Node content) {
            this.title = title;
            this.setPrefSize(800, 600);
            this.setStyle("-fx-background-color: #1e293b; -fx-border-color: #334155; -fx-background-radius: 12;");
            updateVisualEffects();

            HBox titleBar = new HBox(10);
            titleBar.setStyle(
                    "-fx-background-color: #0f172a; -fx-padding: 10; -fx-cursor: move; -fx-background-radius: 12 12 0 0;");
            Label l = new Label(title);
            String titleKey = findTranslationKey(title);
            if (titleKey != null) {
                setTranslatedText(l, titleKey);
            }
            l.setStyle("-fx-text-fill: #38bdf8; -fx-font-weight: bold;");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Button maxBtn = new Button("▢");
            maxBtn.setStyle("-fx-background-color: #334155; -fx-text-fill: white; -fx-font-size: 10;");
            maxBtn.setOnAction(e -> toggleMaximize());

            Button minimizeBtn = new Button("—");
            minimizeBtn.setTooltip(new Tooltip("Minimize"));
            minimizeBtn.setStyle("-fx-background-color: #334155; -fx-text-fill: white; -fx-font-size: 10;");
            minimizeBtn.setOnAction(e -> minimize());

            Button closeBtn = new Button("✕");
            closeBtn.setStyle(
                    "-fx-background-color: #ef4444; -fx-text-fill: white; -fx-background-radius: 50; -fx-font-size: 10;");
            closeBtn.setOnAction(e -> close());

            titleBar.getChildren().addAll(l, spacer, maxBtn, minimizeBtn, closeBtn);
            titleBar.setOnMousePressed(e -> {
                x = e.getX();
                y = e.getY();
                this.toFront();
            });
            titleBar.setOnMouseDragged(e -> {
                if (!isMaximized) {
                    this.setLayoutX(e.getScreenX() - x - getScene().getWindow().getX());
                    this.setLayoutY(e.getScreenY() - y - getScene().getWindow().getY());
                }
            });

            VBox.setVgrow(content, Priority.ALWAYS);
            Rectangle resizeHandle = new Rectangle(15, 15, Color.web("#475569"));
            resizeHandle.setCursor(javafx.scene.Cursor.SE_RESIZE);
            resizeHandle.setOnMouseDragged(e -> {
                if (!isMaximized)
                    this.setPrefSize(e.getSceneX() - this.getLayoutX(), e.getSceneY() - this.getLayoutY());
            });
            HBox footer = new HBox(resizeHandle);
            footer.setAlignment(Pos.BOTTOM_RIGHT);

            this.getChildren().addAll(titleBar, content, footer);
            this.setLayoutX(100 + (new Random().nextInt(50)));
            this.setLayoutY(50 + (new Random().nextInt(50)));
            this.setOnMousePressed(e -> this.toFront());
        }

        private void updateVisualEffects() {
            setEffect(performanceMode || reducedMotion ? null : new DropShadow(20, Color.BLACK));
        }

        private void minimize() {
            desktop.getChildren().remove(this);
            updateWindowIndicators();
        }

        private void close() {
            desktop.getChildren().remove(this);
            appWindows.remove(this);
            updateWindowIndicators();
        }

        private void toggleMaximize() {
            if (!isMaximized) {
                oldX = getLayoutX();
                oldY = getLayoutY();
                oldW = getWidth();
                oldH = getHeight();
                setLayoutX(0);
                setLayoutY(0);
                setPrefSize(desktop.getWidth(), desktop.getHeight());
                isMaximized = true;
            } else {
                setLayoutX(oldX);
                setLayoutY(oldY);
                setPrefSize(oldW, oldH);
                isMaximized = false;
            }
        }
    }

    // ── Snake ────────────────────────────────────────────────────────────────────
    // High-score list persisted for the session
    private final List<Integer> snakeHighScores = new ArrayList<>();
    private boolean snakeArrowKeys = false;
    private Color snakeBoardColor = Color.web("#0a0a0a");
    private Color snakeBodyColor = Color.web("#22c55e");

    private Node createSnakeGame() {
        final int CELL = 25;
        // We'll size the canvas dynamically once added to scene; use placeholders
        // that get replaced after layout. For now pick a safe default.
        final int COLS = 40, ROWS = 26; // cells across / down
        final int W = COLS * CELL, H = ROWS * CELL;
        final int TOTAL_CELLS = COLS * ROWS;

        Canvas canvas = new Canvas(W, H);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        // ── Mutable game state (arrays so lambdas can close over them) ──
        final int[] speed = { 7 };
        final String[] dir = { "RIGHT" };
        final String[] nextDir = { "RIGHT" };
        final boolean[] dirChangedThisTick = { false };
        final List<int[]> snake = new ArrayList<>();
        final int[] food = { 10, 10 };
        final int[] score = { 0 };
        // 0 = playing, 1 = game over, 2 = win
        final int[] state = { 0 };
        final boolean[] scoreRecorded = { false };

        // ── StackPane: canvas + overlay ──────────────────────────────────
        StackPane gamePane = new StackPane(canvas);
        gamePane.setStyle("-fx-background-color: black;");

        // Score label (top-left HUD)
        Label scoreLabel = new Label(tr("Score: ") + "0");
        scoreLabel.getProperties().put("hyos.score", 0);
        scoreLabel.setStyle("-fx-text-fill: #22c55e; -fx-font-family: monospace; "
                + "-fx-font-size: 16; -fx-font-weight: bold; -fx-padding: 8 14;");
        StackPane.setAlignment(scoreLabel, Pos.TOP_LEFT);
        gamePane.getChildren().add(scoreLabel);

        // Overlay (game-over / win screen)
        VBox overlay = new VBox(18);
        overlay.setAlignment(Pos.CENTER);
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.78);");
        overlay.setVisible(false);
        gamePane.getChildren().add(overlay);

        // ── Helper: place food on empty cell ───────────────────────────
        Runnable placeFood = () -> {
            Random rng = new Random();
            int fx, fy;
            outer: do {
                fx = rng.nextInt(COLS);
                fy = rng.nextInt(ROWS);
                for (int[] p : snake)
                    if (p[0] == fx && p[1] == fy)
                        continue outer;
                break;
            } while (true);
            food[0] = fx;
            food[1] = fy;
        };

        // ── Helper: full reset ──────────────────────────────────────────
        Runnable[] resetRef = { null };
        resetRef[0] = () -> {
            snake.clear();
            snake.add(new int[] { COLS / 2, ROWS / 2 });
            score[0] = 0;
            speed[0] = 7;
            dir[0] = "RIGHT";
            nextDir[0] = "RIGHT";
            dirChangedThisTick[0] = false;
            state[0] = 0;
            scoreRecorded[0] = false;
            placeFood.run();
            scoreLabel.setText(tr("Score: ") + "0");
            scoreLabel.getProperties().put("hyos.score", 0);
            overlay.setVisible(false);
            Platform.runLater(canvas::requestFocus);
        };
        resetRef[0].run(); // initialise

        // ── Helper: show end-screen overlay ───────────────────────────
        Runnable[] showOverlayRef = { null };
        Runnable[] showSettingsRef = { null };
        showOverlayRef[0] = () -> {
            if (!scoreRecorded[0]) {
                snakeHighScores.add(score[0]);
                snakeHighScores.sort((a, b) -> b - a);
                scoreRecorded[0] = true;
            }

            overlay.getChildren().clear();

            boolean won = state[0] == 2;
            Label title = new Label();
            setTranslatedText(title, won ? "Snake win" : "Snake game over");
            title.setStyle("-fx-text-fill: " + (won ? "#facc15" : "#ef4444")
                    + "; -fx-font-size: 36; -fx-font-weight: bold; -fx-font-family: monospace;");

            Label finalScore = new Label(tr("Score: ") + score[0]);
            finalScore.getProperties().put("hyos.score", score[0]);
            finalScore.setStyle("-fx-text-fill: white; -fx-font-size: 20; -fx-font-family: monospace;");

            // High-score list (top 5)
            VBox hsBox = new VBox(4);
            hsBox.setAlignment(Pos.CENTER);
            Label hsTitle = new Label();
            setTranslatedText(hsTitle, "Snake high scores");
            hsTitle.setStyle("-fx-text-fill: #38bdf8; -fx-font-family: monospace; -fx-font-size: 14;");
            hsBox.getChildren().add(hsTitle);
            int limit = Math.min(5, snakeHighScores.size());
            for (int i = 0; i < limit; i++) {
                Label row = new Label((i + 1) + ".  " + snakeHighScores.get(i));
                row.setStyle("-fx-text-fill: #94a3b8; -fx-font-family: monospace; -fx-font-size: 13;");
                hsBox.getChildren().add(row);
            }

            Button restart = new Button();
            setTranslatedText(restart, "Snake play again");
            restart.setStyle("-fx-background-color: #22c55e; -fx-text-fill: white; "
                    + "-fx-font-size: 16; -fx-font-weight: bold; -fx-background-radius: 8; -fx-padding: 10 28;");
            restart.setOnAction(ev -> resetRef[0].run());

            Button settings = new Button(tr("Settings"));
            settings.setStyle("-fx-background-color: #334155; -fx-text-fill: white; "
                    + "-fx-font-size: 15; -fx-background-radius: 8; -fx-padding: 9 24;");
            settings.setOnAction(ev -> showSettingsRef[0].run());

            overlay.getChildren().addAll(title, finalScore, hsBox, restart, settings);
            overlay.setVisible(true);
            applyTextScale(overlay);
        };

        showSettingsRef[0] = () -> {
            overlay.getChildren().clear();

            Label title = new Label(tr("Snake settings"));
            title.setStyle("-fx-text-fill: white; -fx-font-size: 28; -fx-font-weight: bold; "
                    + "-fx-font-family: monospace;");

            Label controlsLabel = new Label(tr("Controls"));
            controlsLabel.setStyle("-fx-text-fill: #cbd5e1; -fx-font-size: 16; "
                    + "-fx-font-weight: bold;");
            ToggleGroup controls = new ToggleGroup();
            RadioButton wasd = new RadioButton("WASD");
            RadioButton arrows = new RadioButton(tr("Arrow keys"));
            wasd.setToggleGroup(controls);
            arrows.setToggleGroup(controls);
            wasd.setSelected(!snakeArrowKeys);
            arrows.setSelected(snakeArrowKeys);
            for (RadioButton option : List.of(wasd, arrows))
                option.setStyle("-fx-text-fill: white; -fx-font-size: 14;");
            wasd.setOnAction(ev -> snakeArrowKeys = false);
            arrows.setOnAction(ev -> snakeArrowKeys = true);
            VBox controlsGroup = new VBox(8, controlsLabel, wasd, arrows);
            controlsGroup.setAlignment(Pos.CENTER_LEFT);

            Label boardLabel = new Label(tr("Board color"));
            boardLabel.setStyle("-fx-text-fill: #cbd5e1; -fx-font-size: 16; "
                    + "-fx-font-weight: bold;");
            ColorPicker boardPicker = new ColorPicker(snakeBoardColor);
            boardPicker.setOnAction(ev -> snakeBoardColor = boardPicker.getValue());
            VBox boardGroup = new VBox(8, boardLabel, boardPicker);
            boardGroup.setAlignment(Pos.CENTER_LEFT);

            Label snakeLabel = new Label(tr("Snake color"));
            snakeLabel.setStyle("-fx-text-fill: #cbd5e1; -fx-font-size: 16; "
                    + "-fx-font-weight: bold;");
            ColorPicker snakePicker = new ColorPicker(snakeBodyColor);
            snakePicker.setOnAction(ev -> snakeBodyColor = snakePicker.getValue());
            VBox snakeGroup = new VBox(8, snakeLabel, snakePicker);
            snakeGroup.setAlignment(Pos.CENTER_LEFT);

            Button back = new Button(tr("Back"));
            back.setStyle("-fx-background-color: #334155; -fx-text-fill: white; "
                    + "-fx-font-size: 15; -fx-background-radius: 8; -fx-padding: 9 24;");
            back.setOnAction(ev -> showOverlayRef[0].run());

            VBox settingsPage = new VBox(16, title, controlsGroup, boardGroup, snakeGroup, back);
            settingsPage.setAlignment(Pos.CENTER);
            settingsPage.setMaxWidth(280);
            overlay.getChildren().add(settingsPage);
            overlay.setVisible(true);
            applyTextScale(overlay);
        };

        // ── Key handler ─────────────────────────────────────────────────
        // Direction is applied immediately so there is zero perceptible latency.
        // dirChangedThisTick blocks a second turn within the same game tick so
        // the snake can never reverse into itself via rapid double-tap.
        canvas.setFocusTraversable(true);
        gamePane.setOnMouseClicked(e -> canvas.requestFocus());
        gamePane.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (state[0] != 0)
                return;
            KeyCode k = e.getCode();
            String cur = dir[0];
            String want = null;
            KeyCode up = snakeArrowKeys ? KeyCode.UP : KeyCode.W;
            KeyCode down = snakeArrowKeys ? KeyCode.DOWN : KeyCode.S;
            KeyCode left = snakeArrowKeys ? KeyCode.LEFT : KeyCode.A;
            KeyCode right = snakeArrowKeys ? KeyCode.RIGHT : KeyCode.D;
            if (k == up || k == down || k == left || k == right)
                e.consume();
            if (k == up && !cur.equals("DOWN"))
                want = "UP";
            if (k == down && !cur.equals("UP"))
                want = "DOWN";
            if (k == left && !cur.equals("RIGHT"))
                want = "LEFT";
            if (k == right && !cur.equals("LEFT"))
                want = "RIGHT";
            if (want != null && !dirChangedThisTick[0]) {
                nextDir[0] = want;
                dirChangedThisTick[0] = true; // only one turn per tick
            }
        });

        // ── Animation loop ──────────────────────────────────────────────
        AnimationTimer timer = new AnimationTimer() {
            long last = 0;

            public void handle(long now) {
                if (state[0] != 0)
                    return;
                if (now - last < 1_000_000_000L / speed[0])
                    return;
                last = now;

                // Commit queued direction and reset per-tick turn guard
                dir[0] = nextDir[0];
                dirChangedThisTick[0] = false;

                int[] head = snake.get(0);
                int nX = head[0], nY = head[1];
                switch (dir[0]) {
                    case "UP":
                        nY--;
                        break;
                    case "DOWN":
                        nY++;
                        break;
                    case "LEFT":
                        nX--;
                        break;
                    case "RIGHT":
                        nX++;
                        break;
                }

                // Wrap around (toroidal map)
                nX = (nX + COLS) % COLS;
                nY = (nY + ROWS) % ROWS;

                // Self-collision
                for (int[] p : snake) {
                    if (p[0] == nX && p[1] == nY) {
                        state[0] = 1;
                        break;
                    }
                }

                if (state[0] == 0) {
                    snake.add(0, new int[] { nX, nY });
                    if (nX == food[0] && nY == food[1]) {
                        score[0]++;
                        scoreLabel.getProperties().put("hyos.score", score[0]);
                        scoreLabel.setText(tr("Score: ") + score[0]);
                        if (snake.size() == TOTAL_CELLS) {
                            state[0] = 2; // WIN
                        } else {
                            speed[0] = 7 + score[0] / 3;
                            placeFood.run();
                        }
                    } else {
                        snake.remove(snake.size() - 1);
                    }
                }

                // ── Draw ────────────────────────────────────────────────
                // Grid background
                gc.setFill(snakeBoardColor);
                gc.fillRect(0, 0, W, H);
                gc.setStroke(snakeBoardColor.getBrightness() > 0.55
                        ? snakeBoardColor.darker() : snakeBoardColor.brighter());
                gc.setLineWidth(0.5);
                for (int col = 0; col < COLS; col++)
                    gc.strokeLine(col * CELL, 0, col * CELL, H);
                for (int row = 0; row < ROWS; row++)
                    gc.strokeLine(0, row * CELL, W, row * CELL);

                // Food (pulsing red circle)
                gc.setFill(Color.web("#ef4444"));
                double pulse = 3 + 2 * Math.sin(now / 200_000_000.0);
                gc.fillOval(food[0] * CELL + pulse / 2, food[1] * CELL + pulse / 2,
                        CELL - pulse, CELL - pulse);

                // Lighten the selected color slightly for the snake's head.
                for (int i = snake.size() - 1; i >= 0; i--) {
                    int[] p = snake.get(i);
                    double t = 1.0 - (double) i / snake.size();
                    Color c = snakeBodyColor.interpolate(Color.WHITE, 0.22 * t);
                    gc.setFill(c);
                    int margin = (i == 0) ? 1 : 2;
                    gc.fillRoundRect(p[0] * CELL + margin, p[1] * CELL + margin,
                            CELL - margin * 2, CELL - margin * 2, 6, 6);
                }

                // Show overlay if game ended this tick
                if (state[0] != 0)
                    showOverlayRef[0].run();
            }
        };
        timer.start();

        // Request focus once the scene is attached
        gamePane.sceneProperty().addListener((obs, o, n) -> {
            if (n != null)
                Platform.runLater(canvas::requestFocus);
        });

        return gamePane;
    }

    // ── App Store ────────────────────────────────────────────────────────────────
    private Node createAppStore() {
        VBox s = new VBox(15);
        s.setPadding(new Insets(20));
        s.setStyle("-fx-background-color: #000000;");
        Label storeTitle = new Label();
        setTranslatedText(storeTitle, "Software Store");
        storeTitle.setStyle("-fx-text-fill: #000000; -fx-font-size: 12;");
        Label status = new Label();
        status.setStyle("-fx-text-fill: #000000; -fx-font-size: 12;");
        status.getProperties().put(STORE_STATUS_PROPERTY, true);

        Button b1 = createAppInstallButton("Snake", () -> spawnSnake());
        Button b2 = createAppInstallButton("Notepad",
                () -> spawnWindow("Notepad", createNotepad()));
        Button b3 = createAppInstallButton("hyStat",
                () -> spawnWindow("System Monitor", createStatsApp()));
        Button b4 = createAppInstallButton("Themes",
                () -> spawnWindow("Theme Picker", createThemeApp()));
        Button b5 = createAppInstallButton("Password",
                () -> spawnWindow(tr("Change Password app"), createPasswordApp()));

        s.getChildren().addAll(storeTitle, b1, b2, b3, b4, b5, status);
        updateAppStoreStatus(status);
        return s;
    }

    private Button createAppInstallButton(String appId, Runnable action) {
        Button btn = new Button();
        btn.getProperties().put(STORE_APP_PROPERTY, appId);
        btn.setStyle("-fx-text-fill: black; -fx-font-size: 12;");
        updateStoreButton(btn, appId);
        btn.setOnAction(e -> {
            if (!installedApps.contains(appId)) {
                installedApps.add(appId);
                dockItems.getChildren().add(createLauncher(getAppIcon(appId), getLocalizedAppName(appId), action));
                updateStoreButton(btn, appId);
                updateWindowIndicators();
                updateDesktopIcons();
                refreshDesktopIconOptions(desktop);
                refreshOpenWindows();
            }
        });
        return btn;
    }

    private void updateStoreButton(Button button, String appId) {
        if (installedApps.contains(appId)) {
            button.setText("✔ " + tr("Installed"));
            button.setDisable(true);
        } else {
            button.setText(tr("Install") + " " + getAppIcon(appId) + " " + getLocalizedAppName(appId));
            button.setDisable(false);
        }
    }

    private String getLocalizedAppName(String appId) {
        return switch (appId) {
            case "Snake" -> tr("Snake app");
            case "Notepad" -> tr("Notepad app");
            case "hyStat" -> tr("System Monitor app");
            case "Themes" -> tr("Themes app");
            case "Password" -> tr("Change Password app");
            default -> appId;
        };
    }

    private void launchInstalledApp(String appId) {
        switch (appId) {
            case "Snake" -> spawnSnake();
            case "Notepad" -> spawnWindow(getLocalizedAppName(appId), createNotepad());
            case "hyStat" -> spawnWindow(getLocalizedAppName(appId), createStatsApp());
            case "Themes" -> spawnWindow(getLocalizedAppName(appId), createThemeApp());
            case "Password" -> spawnWindow(getLocalizedAppName(appId), createPasswordApp());
            default -> { }
        }
    }

    private void updateAppStoreStatus(Label status) {
        int count = installedApps.size();
        if (count == STORE_APP_IDS.size()) {
            status.setText(tr("All apps installed. No more items to add."));
        } else {
            status.setText(count + " " + tr("of") + " " + STORE_APP_IDS.size() + " " + tr("apps installed") + ".");
        }
    }

    private String getAppIcon(String appId) {
        return switch (appId) {
            case "Terminal" -> "🐚";
            case "Browser" -> "🌐";
            case "Files" -> "📂";
            case "Media" -> "🎬";
            case "Paint" -> "🎨";
            case "Store" -> "🛒";
            case "Snake" -> "🕹️";
            case "Notepad" -> "📝";
            case "hyStat" -> "📊";
            case "Themes" -> "🎨";
            case "Password" -> "🔑";
            default -> "📦";
        };
    }

    private Node createPasswordApp() {
        VBox form = new VBox(10);
        form.setPadding(new Insets(20));
        form.setStyle("-fx-background-color: " + currentTheme.surface + ";");

        PasswordField currentPassword = new PasswordField();
        currentPassword.setPromptText(tr("Current password"));
        PasswordField newPassword = new PasswordField();
        newPassword.setPromptText(tr("New password"));
        PasswordField confirmPassword = new PasswordField();
        confirmPassword.setPromptText(tr("Confirm new password"));
        Button changeButton = new Button(tr("Change password"));
        Label status = new Label();
        status.setWrapText(true);
        changeButton.setOnAction(e -> {
            if (!currentPassword.getText().equals(loginPasswordValue)) {
                status.setText(tr("Current password is incorrect."));
            } else if (newPassword.getText().isBlank()) {
                status.setText(tr("Enter a new password."));
            } else if (!newPassword.getText().equals(confirmPassword.getText())) {
                status.setText(tr("Passwords do not match."));
            } else {
                loginPasswordValue = newPassword.getText();
                currentPassword.clear();
                newPassword.clear();
                confirmPassword.clear();
                status.setText(tr("Password changed."));
            }
        });
        form.getChildren().addAll(currentPassword, newPassword, confirmPassword, changeButton, status);
        return form;
    }

    private void refreshOpenWindows() {
        for (Node child : desktop.getChildren()) {
            refreshLocalizedNode(child);
        }
    }

    // ── Stats
    // ─────────────────────────────────────────────────────────────────────
    private Node createStatsApp() {
        VBox monitor = new VBox(14);
        monitor.setPadding(new Insets(18));
        monitor.setStyle("-fx-background-color: " + currentTheme.bg + ";");

        Label title = new Label("System Monitor");
        title.setStyle("-fx-text-fill: " + currentTheme.text + "; -fx-font-size: 22; -fx-font-weight: bold;");
        Label status = new Label("Live · refreshes every second");
        status.setStyle("-fx-text-fill: " + currentTheme.accent + "; -fx-font-size: 12;");
        VBox heading = new VBox(3, title, status);

        MetricCard cpu = new MetricCard("PROCESSOR");
        MetricCard memory = new MetricCard("MEMORY");
        MetricCard disk = new MetricCard("STORAGE");
        MetricCard network = new MetricCard("NETWORK");
        GridPane metrics = new GridPane();
        metrics.setHgap(12);
        metrics.setVgap(12);
        metrics.add(cpu.node, 0, 0);
        metrics.add(memory.node, 1, 0);
        metrics.add(disk.node, 0, 1);
        metrics.add(network.node, 1, 1);
        ColumnConstraints leftColumn = new ColumnConstraints();
        leftColumn.setPercentWidth(50);
        leftColumn.setHgrow(Priority.ALWAYS);
        ColumnConstraints rightColumn = new ColumnConstraints();
        rightColumn.setPercentWidth(50);
        rightColumn.setHgrow(Priority.ALWAYS);
        metrics.getColumnConstraints().addAll(leftColumn, rightColumn);

        LineChart<Number, Number> cpuChart = createMonitorChart("Processor usage");
        LineChart<Number, Number> memoryChart = createMonitorChart("Memory usage");
        VBox charts = new VBox(10, cpuChart, memoryChart);
        charts.setPadding(new Insets(12));
        charts.setStyle(monitorPanelStyle());
        cpuChart.setPrefHeight(210);
        memoryChart.setPrefHeight(210);
        VBox.setVgrow(cpuChart, Priority.ALWAYS);
        VBox.setVgrow(memoryChart, Priority.ALWAYS);

        VBox overview = new VBox(14, metrics, charts);
        overview.setPadding(new Insets(12));
        ScrollPane overviewScroll = new ScrollPane(overview);
        overviewScroll.setFitToWidth(true);
        overviewScroll.setStyle("-fx-background: " + currentTheme.bg + "; -fx-background-color: " + currentTheme.bg + ";");

        GridPane systemInfo = new GridPane();
        systemInfo.setHgap(22);
        systemInfo.setVgap(14);
        systemInfo.setPadding(new Insets(18));
        systemInfo.setStyle(monitorPanelStyle());
        Label[] infoValues = new Label[8];
        String[] infoKeys = {
                "Operating system", "Processor", "Processor architecture", "Logical processors", "Java runtime",
                "System load average (1 min)", "Network adapters", "Thermal sensors"
        };
        for (int i = 0; i < infoKeys.length; i++) {
            Label key = new Label(infoKeys[i]);
            key.setStyle("-fx-text-fill: " + currentTheme.accent + "; -fx-font-weight: bold;");
            infoValues[i] = new Label("Reading…");
            infoValues[i].setWrapText(true);
            infoValues[i].setStyle("-fx-text-fill: " + currentTheme.text + ";");
            systemInfo.add(key, 0, i);
            systemInfo.add(infoValues[i], 1, i);
        }
        ColumnConstraints infoKeyColumn = new ColumnConstraints();
        infoKeyColumn.setMinWidth(190);
        systemInfo.getColumnConstraints().addAll(infoKeyColumn, new ColumnConstraints());
        Label limitation = new Label("Temperature sensors are not exposed by the standard Java runtime.");
        limitation.setWrapText(true);
        limitation.setStyle("-fx-text-fill: " + currentTheme.text + "; -fx-opacity: 0.7;");
        VBox details = new VBox(14, systemInfo, limitation);
        details.setPadding(new Insets(12));
        ScrollPane detailsScroll = new ScrollPane(details);
        detailsScroll.setFitToWidth(true);
        detailsScroll.setStyle("-fx-background: " + currentTheme.bg + "; -fx-background-color: " + currentTheme.bg + ";");

        Tab overviewTab = new Tab("Overview", overviewScroll);
        overviewTab.setClosable(false);
        Tab detailsTab = new Tab("System details", detailsScroll);
        detailsTab.setClosable(false);
        TabPane tabs = new TabPane(overviewTab, detailsTab);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabs, Priority.ALWAYS);
        monitor.getChildren().addAll(heading, tabs);

        XYChart.Series<Number, Number> cpuSeries = new XYChart.Series<>();
        XYChart.Series<Number, Number> memorySeries = new XYChart.Series<>();
        long[] chartSampleNumber = { 0 };
        cpuChart.getData().add(cpuSeries);
        memoryChart.getData().add(memorySeries);
        NetworkSnapshot[] previousNetwork = { null };
        long[] previousSampleNanos = { 0 };
        String processorModel = readProcessorModel();

        Runnable refresh = () -> {
            long now = System.nanoTime();
            NetworkSnapshot currentNetwork = readNetworkCounters();
            double elapsedSeconds = previousSampleNanos[0] == 0 ? 0
                    : (now - previousSampleNanos[0]) / 1_000_000_000.0;
            Double downloadRate = null;
            Double uploadRate = null;
            if (currentNetwork != null && previousNetwork[0] != null && elapsedSeconds > 0) {
                downloadRate = Math.max(0, currentNetwork.receivedBytes - previousNetwork[0].receivedBytes)
                        / elapsedSeconds;
                uploadRate = Math.max(0, currentNetwork.sentBytes - previousNetwork[0].sentBytes)
                        / elapsedSeconds;
            }
            if (currentNetwork != null) {
                previousNetwork[0] = currentNetwork;
            }
            previousSampleNanos[0] = now;

            Double cpuUsage = readCpuUsage();
            long[] memoryUsage = readMemoryUsage();
            long memoryUsed = memoryUsage[0];
            long memoryTotal = memoryUsage[1];
            boolean physicalMemory = memoryUsage[2] == 1;
            Path home = Path.of(System.getProperty("user.home", "."));
            long diskTotal = 0;
            long diskFree = 0;
            String diskName = "Storage unavailable";
            try {
                FileStore store = Files.getFileStore(home);
                diskTotal = store.getTotalSpace();
                diskFree = store.getUsableSpace();
                diskName = store.name().isBlank() ? home.toAbsolutePath().toString() : store.name();
            } catch (IOException ex) {
                diskName = "Storage unavailable: " + ex.getMessage();
            }
            long diskUsed = Math.max(0, diskTotal - diskFree);

            setMetric(cpu, cpuUsage == null ? "Unavailable" : formatPercent(cpuUsage),
                    ManagementFactory.getOperatingSystemMXBean().getAvailableProcessors() + " logical processors",
                    cpuUsage == null ? 0 : cpuUsage / 100);
            setMetric(memory, memoryTotal <= 0 ? "Unavailable"
                            : formatBytes(memoryUsed) + " / " + formatBytes(memoryTotal),
                    (physicalMemory ? "Physical memory" : "Java heap") + " · "
                            + (memoryTotal <= 0 ? "usage unavailable" : formatPercent((double) memoryUsed / memoryTotal * 100) + " used"),
                    memoryTotal <= 0 ? 0 : (double) memoryUsed / memoryTotal);
            setMetric(disk, diskTotal <= 0 ? "Unavailable" : formatBytes(diskUsed) + " / " + formatBytes(diskTotal),
                    diskName + (diskTotal <= 0 ? "" : " · " + formatBytes(diskFree) + " free"),
                    diskTotal <= 0 ? 0 : (double) diskUsed / diskTotal);
            setMetric(network, currentNetwork == null ? "Unavailable"
                            : downloadRate == null ? "Measuring…" : formatRate(downloadRate) + " ↓",
                    currentNetwork == null ? "Live network counters unavailable on this platform"
                            : uploadRate == null ? "Upload: measuring…"
                            : formatRate(uploadRate) + " ↑ upload · system-wide traffic",
                    0);

            addChartPoint(cpuSeries, cpuUsage, chartSampleNumber[0]);
            addChartPoint(memorySeries, memoryTotal <= 0 ? null : (double) memoryUsed / memoryTotal * 100,
                    chartSampleNumber[0]++);

            double loadAverage = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
            infoValues[0].setText(System.getProperty("os.name", "Unknown") + " " + System.getProperty("os.version", ""));
            infoValues[1].setText(processorModel);
            infoValues[2].setText(System.getProperty("os.arch", "Unknown"));
            infoValues[3].setText(Integer.toString(ManagementFactory.getOperatingSystemMXBean().getAvailableProcessors()));
            infoValues[4].setText(System.getProperty("java.vm.name", "Java") + " " + System.getProperty("java.version", ""));
            infoValues[5].setText(loadAverage < 0 ? "Unavailable" : String.format(Locale.ROOT, "%.2f", loadAverage));
            infoValues[6].setText(readNetworkAdapters());
            infoValues[7].setText("Unavailable through standard Java APIs");
            status.setText("Live · refreshed " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
                    + (currentNetwork == null ? " · network counters unavailable" : ""));
        };

        refresh.run();
        javafx.animation.Timeline refreshTimer = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), event -> refresh.run()));
        refreshTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        monitor.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene == null) {
                refreshTimer.stop();
            } else {
                refreshTimer.play();
            }
        });
        return monitor;
    }

    private final class MetricCard {
        private final VBox node = new VBox(8);
        private final Label value = new Label("Reading…");
        private final Label detail = new Label();
        private final ProgressBar progress = new ProgressBar(0);

        private MetricCard(String heading) {
            Label title = new Label(heading);
            title.setStyle("-fx-text-fill: " + currentTheme.accent + "; -fx-font-size: 11; -fx-font-weight: bold;");
            value.setStyle("-fx-text-fill: " + currentTheme.text + "; -fx-font-size: 20; -fx-font-weight: bold;");
            detail.setWrapText(true);
            detail.setStyle("-fx-text-fill: " + currentTheme.text + "; -fx-opacity: 0.75; -fx-font-size: 11;");
            progress.setMaxWidth(Double.MAX_VALUE);
            progress.setStyle("-fx-accent: " + currentTheme.accent + ";");
            node.setPadding(new Insets(14));
            node.setMinHeight(116);
            node.setStyle(monitorPanelStyle());
            node.getChildren().addAll(title, value, progress, detail);
        }
    }

    private record NetworkSnapshot(long receivedBytes, long sentBytes) {}

    private String monitorPanelStyle() {
        return "-fx-background-color: " + currentTheme.surface + "; -fx-background-radius: 10;"
                + "-fx-border-color: " + currentTheme.border + "; -fx-border-radius: 10;";
    }

    private LineChart<Number, Number> createMonitorChart(String title) {
        NumberAxis xAxis = new NumberAxis();
        xAxis.setForceZeroInRange(false);
        xAxis.setTickLabelsVisible(false);
        xAxis.setTickMarkVisible(false);
        xAxis.setMinorTickVisible(false);
        NumberAxis yAxis = new NumberAxis(0, 100, 20);
        yAxis.setLabel("%");
        LineChart<Number, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle(title);
        chart.setAnimated(false);
        chart.setCreateSymbols(false);
        chart.setLegendVisible(false);
        chart.setHorizontalGridLinesVisible(true);
        chart.setVerticalGridLinesVisible(false);
        chart.setStyle("-fx-text-fill: " + currentTheme.text + ";");
        return chart;
    }

    private void setMetric(MetricCard card, String value, String detail, double progress) {
        card.value.setText(value);
        card.detail.setText(detail);
        card.progress.setProgress(Math.max(0, Math.min(1, progress)));
        card.progress.setVisible(progress > 0);
        card.progress.setManaged(progress > 0);
    }

    private void addChartPoint(XYChart.Series<Number, Number> series, Double value, long sampleNumber) {
        if (value == null || value.isNaN() || value.isInfinite()) {
            return;
        }
        series.getData().add(new XYChart.Data<>(sampleNumber, Math.max(0, Math.min(100, value))));
        if (series.getData().size() > 60) {
            series.getData().remove(0);
        }
    }

    private Double readCpuUsage() {
        try {
            Object bean = ManagementFactory.getOperatingSystemMXBean();
            Class<?> platformBean = Class.forName("com.sun.management.OperatingSystemMXBean");
            if (!platformBean.isInstance(bean)) {
                return null;
            }
            Object value = platformBean.getMethod("getCpuLoad").invoke(bean);
            if (value instanceof Number number && number.doubleValue() >= 0) {
                return Math.min(100, number.doubleValue() * 100);
            }
        } catch (ReflectiveOperationException | LinkageError ex) {
            return null;
        }
        return null;
    }

    private long[] readMemoryUsage() {
        try {
            Object bean = ManagementFactory.getOperatingSystemMXBean();
            Class<?> platformBean = Class.forName("com.sun.management.OperatingSystemMXBean");
            if (platformBean.isInstance(bean)) {
                long total = readLongMetric(platformBean, bean, "getTotalMemorySize", "getTotalPhysicalMemorySize");
                long free = readLongMetric(platformBean, bean, "getFreeMemorySize", "getFreePhysicalMemorySize");
                if (total > 0 && free >= 0) {
                    return new long[] { total - free, total, 1 };
                }
            }
        } catch (ReflectiveOperationException | LinkageError ex) {
            // Fall back to the JVM heap when physical memory metrics are not exposed.
        }
        Runtime runtime = Runtime.getRuntime();
        long total = runtime.maxMemory();
        long used = runtime.totalMemory() - runtime.freeMemory();
        return new long[] { Math.max(0, used), total, 0 };
    }

    private long readLongMetric(Class<?> beanType, Object bean, String primaryName, String fallbackName)
            throws ReflectiveOperationException {
        try {
            Object value = beanType.getMethod(primaryName).invoke(bean);
            return value instanceof Number number ? number.longValue() : -1;
        } catch (NoSuchMethodException ex) {
            Object value = beanType.getMethod(fallbackName).invoke(bean);
            return value instanceof Number number ? number.longValue() : -1;
        }
    }

    private NetworkSnapshot readNetworkCounters() {
        Path networkStats = Path.of("/proc/net/dev");
        if (!Files.isReadable(networkStats)) {
            return null;
        }
        try {
            long received = 0;
            long sent = 0;
            for (String line : Files.readAllLines(networkStats)) {
                int separator = line.indexOf(':');
                if (separator < 0) {
                    continue;
                }
                String interfaceName = line.substring(0, separator).trim();
                if ("lo".equals(interfaceName)) {
                    continue;
                }
                String[] counters = line.substring(separator + 1).trim().split("\\s+");
                if (counters.length >= 9) {
                    received += Long.parseLong(counters[0]);
                    sent += Long.parseLong(counters[8]);
                }
            }
            return new NetworkSnapshot(received, sent);
        } catch (IOException | NumberFormatException ex) {
            return null;
        }
    }

    private String readProcessorModel() {
        String environmentModel = System.getenv("PROCESSOR_IDENTIFIER");
        if (environmentModel != null && !environmentModel.isBlank()) {
            return environmentModel;
        }
        Path cpuInfo = Path.of("/proc/cpuinfo");
        if (Files.isReadable(cpuInfo)) {
            try {
                for (String line : Files.readAllLines(cpuInfo)) {
                    int separator = line.indexOf(':');
                    if (separator > 0) {
                        String key = line.substring(0, separator).trim();
                        if ("model name".equalsIgnoreCase(key) || "hardware".equalsIgnoreCase(key)) {
                            return line.substring(separator + 1).trim();
                        }
                    }
                }
            } catch (IOException ex) {
                return "Unavailable: " + ex.getMessage();
            }
        }
        return "Unavailable on this platform";
    }

    private String readNetworkAdapters() {
        try {
            List<String> adapters = new ArrayList<>();
            var interfaces = NetworkInterface.getNetworkInterfaces();
            if (interfaces == null) {
                return "No network adapters found";
            }
            for (NetworkInterface networkInterface : Collections.list(interfaces)) {
                if (!networkInterface.isLoopback()) {
                    adapters.add(networkInterface.getDisplayName() + (networkInterface.isUp() ? " (up)" : " (down)"));
                }
            }
            return adapters.isEmpty() ? "No active network adapters found" : String.join(", ", adapters);
        } catch (SocketException ex) {
            return "Unavailable: " + ex.getMessage();
        }
    }

    private String formatPercent(double percent) {
        return String.format(Locale.ROOT, "%.1f%%", percent);
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        String[] units = { "KB", "MB", "GB", "TB", "PB" };
        double value = bytes;
        int unit = -1;
        do {
            value /= 1024;
            unit++;
        } while (value >= 1024 && unit < units.length - 1);
        return String.format(Locale.ROOT, "%.1f %s", value, units[unit]);
    }

    private String formatRate(double bytesPerSecond) {
        return formatBytes((long) bytesPerSecond) + "/s";
    }

    // ── Media
    // ─────────────────────────────────────────────────────────────────────
    private Node createMediaPlayer() {
        VBox p = new VBox(5);
        p.setStyle("-fx-background-color: #020617;");
        WebView w = new WebView();
        w.getEngine().load("https://www.youtube.com");
        VBox.setVgrow(w, Priority.ALWAYS);
        p.getChildren().add(w);
        return p;
    }

    // ── Paint (upgraded)
    // ──────────────────────────────────────────────────────────
    private Node createPaintApp() {
        Canvas canvas = new Canvas(800, 550);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        gc.setLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);

        // White background
        gc.setFill(Color.WHITE);
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());

        // State
        final Color[] brushColor = { Color.BLACK };
        final double[] brushSize = { 5 };
        final String[] brushMode = { "Pencil" };
        final double[] startX = { 0 }, startY = { 0 };
        final double[] previousX = { 0 }, previousY = { 0 };

        // ── Color palette ────────────────────────────────────────────────────
        String[] colorHex = {
                "#000000", "#ffffff", "#ef4444", "#f97316",
                "#eab308", "#22c55e", "#3b82f6", "#8b5cf6",
                "#ec4899", "#06b6d4", "#a16207", "#6b7280"
        };
        ComboBox<String> brushPicker = new ComboBox<>();
        brushPicker.getItems().addAll("Pencil", "Marker", "Spray", "Line",
                "Rectangle", "Ellipse", "Eraser");
        brushPicker.setValue(brushMode[0]);
        brushPicker.setPrefWidth(115);
        brushPicker.setOnAction(e -> brushMode[0] = brushPicker.getValue());

        HBox palette = new HBox(6);
        palette.setPadding(new Insets(6, 10, 6, 10));
        palette.setAlignment(Pos.CENTER_LEFT);
        palette.setStyle("-fx-background-color: #e2e8f0;");

        // Selected color indicator
        Rectangle selected = new Rectangle(28, 28);
        selected.setFill(brushColor[0]);
        selected.setStroke(Color.web("#334155"));
        selected.setStrokeWidth(2);
        selected.setArcWidth(4);
        selected.setArcHeight(4);
        palette.getChildren().add(selected);

        Separator sep1 = new Separator(Orientation.VERTICAL);
        palette.getChildren().add(sep1);

        for (String hex : colorHex) {
            Circle dot = new Circle(12);
            dot.setFill(Color.web(hex));
            dot.setStroke(Color.web("#94a3b8"));
            dot.setStrokeWidth(1.5);
            dot.setCursor(javafx.scene.Cursor.HAND);
            dot.setOnMouseClicked(e -> {
                brushColor[0] = Color.web(hex);
                selected.setFill(brushColor[0]);
                if (brushMode[0].equals("Eraser")) {
                    brushMode[0] = "Pencil";
                    brushPicker.setValue("Pencil");
                }
            });
            dot.hoverProperty().addListener((obs, oldV, newV) -> dot.setStrokeWidth(newV ? 3 : 1.5));
            palette.getChildren().add(dot);
        }

        Separator sep2 = new Separator(Orientation.VERTICAL);
        palette.getChildren().add(sep2);

        // Brush size slider
        Label sizeLabel = new Label();
        setTranslatedText(sizeLabel, "Size:");
        sizeLabel.setStyle("-fx-font-size: 11;");
        Slider sizeSlider = new Slider(1, 40, 5);
        sizeSlider.setPrefWidth(100);
        sizeSlider.valueProperty().addListener((obs, o, n) -> brushSize[0] = n.doubleValue());
        palette.getChildren().addAll(sizeLabel, sizeSlider);

        palette.getChildren().add(brushPicker);

        // Eraser button
        Button eraser = new Button();
        setTranslatedText(eraser, "Paint Eraser");
        eraser.setOnAction(e -> {
            brushColor[0] = Color.WHITE;
            selected.setFill(Color.WHITE);
            brushMode[0] = "Eraser";
            brushPicker.setValue("Eraser");
        });
        palette.getChildren().add(eraser);

        Button save = new Button("Save to Files");
        Label saveStatus = new Label();
        saveStatus.setStyle("-fx-text-fill: #166534; -fx-font-size: 11;");
        save.setOnAction(e -> {
            try {
                WritableImage image = new WritableImage((int) canvas.getWidth(), (int) canvas.getHeight());
                canvas.snapshot(null, image);
                Path directory = getPaintingsDirectory();
                Files.createDirectories(directory);

                long timestamp = System.currentTimeMillis();
                String filename = "drawing_" + timestamp + ".png";
                int suffix = 1;
                Path destination = directory.resolve(filename);
                while (virtualDisk.contains(filename) || Files.exists(destination)) {
                    filename = "drawing_" + timestamp + "_" + suffix++ + ".png";
                    destination = directory.resolve(filename);
                }
                writePng(image, destination);
                virtualDisk.add(filename);
                saveStatus.setStyle("-fx-text-fill: #166534; -fx-font-size: 11;");
                saveStatus.setText("Saved " + filename);
            } catch (IOException ex) {
                saveStatus.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 11;");
                saveStatus.setText("Save failed: " + ex.getMessage());
            }
        });
        // Clear button
        Button clear = new Button();
        setTranslatedText(clear, "Paint Clear");
        clear.setOnAction(e -> {
            gc.setFill(Color.WHITE);
            gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        });
        palette.getChildren().add(clear);

        // ── Drawing ──────────────────────────────────────────────────────────
        canvas.setOnMousePressed(e -> {
            startX[0] = previousX[0] = e.getX();
            startY[0] = previousY[0] = e.getY();
            if (brushMode[0].equals("Pencil") || brushMode[0].equals("Marker")
                    || brushMode[0].equals("Eraser")) {
                drawPaintStroke(gc, brushMode[0], brushColor[0], brushSize[0],
                        previousX[0], previousY[0], previousX[0], previousY[0]);
            } else if (brushMode[0].equals("Spray")) {
                sprayPaint(gc, brushColor[0], brushSize[0], previousX[0], previousY[0]);
            }
        });
        canvas.setOnMouseDragged(e -> {
            if (brushMode[0].equals("Pencil") || brushMode[0].equals("Marker")
                    || brushMode[0].equals("Eraser")) {
                drawPaintStroke(gc, brushMode[0], brushColor[0], brushSize[0],
                        previousX[0], previousY[0], e.getX(), e.getY());
            } else if (brushMode[0].equals("Spray")) {
                sprayPaint(gc, brushColor[0], brushSize[0], e.getX(), e.getY());
            }
            previousX[0] = e.getX();
            previousY[0] = e.getY();
        });
        canvas.setOnMouseReleased(e -> {
            gc.setStroke(brushColor[0]);
            gc.setLineWidth(brushSize[0]);
            if (brushMode[0].equals("Line")) {
                gc.strokeLine(startX[0], startY[0], e.getX(), e.getY());
            } else if (brushMode[0].equals("Rectangle")) {
                gc.strokeRect(Math.min(startX[0], e.getX()), Math.min(startY[0], e.getY()),
                        Math.abs(e.getX() - startX[0]), Math.abs(e.getY() - startY[0]));
            } else if (brushMode[0].equals("Ellipse")) {
                gc.strokeOval(Math.min(startX[0], e.getX()), Math.min(startY[0], e.getY()),
                        Math.abs(e.getX() - startX[0]), Math.abs(e.getY() - startY[0]));
            }
        });

        ScrollPane paletteScroll = new ScrollPane(palette);
        paletteScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        paletteScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        paletteScroll.setFitToHeight(true);
        paletteScroll.setPrefViewportHeight(52);
        paletteScroll.setMinHeight(52);

        ScrollPane scroll = new ScrollPane(canvas);
        scroll.setFitToWidth(false);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        boolean[] resizingCanvas = { false };
        scroll.viewportBoundsProperty().addListener((obs, oldBounds, newBounds) -> {
            double width = newBounds.getWidth();
            double height = newBounds.getHeight();
            if (resizingCanvas[0] || width <= 0 || height <= 0
                    || (Math.abs(canvas.getWidth() - width) < 0.5
                            && Math.abs(canvas.getHeight() - height) < 0.5)) {
                return;
            }

            resizingCanvas[0] = true;
            try {
                WritableImage previousCanvas = new WritableImage(
                        (int) Math.ceil(canvas.getWidth()), (int) Math.ceil(canvas.getHeight()));
                canvas.snapshot(null, previousCanvas);
                canvas.setWidth(width);
                canvas.setHeight(height);
                gc.setFill(Color.WHITE);
                gc.fillRect(0, 0, width, height);
                gc.drawImage(previousCanvas, 0, 0, width, height);
            } finally {
                resizingCanvas[0] = false;
            }
        });
        HBox saveRow = new HBox(8, save, saveStatus);
        saveRow.setAlignment(Pos.CENTER_LEFT);
        saveRow.setPadding(new Insets(4, 10, 4, 10));

        VBox root = new VBox(paletteScroll, saveRow, scroll);
        root.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return root;
    }

    private void drawPaintStroke(GraphicsContext gc, String mode, Color color, double size,
            double fromX, double fromY, double toX, double toY) {
        gc.setStroke(color);
        gc.setLineWidth(mode.equals("Marker") ? size * 2 : size);
        gc.setGlobalAlpha(mode.equals("Marker") ? 0.35 : 1);
        gc.strokeLine(fromX, fromY, toX, toY);
        gc.setGlobalAlpha(1);
    }

    private void sprayPaint(GraphicsContext gc, Color color, double size, double x, double y) {
        Random random = new Random();
        gc.setFill(color);
        double radius = size * 1.5;
        int dotCount = Math.max(12, (int) size * 2);
        for (int i = 0; i < dotCount; i++) {
            double dx = (random.nextDouble() * 2 - 1) * radius;
            double dy = (random.nextDouble() * 2 - 1) * radius;
            if (dx * dx + dy * dy <= radius * radius) {
                double dotSize = 1 + random.nextDouble() * 1.5;
                gc.fillOval(x + dx, y + dy, dotSize, dotSize);
            }
        }
    }

    private void writePng(WritableImage image, Path destination) throws IOException {
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        try (DataOutputStream output = new DataOutputStream(Files.newOutputStream(destination))) {
            output.write(new byte[] { (byte) 137, 80, 78, 71, 13, 10, 26, 10 });

            ByteArrayOutputStream headerBytes = new ByteArrayOutputStream();
            try (DataOutputStream header = new DataOutputStream(headerBytes)) {
                header.writeInt(width);
                header.writeInt(height);
                header.writeByte(8);
                header.writeByte(6);
                header.writeByte(0);
                header.writeByte(0);
                header.writeByte(0);
            }
            writePngChunk(output, "IHDR", headerBytes.toByteArray());

            ByteArrayOutputStream compressedBytes = new ByteArrayOutputStream();
            try (DataOutputStream pixels = new DataOutputStream(
                    new DeflaterOutputStream(compressedBytes))) {
                var reader = image.getPixelReader();
                for (int y = 0; y < height; y++) {
                    pixels.writeByte(0);
                    for (int x = 0; x < width; x++) {
                        int argb = reader.getArgb(x, y);
                        pixels.writeByte((argb >> 16) & 0xff);
                        pixels.writeByte((argb >> 8) & 0xff);
                        pixels.writeByte(argb & 0xff);
                        pixels.writeByte((argb >>> 24) & 0xff);
                    }
                }
            }
            writePngChunk(output, "IDAT", compressedBytes.toByteArray());
            writePngChunk(output, "IEND", new byte[0]);
        }
    }

    private void writePngChunk(DataOutputStream output, String type, byte[] data) throws IOException {
        byte[] typeBytes = type.getBytes(StandardCharsets.US_ASCII);
        CRC32 crc = new CRC32();
        crc.update(typeBytes);
        crc.update(data);
        output.writeInt(data.length);
        output.write(typeBytes);
        output.write(data);
        output.writeInt((int) crc.getValue());
    }

    // ── Notepad with Save ────────────────────────────────────────────────────────
    private Node createNotepad() {
        return createNotepadFor(null, "");
    }

    private Node createNotepadFor(String existingFilename, String initialContent) {
        TextArea ta = new TextArea(initialContent);
        ta.getProperties().put(TRANSLATION_PROPERTY, "Start typing...");
        ta.setPromptText(tr("Start typing..."));
        ta.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 13;");

        // Track the current filename so re-saves update the same entry
        final String[] currentFilename = { existingFilename };

        Button saveBtn = new Button();
        setTranslatedText(saveBtn, "Save Button");
        Label status = new Label("");
        status.setStyle("-fx-text-fill: #22c55e; -fx-font-size: 11;");

        saveBtn.setOnAction(e -> {
            if (currentFilename[0] == null) {
                // New file — generate a name
                currentFilename[0] = "note_" + System.currentTimeMillis() + ".txt";
                virtualDisk.add(currentFilename[0]);
            }
            // Persist the content
            virtualDiskContents.put(currentFilename[0], ta.getText());
            status.getProperties().put(SAVED_FILENAME_PROPERTY, currentFilename[0]);
            status.setText(tr("Saved as ") + currentFilename[0]);
            Thread t = new Thread(() -> {
                try {
                    Thread.sleep(3000);
                } catch (Exception ignored) {
                }
                Platform.runLater(() -> {
                    status.getProperties().remove(SAVED_FILENAME_PROPERTY);
                    status.setText("");
                });
            });
            t.setDaemon(true);
            t.start();
        });

        HBox toolbar = new HBox(10, saveBtn, status);
        toolbar.setPadding(new Insets(6, 10, 6, 10));
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setStyle("-fx-background-color: #f1f5f9; -fx-border-color: #cbd5e1; -fx-border-width: 0 0 1 0;");

        VBox box = new VBox(toolbar, ta);
        VBox.setVgrow(ta, Priority.ALWAYS);
        return box;
    }

    // ── Theme Picker (NEW) ───────────────────────────────────────────────────────
    private Node createThemeApp() {
        VBox box = new VBox(20);
        box.setPadding(new Insets(30));
        box.setAlignment(Pos.TOP_LEFT);
        box.setStyle("-fx-background-color: " + currentTheme.bg + ";");

        Label title = new Label();
        setTranslatedText(title, "Theme title");
        title.setStyle("-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: " + currentTheme.accent + ";");

        ToggleGroup group = new ToggleGroup();
        VBox buttons = new VBox(12);

        for (Theme t : Theme.values()) {
            RadioButton rb = new RadioButton();
            String themeKey = switch (t) {
                case DARK -> "Dark Theme";
                case LIGHT -> "Light Theme";
                case DRACULA -> "Dracula Theme";
                case SOLARIZED -> "Solar Theme";
            };
            setTranslatedText(rb, themeKey);
            rb.setToggleGroup(group);
            rb.setSelected(t == currentTheme);
            rb.setUserData(t);

            // Mini preview swatch
            HBox swatch = new HBox(4);
            for (String col : new String[] { t.bg, t.surface, t.border, t.accent, t.text }) {
                Rectangle r = new Rectangle(18, 18);
                r.setFill(Color.web(col));
                r.setArcWidth(4);
                r.setArcHeight(4);
                swatch.getChildren().add(r);
            }

            HBox row = new HBox(15, rb, swatch);
            row.setAlignment(Pos.CENTER_LEFT);
            buttons.getChildren().add(row);
        }

        Button applyBtn = new Button();
        setTranslatedText(applyBtn, "Apply Theme");
        applyBtn.setStyle("-fx-background-color: " + currentTheme.accent
                + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 8; -fx-padding: 8 20;");
        applyBtn.setOnAction(e -> {
            Toggle sel = group.getSelectedToggle();
            if (sel != null) {
                Theme chosen = (Theme) sel.getUserData();
                applyTheme(chosen);
                // Refresh the box style to match new theme
                box.setStyle("-fx-background-color: " + chosen.bg + ";");
                title.setStyle("-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: " + chosen.accent + ";");
                applyTextScaleToUpdatedStyle(title);
                applyBtn.setStyle("-fx-background-color: " + chosen.accent
                        + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 8; -fx-padding: 8 20;");
            }
        });

        box.getChildren().addAll(title, buttons, applyBtn);
        return box;
    }

    // ── File Manager ─────────────────────────────────────────────────────────────
    private Node createFileManager() {
        VBox container = new VBox();
        container.setStyle("-fx-background-color: #0f172b;");

        // Toolbar
        Label hint = new Label();
        setTranslatedText(hint, "Double-click a file to open it");
        hint.setStyle("-fx-text-fill: #475569; -fx-font-size: 11; -fx-padding: 6 10;");

        ListView<String> lv = new ListView<>();
        lv.setItems(virtualDisk);
        lv.setStyle("-fx-control-inner-background: #1e293b; -fx-text-fill: #362222;");
        VBox.setVgrow(lv, Priority.ALWAYS);

        // Status bar at bottom
        Label status = new Label("");
        status.setStyle("-fx-text-fill: #64748b; -fx-font-size: 11; -fx-padding: 4 10;");

        lv.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                String file = lv.getSelectionModel().getSelectedItem();
                if (file == null)
                    return;
                openFile(file);
                status.getProperties().remove("hyos.selectedFile");
                status.getProperties().put("hyos.openedFile", file);
                status.setText(tr("Opened: ") + file);
            } else if (e.getClickCount() == 1) {
                String file = lv.getSelectionModel().getSelectedItem();
                if (file != null) {
                    status.getProperties().remove("hyos.openedFile");
                    status.getProperties().put("hyos.selectedFile", file);
                    status.setText(file + "  —  " + getFileMeta(file));
                }
            }
        });

        container.getChildren().addAll(hint, lv, status);
        return container;
    }

    /** Returns a fake metadata string for display in the status bar */
    private String getFileMeta(String filename) {
        if (filename.endsWith(".sys"))
            return tr("System file  •  Read-only");
        if (filename.endsWith(".cfg"))
            return tr("Configuration  •  Text");
        if (filename.endsWith(".tmp"))
            return tr("Temporary file  •  Cache");
        if (filename.endsWith(".txt"))
            return tr("Plain text  •  Editable");
        if (filename.endsWith(".png"))
            return tr("Image  •  PNG");
        return tr("File");
    }

    /** Decides how to open a file based on its extension */
    private void openFile(String filename) {
        if (filename.endsWith(".png")) {
            Path imagePath = getPaintingsDirectory().resolve(filename);
            if (!Files.isRegularFile(imagePath)) {
                new Alert(Alert.AlertType.ERROR, "Image file is missing: " + filename).show();
                return;
            }
            Image savedImage = new Image(imagePath.toUri().toString(), false);
            if (savedImage.isError()) {
                new Alert(Alert.AlertType.ERROR, "Could not open image: " + filename).show();
                return;
            }
            ImageView image = new ImageView(savedImage);
            image.setPreserveRatio(true);
            image.setFitWidth(800);
            image.setFitHeight(550);
            StackPane imagePane = new StackPane(image);
            imagePane.setStyle("-fx-background-color: #e2e8f0;");
            spawnWindow(filename, imagePane);

        } else if (filename.endsWith(".txt")) {
            // Load saved content (empty string if never saved via notepad)
            String content = virtualDiskContents.getOrDefault(filename, "");
            spawnWindow("📝 " + filename, createNotepadFor(filename, content));

        } else if (filename.endsWith(".cfg")) {
            // Open as read-only terminal-style viewer
            TextArea ta = new TextArea("# " + filename
                    + "\n\n[system]\nversion=10.2\nuser=admin\ntheme=dark\n\n[network]\ndns=8.8.8.8\nproxy=none");
            ta.setEditable(false);
            ta.setStyle(
                    "-fx-control-inner-background: #0a0a0a; -fx-text-fill: #22c55e; -fx-font-family: 'Consolas', monospace;");
            spawnWindow("⚙️ " + filename, ta);

        } else if (filename.endsWith(".sys")) {
            // Kernel / system files — show a warning viewer
            TextArea ta = new TextArea("⚠️  SYSTEM FILE — DO NOT MODIFY\n\n" + filename
                    + "\nKernel module: hyOS Core 10.2\nStatus: LOADED\nChecksum: 0xABCDEF01");
            ta.setEditable(false);
            ta.setStyle(
                    "-fx-control-inner-background: #1a0000; -fx-text-fill: #fca5a5; -fx-font-family: 'Consolas', monospace;");
            spawnWindow("🔒 " + filename, ta);

        } else if (filename.endsWith(".tmp")) {
            // Cache files — hex-dump style
            TextArea ta = new TextArea(
                    "BINARY CACHE FILE\n\n00000000  4D 65 64 69 61 20 43 61  63 68 65 20 76 31 2E 30\n00000010  2E 30 00 00 00 00 00 00  00 00 00 00 00 00 00 00\n\n[EOF]");
            ta.setEditable(false);
            ta.setStyle(
                    "-fx-control-inner-background: #0a0f1a; -fx-text-fill: #38bdf8; -fx-font-family: 'Consolas', monospace;");
            spawnWindow("🗃 " + filename, ta);

        } else {
            // Generic: show an info dialog
            TextArea ta = new TextArea("Cannot preview this file type.\n\nFilename: " + filename);
            ta.setEditable(false);
            ta.setStyle(
                    "-fx-control-inner-background: #1e293b; -fx-text-fill: #94a3b8; -fx-font-family: 'Consolas', monospace;");
            spawnWindow("❓ " + filename, ta);
        }
    }

    // ── Login screen
    // ──────────────────────────────────────────────────────────────
    private void createLoginScreen() {
        loginScreen = new VBox(20);
        loginScreen.setAlignment(Pos.CENTER);
        loginTitle = new Label("hyOS APEX");
        loginPassword = new PasswordField();
        loginButton = new Button(tr("LOG IN"));

        loginPassword.setMaxWidth(220);
        loginPassword.setPromptText(tr("Password"));
        loginButton.setOnAction(e -> {
            if (loginPassword.getText().equals(loginPasswordValue)) {
                loginScreen.setVisible(false);
                desktop.setVisible(true);
                dock.setVisible(true);
            }
        });

        loginScreen.getChildren().addAll(loginTitle, loginPassword, loginButton);
        updateLoginScreenTheme();
    }

    // ── Clock
    // ─────────────────────────────────────────────────────────────────────
    private void startClockUpdate() {
        clockTimeline = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), event -> updateClockDisplay()));
        clockTimeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
        clockTimeline.play();
        updateClockDisplay();
    }

    private void updateClockDisplay() {
        ZonedDateTime now = ZonedDateTime.now(clockTimeZone);
        systemClock.setText(now.format(DateTimeFormatter.ofPattern("HH:mm")));
        if (dateTimeDetails != null) {
            dateTimeDetails.setText(now.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy"))
                    + "\n" + now.format(DateTimeFormatter.ofPattern("h:mm:ss a z")));
        }
    }

    private void showClockPanel() {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Date & time");
        dialog.initOwner(root.getScene().getWindow());
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        dateTimeDetails = new Label();
        dateTimeDetails.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
        ComboBox<ZoneId> timeZonePicker = new ComboBox<>();
        timeZonePicker.getItems().setAll(ZoneId.getAvailableZoneIds().stream()
                .sorted()
                .map(ZoneId::of)
                .toList());
        timeZonePicker.setValue(clockTimeZone);
        timeZonePicker.setMaxWidth(Double.MAX_VALUE);
        timeZonePicker.setOnAction(event -> {
            clockTimeZone = timeZonePicker.getValue();
            updateClockDisplay();
        });

        Spinner<Integer> durationPicker = new Spinner<>(1, 180, 25);
        durationPicker.setEditable(true);
        focusTimerDisplay = new Label();
        focusTimerDisplay.setStyle("-fx-font-family: monospace; -fx-font-size: 20px; -fx-font-weight: bold;");
        Button startButton = new Button("Start");
        Button pauseButton = new Button("Pause");
        Button resetButton = new Button("Reset");
        startButton.setOnAction(event -> {
            if (focusSecondsRemaining <= 0) {
                focusSecondsRemaining = durationPicker.getValue() * 60L;
            }
            if (focusTimeline == null) {
                focusTimeline = new javafx.animation.Timeline(
                        new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), tick -> {
                            if (focusSecondsRemaining > 0) {
                                focusSecondsRemaining--;
                            }
                            updateFocusTimerDisplay();
                            if (focusSecondsRemaining == 0) {
                                focusTimeline.stop();
                                new Alert(Alert.AlertType.INFORMATION, "Focus session complete.").show();
                            }
                        }));
                focusTimeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
            }
            focusTimeline.play();
            updateFocusTimerDisplay();
        });
        pauseButton.setOnAction(event -> {
            if (focusTimeline != null) {
                focusTimeline.pause();
            }
        });
        resetButton.setOnAction(event -> {
            if (focusTimeline != null) {
                focusTimeline.stop();
                focusTimeline = null;
            }
            focusSecondsRemaining = 0;
            focusTimerDisplay.setText(formatTimerDuration(durationPicker.getValue() * 60L));
        });
        durationPicker.valueProperty().addListener((observable, oldValue, newValue) -> {
            if (focusSecondsRemaining == 0 && focusTimerDisplay != null) {
                focusTimerDisplay.setText(formatTimerDuration(newValue * 60L));
            }
        });
        focusTimerDisplay.setText(formatTimerDuration(
                focusSecondsRemaining > 0 ? focusSecondsRemaining : durationPicker.getValue() * 60L));

        VBox content = new VBox(10,
                new Label("Current date and time"),
                dateTimeDetails,
                new Label("Time zone"),
                timeZonePicker,
                new Separator(),
                new Label("Focus mode"),
                new Label("Set a duration in minutes, then start the countdown."),
                durationPicker,
                focusTimerDisplay,
                new HBox(8, startButton, pauseButton, resetButton));
        content.setPadding(new Insets(10));
        content.setMinWidth(300);
        dialog.getDialogPane().setContent(content);
        dialog.setOnHidden(event -> {
            dateTimeDetails = null;
            focusTimerDisplay = null;
        });
        updateClockDisplay();
        dialog.show();
    }

    private void updateFocusTimerDisplay() {
        if (focusTimerDisplay != null) {
            focusTimerDisplay.setText(formatTimerDuration(focusSecondsRemaining));
        }
    }

    private String formatTimerDuration(long seconds) {
        return String.format("%02d:%02d", seconds / 60, seconds % 60);
    }

    // ── Browser
    // ───────────────────────────────────────────────────────────────────
    private Node createWebBrowser(String url) {
        VBox v = new VBox();
        WebView w = new WebView();
        WebEngine engine = w.getEngine();
        WebHistory history = engine.getHistory();

        Button back = new Button("←");
        back.setTooltip(new Tooltip(tr("Back")));
        Button forward = new Button("→");
        forward.setTooltip(new Tooltip(tr("Forward")));
        Button refresh = new Button("⟳");
        refresh.setTooltip(new Tooltip(tr("Refresh")));
        TextField addressBar = new TextField();
        addressBar.setPromptText(tr("Enter a URL or search term"));
        addressBar.setText(url);
        HBox.setHgrow(addressBar, Priority.ALWAYS);
        Button go = new Button(tr("Go"));
        Label status = new Label();
        HBox toolbar = new HBox(6, back, forward, refresh, addressBar, go);
        toolbar.setAlignment(Pos.CENTER);
        toolbar.setPadding(new Insets(8));

        Runnable navigate = () -> {
            String input = addressBar.getText().trim();
            if (input.isEmpty()) {
                return;
            }

            String destination;
            if (input.matches("(?i)^https?://.*")) {
                destination = input;
            } else if (!input.matches(".*\\s+.*")
                    && (input.contains(".") || input.equalsIgnoreCase("localhost")
                            || input.startsWith("localhost:") || input.startsWith("localhost/"))) {
                destination = "https://" + input;
            } else {
                destination = "https://www.google.com/search?q="
                        + URLEncoder.encode(input, StandardCharsets.UTF_8);
            }
            engine.load(destination);
        };

        back.setOnAction(e -> history.go(-1));
        forward.setOnAction(e -> history.go(1));
        refresh.setOnAction(e -> engine.reload());
        go.setOnAction(e -> navigate.run());
        addressBar.setOnAction(e -> navigate.run());

        Runnable updateHistoryButtons = () -> {
            int currentIndex = history.getCurrentIndex();
            back.setDisable(currentIndex <= 0);
            forward.setDisable(currentIndex < 0 || currentIndex >= history.getEntries().size() - 1);
        };
        history.currentIndexProperty().addListener((obs, oldIndex, newIndex) -> updateHistoryButtons.run());
        history.getEntries().addListener((ListChangeListener<WebHistory.Entry>)
                change -> updateHistoryButtons.run());
        engine.locationProperty().addListener((obs, oldLocation, newLocation) -> {
            if (newLocation != null && !newLocation.isEmpty()) {
                addressBar.setText(newLocation);
            }
        });
        engine.getLoadWorker().stateProperty().addListener((obs, oldState, newState) -> {
            switch (newState) {
                case SCHEDULED, RUNNING -> status.setText(tr("Loading..."));
                case SUCCEEDED -> status.setText(tr("Page loaded"));
                case FAILED, CANCELLED -> status.setText(tr("Unable to load page. Check your connection or URL."));
                default -> {
                }
            }
            updateHistoryButtons.run();
        });

        navigate.run();
        VBox.setVgrow(w, Priority.ALWAYS);
        VBox.setVgrow(status, Priority.NEVER);
        status.setPadding(new Insets(0, 8, 6, 8));
        v.getChildren().addAll(toolbar, w, status);
        return v;
    }

    // ── Helpers
    // ───────────────────────────────────────────────────────────────────
    private VBox createLauncher(String icon, String name, Runnable action) {
        Button b = new Button(icon);
        b.setPrefWidth(38);
        b.setPrefHeight(38);
        b.setMinWidth(35);
        b.setMinHeight(35);
        b.setMaxWidth(42);
        b.setMaxHeight(42);
        b.setTooltip(new Tooltip(name));
        b.setStyle("-fx-font-size: 18; -fx-background-color: transparent; -fx-cursor: hand; -fx-text-fill: white; -fx-padding: 0; -fx-background-radius: 50; -fx-border-color: transparent; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        b.setOnAction(e -> action.run());
        b.hoverProperty().addListener((obs, wasHover, isHover) -> {
            if (isHover) {
                b.setStyle("-fx-font-size: 18; -fx-background-color: rgba(255,255,255,0.08); -fx-cursor: hand; -fx-text-fill: white; -fx-padding: 0; -fx-background-radius: 50; -fx-border-color: transparent; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
            } else {
                b.setStyle("-fx-font-size: 18; -fx-background-color: transparent; -fx-cursor: hand; -fx-text-fill: white; -fx-padding: 0; -fx-background-radius: 50; -fx-border-color: transparent; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
            }
        });
        Rectangle activeBar = new Rectangle(18, 3, Color.web(currentTheme.accent));
        Circle minimizedDot = new Circle(3, Color.web(currentTheme.accent));
        activeBar.setVisible(false);
        minimizedDot.setVisible(false);
        StackPane indicator = new StackPane(activeBar, minimizedDot);
        indicator.setMinHeight(5);
        indicator.setPrefHeight(5);
        VBox launcher = new VBox(1, b, indicator);
        launcher.setAlignment(Pos.CENTER);
        launcher.getProperties().put(LAUNCHER_NAME_PROPERTY, name);
        return launcher;
    }

    private void updateWindowIndicators() {
        if (dockItems == null) {
            return;
        }

        for (Node node : dockItems.getChildren()) {
            if (!(node instanceof VBox launcher)
                    || !(launcher.getProperties().get(LAUNCHER_NAME_PROPERTY) instanceof String name)
                    || launcher.getChildren().size() < 2
                    || !(launcher.getChildren().get(1) instanceof StackPane indicator)) {
                continue;
            }

            boolean open = false;
            boolean minimized = false;
            for (HyWindow window : appWindows) {
                if (matchesLauncher(window.title, name)) {
                    if (desktop.getChildren().contains(window)) {
                        open = true;
                    } else {
                        minimized = true;
                    }
                }
            }

            indicator.getChildren().get(0).setVisible(open);
            indicator.getChildren().get(1).setVisible(!open && minimized);
        }
    }

    private boolean matchesLauncher(String windowTitle, String launcherName) {
        if (windowTitle.equals(launcherName)) {
            return true;
        }
        return launcherName.equals(tr("Browser"))
                && (windowTitle.equals("Web Browser") || windowTitle.equals("Browser"));
    }

    private Button createStartButton() {
        Button start = new Button(tr("Start"));
        start.setPrefWidth(70);
        start.setPrefHeight(38);
        start.setStyle("-fx-font-size: 13; -fx-background-color: rgba(255,255,255,0.08); -fx-cursor: hand; -fx-text-fill: white; -fx-border-color: white; -fx-border-radius: 10; -fx-background-radius: 10; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
        start.hoverProperty().addListener((obs, wasHover, isHover) -> {
            if (isHover) {
                start.setStyle("-fx-font-size: 13; -fx-background-color: rgba(255,255,255,0.16); -fx-cursor: hand; -fx-text-fill: white; -fx-border-color: white; -fx-border-radius: 10; -fx-background-radius: 10; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
            } else {
                start.setStyle("-fx-font-size: 13; -fx-background-color: rgba(255,255,255,0.08); -fx-cursor: hand; -fx-text-fill: white; -fx-border-color: white; -fx-border-radius: 10; -fx-background-radius: 10; -fx-focus-color: transparent; -fx-faint-focus-color: transparent;");
            }
        });
        start.setOnAction(e -> showStartMenu(start));
        return start;
    }

    private void showStartMenu(Node owner) {
        ContextMenu menu = new ContextMenu();
        MenuItem lockItem = new MenuItem(tr("Lock Screen"));
        MenuItem shutdownItem = new MenuItem(tr("Shutdown"));
        MenuItem settingsItem = new MenuItem(tr("Settings"));

        lockItem.setOnAction(e -> lockScreen());
        shutdownItem.setOnAction(e -> Platform.exit());
        settingsItem.setOnAction(e -> spawnWindow("Settings", createSettingsApp()));

        menu.getItems().addAll(lockItem, settingsItem, new SeparatorMenuItem(), shutdownItem);
        menu.show(owner, Side.BOTTOM, 0, 4);
    }

    private void lockScreen() {
        isRoot = false;
        updateLoginScreenTheme();
        loginPassword.clear();
        loginScreen.setVisible(true);
        desktop.setVisible(false);
        dock.setVisible(false);
    }

    private Node createSettingsApp() {
        VBox settings = new VBox(14);
        settings.setPadding(new Insets(20));
        settings.setStyle("-fx-background-color: " + currentTheme.surface + ";");

        Label title = new Label(tr("hyOS Settings"));
        title.setStyle("-fx-text-fill: " + currentTheme.accent + "; -fx-font-size: 18; -fx-font-weight: bold;");

        Label help = new Label(tr("Settings help"));
        help.setWrapText(true);
        help.setStyle("-fx-text-fill: " + currentTheme.text + "; -fx-font-size: 13;");

        Label desktopIconsTitle = new Label(tr("Desktop icons"));
        desktopIconsTitle.setStyle("-fx-text-fill: " + currentTheme.accent + "; -fx-font-size: 15; -fx-font-weight: bold;");
        Label desktopIconsHelp = new Label(tr("Desktop icons help"));
        desktopIconsHelp.setWrapText(true);
        desktopIconsHelp.setStyle("-fx-text-fill: " + currentTheme.text + ";");
        FlowPane desktopIconOptions = new FlowPane(10, 8);
        Map<String, CheckBox> desktopIconCheckboxes = new HashMap<>();
        for (String appId : getDesktopAppChoices()) {
            CheckBox iconOption = new CheckBox();
            setTranslatedText(iconOption, getDesktopAppNameKey(appId));
            iconOption.setStyle("-fx-text-fill: " + currentTheme.text + ";");
            iconOption.setSelected(desktopIconApps.contains(appId));
            iconOption.setDisable(STORE_APP_IDS.contains(appId) && !installedApps.contains(appId));
            iconOption.setOnAction(e -> {
                if (iconOption.isSelected()) {
                    desktopIconApps.add(appId);
                } else {
                    desktopIconApps.remove(appId);
                }
                updateDesktopIcons();
            });
            desktopIconCheckboxes.put(appId, iconOption);
            desktopIconOptions.getChildren().add(iconOption);
        }
        desktopIconOptions.getProperties().put(DESKTOP_ICON_OPTIONS_PROPERTY, desktopIconCheckboxes);

        Label performanceTitle = new Label(tr("Performance"));
        performanceTitle.setStyle("-fx-text-fill: " + currentTheme.accent + "; -fx-font-size: 15; -fx-font-weight: bold;");
        Label performanceHelp = new Label(tr("Performance help"));
        performanceHelp.setWrapText(true);
        performanceHelp.setStyle("-fx-text-fill: " + currentTheme.text + ";");
        CheckBox performanceModeBox = new CheckBox(tr("Performance mode"));
        performanceModeBox.setSelected(performanceMode);
        performanceModeBox.setStyle("-fx-text-fill: " + currentTheme.text + ";");
        performanceModeBox.selectedProperty().addListener((obs, oldValue, enabled) -> {
            performanceMode = enabled;
            applyWindowVisualEffects();
        });

        Label accessibilityTitle = new Label(tr("Accessibility"));
        accessibilityTitle.setStyle("-fx-text-fill: " + currentTheme.accent + "; -fx-font-size: 15; -fx-font-weight: bold;");

        Label textSizeLabel = new Label(tr("Text size"));
        textSizeLabel.setStyle("-fx-text-fill: " + currentTheme.text + ";");
        Slider textSize = new Slider(1.0, 1.75, textScale);
        textSize.setBlockIncrement(0.25);
        textSize.setMajorTickUnit(0.25);
        textSize.setSnapToTicks(true);
        textSize.setShowTickLabels(false);
        textSize.valueProperty().addListener((obs, oldValue, value) -> {
            textScale = value.doubleValue();
            applyAccessibility();
        });

        CheckBox highContrastBox = new CheckBox(tr("High contrast"));
        highContrastBox.setSelected(highContrast);
        highContrastBox.setStyle("-fx-text-fill: " + currentTheme.text + ";");
        highContrastBox.selectedProperty().addListener((obs, oldValue, selected) -> {
            highContrast = selected;
            applyAccessibility();
        });

        CheckBox reducedMotionBox = new CheckBox(tr("Reduce motion"));
        reducedMotionBox.setSelected(reducedMotion);
        reducedMotionBox.setStyle("-fx-text-fill: " + currentTheme.text + ";");
        reducedMotionBox.selectedProperty().addListener((obs, oldValue, selected) -> {
            reducedMotion = selected;
            applyWindowVisualEffects();
        });

        Button lockBtn = new Button(tr("Lock Screen"));
        lockBtn.setStyle("-fx-background-color: #334155; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 8; -fx-padding: 10 14;");
        lockBtn.setOnAction(e -> lockScreen());

        Label languageLabel = new Label(tr("Language"));
        languageLabel.setStyle("-fx-text-fill: " + currentTheme.text + ";");
        ComboBox<Language> languageBox = new ComboBox<>();
        languageBox.getItems().addAll(Language.values());
        languageBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Language item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.label);
            }
        });
        languageBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Language item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.label);
            }
        });
        languageBox.setValue(currentLanguage);
        languageBox.valueProperty().addListener((obs, oldValue, language) -> {
            if (language != null) {
                currentLanguage = language;
                title.setText(tr("hyOS Settings"));
                help.setText(tr("Settings help"));
                desktopIconsTitle.setText(tr("Desktop icons"));
                desktopIconsHelp.setText(tr("Desktop icons help"));
                performanceTitle.setText(tr("Performance"));
                performanceHelp.setText(tr("Performance help"));
                performanceModeBox.setText(tr("Performance mode"));
                accessibilityTitle.setText(tr("Accessibility"));
                textSizeLabel.setText(tr("Text size"));
                highContrastBox.setText(tr("High contrast"));
                reducedMotionBox.setText(tr("Reduce motion"));
                languageLabel.setText(tr("Language"));
                lockBtn.setText(tr("Lock Screen"));
                refreshLauncher();
                refreshOpenWindows();
                if (loginTitle != null) {
                    loginButton.setText(tr("LOG IN"));
                    loginPassword.setPromptText(tr("Password"));
                }
            }
        });

        HBox textSizeRow = new HBox(10, textSizeLabel, textSize);
        textSizeRow.setAlignment(Pos.CENTER_LEFT);
        HBox languageRow = new HBox(10, languageLabel, languageBox);
        languageRow.setAlignment(Pos.CENTER_LEFT);

        settings.getChildren().addAll(
                title, help,
                desktopIconsTitle, desktopIconsHelp, desktopIconOptions,
                new Separator(),
                performanceTitle, performanceHelp, performanceModeBox,
                new Separator(),
                accessibilityTitle, textSizeRow, highContrastBox, reducedMotionBox, languageRow,
                lockBtn);
        return settings;
    }

    private void updateLoginScreenTheme() {
        loginScreen.setStyle("-fx-background-color: " + currentTheme.bg + ";");
        loginTitle.setStyle("-fx-text-fill: " + currentTheme.accent + "; -fx-font-size: 24; -fx-font-weight: bold;");
        loginPassword.setStyle("-fx-prompt-text-fill: #94a3b8; -fx-text-fill: " + currentTheme.text + "; -fx-background-color: " + currentTheme.surface + "; -fx-background-radius: 8; -fx-border-color: " + currentTheme.border + "; -fx-border-radius: 8; -fx-padding: 10;");
        loginButton.setStyle("-fx-background-color: " + currentTheme.accent + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 8; -fx-padding: 10 20;");
    }

    private void spawnSnake() {
        if (showExistingWindow("Snake")) {
            return;
        }
        HyWindow win = new HyWindow("Snake", createSnakeGame());
        appWindows.add(win);
        desktop.getChildren().add(win);
        applyTextScale(win);
        win.toFront();
        updateWindowIndicators();
        // Maximize after layout pass so desktop dimensions are known
        Platform.runLater(() -> {
            win.setLayoutX(0);
            win.setLayoutY(0);
            win.setPrefSize(desktop.getWidth(), desktop.getHeight());
        });
    }

    private void spawnWindow(String title, Node content) {
        if (showExistingWindow(title)) {
            return;
        }
        HyWindow win = new HyWindow(title, content);
        appWindows.add(win);
        desktop.getChildren().add(win);
        applyTextScale(win);
        win.toFront();
        updateWindowIndicators();
    }

    private boolean showExistingWindow(String title) {
        for (HyWindow window : appWindows) {
            if (window.title.equals(title)) {
                if (!desktop.getChildren().contains(window)) {
                    desktop.getChildren().add(window);
                }
                window.toFront();
                updateWindowIndicators();
                return true;
            }
        }
        return false;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
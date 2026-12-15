package com.uxplima.jobs.adapter.inbound.gui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.jobs.adapter.outbound.config.JobWriter;
import com.uxplima.jobs.application.message.Keys;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.domain.CurveShape;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.uxmlib.gui.GuiText;
import com.uxplima.uxmlib.gui.input.InputRequest;
import com.uxplima.uxmlib.gui.style.Lore;
import com.uxplima.uxmlib.gui.style.Tiles;
import com.uxplima.uxmlib.menu.EditorSpec;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.property.CatalogTextPrompt;
import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.EnumProperty;
import com.uxplima.uxmlib.menu.property.ListProperty;
import com.uxplima.uxmlib.menu.property.ListPropertyLayout;
import com.uxplima.uxmlib.menu.property.ListPropertyText;
import com.uxplima.uxmlib.menu.property.NumberProperty;
import com.uxplima.uxmlib.menu.property.TextProperty;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class JobEditor {

    public static final String MENU = "editor";

    private static final String INPUT_KEY = "editor.text-field";

    private static final String VALUE_LINE = Keys.MENU_EDITOR_VALUE.defaultTemplate();

    private static final String SOURCE_JOBS = "jobs:editor-list";
    private static final String ACTION_PROPERTIES = "jobs:editor-properties";
    private static final String ACTION_NEW = "jobs:editor-new";
    private static final String PLACEHOLDER_NAME = "editor_job";
    private static final String PLACEHOLDER_TILE = "tile_editor_job";

    private static final String HEADER = "header";

    private static final List<String> SHAPES = List.of("geometric", "linear");

    public record Row(Job job) {}

    public record View(List<Row> rows) {

        public View {
            rows = List.copyOf(rows);
        }
    }

    private final Windows windows;
    private final Menus menus;
    private final Messages messages;
    private final Styler styler;
    private final JobCatalogue catalogue;
    private final JobWriter writer;
    private final CatalogTextPrompt prompt;
    private final GuiText guiWords;
    private final Path dataFolder;
    private final Runnable contentChanged;
    private final Scheduler scheduler;

    public JobEditor(
            MenuBindings bindings,
            Windows windows,
            Menus menus,
            Messages messages,
            Styler styler,
            JobCatalogue catalogue,
            JobWriter writer,
            CatalogTextPrompt prompt,
            GuiText guiWords,
            Path dataFolder,
            Runnable contentChanged,
            Scheduler scheduler) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.menus = Objects.requireNonNull(menus, "menus");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.writer = Objects.requireNonNull(writer, "writer");
        this.prompt = Objects.requireNonNull(prompt, "prompt");
        this.guiWords = Objects.requireNonNull(guiWords, "guiWords");
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.contentChanged = Objects.requireNonNull(contentChanged, "contentChanged");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(bindings, "bindings");

        bindings.list(SOURCE_JOBS, context -> context.subject(View.class).rows());
        bindings.action(ACTION_PROPERTIES, context -> openProperties(context.player(), idOf(context)));
        bindings.action(ACTION_NEW, this::askForANewJob);
        bindings.placeholder(PLACEHOLDER_NAME, this::name);
        bindings.placeholder(PLACEHOLDER_TILE, this::tile);
    }

    public void open(Player player) {
        Objects.requireNonNull(player, "player");
        scheduler.async(() -> {
            List<Row> rows = new ArrayList<>();
            for (Job job : catalogue.all()) {
                rows.add(new Row(job));
            }
            scheduler.entity(player, () -> windows.open(player, MENU, new View(rows)));
        });
    }

    public void openProperties(Player player, JobId id) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(id, "id");
        menus.openEditor(player, specFor(id), id);
    }

    private EditorSpec specFor(JobId id) {
        return EditorSpec.builder()
                .layout(EditorLayouts.jobEditor(dataFolder))
                .title((viewer, subject) -> Text.mini(styler.apply(
                        found(id).map(one -> one.nameIn(languageOf(viewer))).orElseGet(id::value),
                        messages.localeOf(viewer))))
                .valueLore(VALUE_LINE)
                .blocks(
                        Keys.MENU_EDITOR_JOB_CRUMB.path(),
                        Keys.MENU_LORE_DESCRIPTION.path(),
                        Keys.MENU_EDITOR_DESCRIPTION.path(),
                        Keys.MENU_LORE_DETAILS.path(),
                        Keys.MENU_EDITOR_ACTION.path())
                .backName(Keys.MENU_BUTTON_BACK.path())
                .properties(subject -> propertiesOf(id))
                .onBack(this::open)
                .onDelete(
                        Keys.MENU_EDITOR_DELETE.path(),
                        Keys.MENU_EDITOR_DELETE_CONFIRM.path(),
                        (viewer, subject) -> delete(viewer, id))
                .build();
    }

    private List<EditableProperty> propertiesOf(JobId id) {
        List<EditableProperty> properties = new ArrayList<>();
        addFace(id, properties);
        addCurve(id, properties);
        addCap(id, properties);
        addTrade(id, properties);
        addEntry(id, properties);
        return List.copyOf(properties);
    }

    private void addFace(JobId id, List<EditableProperty> properties) {
        properties.add(text(
                id, Keys.MENU_EDITOR_NAME, Material.NAME_TAG, "name.default", one -> one.nameIn(Job.DEFAULT_LANGUAGE)));
        properties.add(text(
                id,
                Keys.MENU_EDITOR_DESCRIPTION_LINE,
                Material.WRITABLE_BOOK,
                "description.default",
                one -> one.descriptionIn(Job.DEFAULT_LANGUAGE)));
        properties.add(text(id, Keys.MENU_EDITOR_ICON, Material.ITEM_FRAME, "icon", Job::icon));
    }

    private void addCurve(JobId id, List<EditableProperty> properties) {
        properties.add(
                pick(id, Keys.MENU_EDITOR_CURVE_SHAPE, Material.EXPERIENCE_BOTTLE, "curve.shape", JobEditor::shapeOf));
        properties.add(number(
                id,
                Keys.MENU_EDITOR_CURVE_BASE,
                Material.EXPERIENCE_BOTTLE,
                "curve.base",
                1,
                1_000_000,
                one -> Math.round(baseOf(one))));
        properties.add(number(
                id,
                Keys.MENU_EDITOR_CURVE_FACTOR,
                Material.AMETHYST_SHARD,
                "curve.factor-hundredths",
                100,
                1_000,
                one -> Math.round(factorOf(one) * 100)));
        properties.add(number(
                id,
                Keys.MENU_EDITOR_MAX_LEVEL,
                Material.LADDER,
                "curve.maximum-level",
                1,
                10_000,
                one -> one.curve().maximumLevel()));
    }

    private void addCap(JobId id, List<EditableProperty> properties) {
        properties.add(number(
                id,
                Keys.MENU_EDITOR_LEVEL_CAP,
                Material.IRON_BARS,
                "level-cap.default",
                1,
                10_000,
                one -> Math.round(one.levelCap().fallback())));
        properties.add(text(
                id,
                Keys.MENU_EDITOR_LEVEL_CAP_NODE,
                Material.NAME_TAG,
                "level-cap.node",
                one -> one.levelCap().prefix()));
    }

    private void addTrade(JobId id, List<EditableProperty> properties) {
        properties.add(number(id, Keys.MENU_EDITOR_SEATS, Material.OAK_SIGN, "seats", 0, 10_000, Job::seats));
        properties.add(text(id, Keys.MENU_EDITOR_PAID_IN, Material.GOLD_INGOT, "currency", Job::currency));
        properties.add(text(
                id,
                Keys.MENU_EDITOR_JOIN_COST,
                Material.EMERALD,
                "join-cost",
                one -> one.joinCost().source()));
        properties.add(text(
                id,
                Keys.MENU_EDITOR_LEAVE_COST,
                Material.REDSTONE,
                "leave-cost.default",
                one -> one.leaveCost().fallback().source()));
    }

    private void addEntry(JobId id, List<EditableProperty> properties) {
        properties.add(lines(
                id,
                Keys.MENU_EDITOR_REQUIREMENTS,
                Material.PAPER,
                "requirements",
                one -> List.copyOf(one.requirements())));
    }

    private static String shapeOf(Job job) {
        return job.curve().shape() instanceof CurveShape.Linear ? "linear" : "geometric";
    }

    private static double baseOf(Job job) {
        return job.curve().shape() instanceof CurveShape.Linear linear
                ? linear.base()
                : ((CurveShape.Geometric) job.curve().shape()).base();
    }

    private static double factorOf(Job job) {
        return job.curve().shape() instanceof CurveShape.Geometric geometric ? geometric.factor() : 1.0;
    }

    private TextProperty text(JobId id, Keys label, Material icon, String path, Function<Job, String> current) {
        return new TextProperty(
                INPUT_KEY,
                label.path(),
                label.path(),
                icon,
                () -> found(id).map(current).orElse(""),
                written -> Optional.of(written.strip()),
                written -> save(id, Map.of(path, written)),
                prompt,
                scheduler);
    }

    private NumberProperty number(
            JobId id,
            Keys label,
            Material icon,
            String path,
            long min,
            long max,
            java.util.function.ToLongFunction<Job> current) {
        boolean hundredths = path.endsWith("-hundredths");
        String written = hundredths ? path.substring(0, path.length() - "-hundredths".length()) : path;
        return new NumberProperty(
                label.path(),
                icon,
                () -> found(id).map(current::applyAsLong).orElse(min),
                1,
                10,
                min,
                max,
                value -> save(id, Map.of(written, hundredths ? value / 100d : value)),
                scheduler);
    }

    private EnumProperty<String> pick(JobId id, Keys label, Material icon, String path, Function<Job, String> current) {
        return new EnumProperty<>(
                label.path(),
                Keys.MENU_EDITOR_PICK.path(),
                icon,
                guiWords,
                SHAPES,
                () -> found(id).map(current).orElse(SHAPES.get(0)),
                (viewer, option) -> option,
                option -> save(id, Map.of(path, option)),
                pickerLayout().entryIcon(),
                pickerLayout().fillerIcon(),
                pickerLayout().entrySlots(),
                pickerLayout().rows(),
                scheduler);
    }

    private ListProperty lines(JobId id, Keys label, Material icon, String path, Function<Job, List<String>> current) {
        return new ListProperty(
                INPUT_KEY,
                label.path(),
                icon,
                guiWords,
                () -> styler.theme(),
                () -> found(id).map(current).orElse(List.of()),
                written -> save(id, Map.of(path, List.copyOf(written))),
                listText(),
                pickerLayout(),
                prompt,
                scheduler);
    }

    private ListPropertyLayout pickerLayout() {
        return EditorLayouts.listSubMenu(dataFolder);
    }

    private static ListPropertyText listText() {
        return new ListPropertyText(
                Keys.MENU_EDITOR_LIST_TITLE.path(),
                Keys.MENU_EDITOR_LIST_ENTRY.path(),
                Keys.MENU_EDITOR_LIST_HINTS.path(),
                Keys.MENU_EDITOR_LIST_ADD.path(),
                Keys.MENU_EDITOR_LIST_ADD_PROMPT.path(),
                Keys.MENU_EDITOR_LIST_EDIT_PROMPT.path(),
                Keys.MENU_EDITOR_LIST_REMOVE_CONFIRM.path(),
                Keys.MENU_BUTTON_BACK.path(),
                Keys.MENU_EDITOR_LIST_EMPTY.path(),
                Keys.MENU_EDITOR_ACTION_LIST.path());
    }

    private void save(JobId id, Map<String, Object> values) {
        if (writer.write(id, values)) {
            contentChanged.run();
        }
    }

    private void askForANewJob(MenuActionContext context) {
        Player player = context.player();
        prompt.prompt(
                player,
                InputRequest.of(INPUT_KEY, Keys.MENU_EDITOR_NEW.path()),
                written -> create(player, written),
                () -> open(player));
    }

    private void create(Player player, String written) {
        Optional<JobId> accepted = asIdentifier(written);
        if (accepted.isEmpty()) {
            messages.send(player, Keys.EDITOR_BAD_ID, Text.placeholder("input", written));
            scheduler.entity(player, () -> open(player));
            return;
        }
        JobId id = accepted.get();
        scheduler.async(() -> {
            boolean made = writer.create(id);
            if (made) {
                contentChanged.run();
            }
            scheduler.entity(player, () -> {
                messages.send(
                        player, made ? Keys.EDITOR_CREATED : Keys.EDITOR_EXISTS, Text.placeholder("name", id.value()));
                openProperties(player, id);
            });
        });
    }

    private void delete(Player player, JobId id) {
        scheduler.async(() -> {
            boolean gone = writer.delete(id);
            if (gone) {
                contentChanged.run();
            }
            scheduler.entity(player, () -> {
                messages.send(
                        player, gone ? Keys.EDITOR_DELETED : Keys.EDITOR_UNKNOWN, Text.placeholder("name", id.value()));
                open(player);
            });
        });
    }

    private static Optional<JobId> asIdentifier(String written) {
        try {
            return Optional.of(new JobId(written.strip().toLowerCase(Locale.ROOT)));
        } catch (IllegalArgumentException refused) {
            return Optional.empty();
        }
    }

    private Optional<Job> found(JobId id) {
        return catalogue.byId(id);
    }

    private String name(MenuContext context) {
        return row(context).job().nameIn(languageOf(context.viewer()));
    }

    private String tile(MenuContext context) {
        Player viewer = context.viewer();
        Job job = row(context).job();
        Locale locale = messages.localeOf(viewer);
        Component title = Text.mini(styler.apply(job.nameIn(languageOf(viewer)), locale));
        Component lore = Lore.of(styler.theme())
                .crumb(messages.render(viewer, Keys.MENU_EDITOR_CRUMB))
                .description(
                        messages.render(viewer, Keys.MENU_LORE_DESCRIPTION),
                        messages.render(viewer, Keys.MENU_EDITOR_DESCRIPTION))
                .details(messages.render(viewer, Keys.MENU_LORE_DETAILS))
                .row(
                        messages.render(viewer, Keys.MENU_EDITOR_ID_LABEL),
                        Text.mini(job.id().value()))
                .row(
                        messages.render(viewer, Keys.MENU_EDITOR_LEVELS_LABEL),
                        Text.mini(String.valueOf(job.curve().maximumLevel())))
                .row(
                        messages.render(viewer, Keys.MENU_EDITOR_ROWS_LABEL),
                        Text.mini(String.valueOf(job.prices().all().size())))
                .action(messages.render(viewer, Keys.MENU_EDITOR_ACTION_EDIT))
                .build();
        int slot = context.slot();
        return Text.serialize(
                slot < 0
                        ? Tiles.titled(styler.theme(), title, lore, HEADER)
                        : Tiles.titled(styler.theme(), title, lore, slot));
    }

    private String languageOf(Player player) {
        return messages.localeOf(player).toLanguageTag().toLowerCase(Locale.ROOT);
    }

    private static JobId idOf(MenuActionContext context) {
        return row(context.context()).job().id();
    }

    private static Row row(MenuContext context) {
        return context.entry(Row.class);
    }
}

package com.otakuhub.controller;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import com.otakuhub.model.AiringInfo;
import com.otakuhub.model.Anime;
import com.otakuhub.model.ListEntry;
import com.otakuhub.model.ListStatus;
import com.otakuhub.model.MyList;
import com.otakuhub.navigation.Navigator;
import com.otakuhub.service.AnimeService;
import com.otakuhub.service.MyListStore;
import com.otakuhub.util.NewEpisode;

/** The My list section: one tab per status, cards with progress, +1 and "New episode". */
public class MyListController {

    private static final System.Logger LOGGER = System.getLogger(MyListController.class.getName());

    private static final Map<ListStatus, String> EMPTY_TEXT = Map.of(
            ListStatus.WATCHING, "Nothing in progress. Open an anime and add it to your list.",
            ListStatus.PLAN_TO_WATCH, "No anime planned yet. Add some from their pages.",
            ListStatus.COMPLETED, "No completed anime yet.",
            ListStatus.DROPPED, "No dropped anime.");

    @FXML private VBox page;
    @FXML private Label warningLabel;
    @FXML private HBox tabs;
    @FXML private Label emptyLabel;
    @FXML private FlowPane grid;

    private final MyList myList = MyListStore.shared();
    private final AnimeService animeService = new AnimeService();
    private final Map<ListStatus, ToggleButton> tabButtons = new EnumMap<>(ListStatus.class);
    private final Runnable listListener = this::render;

    // Aired episodes by anime id, from the last check; empty offline
    private Map<Integer, AiringInfo> airing = new HashMap<>();
    private Task<Map<Integer, AiringInfo>> airingTask;
    private ListStatus current = ListStatus.WATCHING;
    private Navigator navigator;

    public void setNavigator(Navigator navigator) {
        this.navigator = navigator;
    }

    @FXML
    public void initialize() {

        ToggleGroup group = new ToggleGroup();
        for (ListStatus status : ListStatus.values()) {
            ToggleButton tab = new ToggleButton();
            tab.setToggleGroup(group);
            tab.getStyleClass().add("mylist-tab");
            tab.setOnAction(e -> {
                current = status;
                render();
            });
            tabButtons.put(status, tab);
            tabs.getChildren().add(tab);
        }

        String warning = MyListStore.sharedWarning();
        if (warning != null) {
            warningLabel.setText(warning);
            warningLabel.setVisible(true);
            warningLabel.setManaged(true);
        }

        // Follow the list and check new episodes only while the section is on screen
        page.sceneProperty().addListener((obs, oldScene, newScene) -> {
            myList.removeListener(listListener);
            if (newScene != null) {
                myList.addListener(listListener);
                render();
                checkNewEpisodes();
            } else if (airingTask != null) {
                airingTask.cancel(true);
            }
        });

        render();
    }

    private void render() {

        for (ListStatus status : ListStatus.values()) {
            ToggleButton tab = tabButtons.get(status);
            tab.setText(status.label() + "  " + myList.count(status));
            tab.setSelected(status == current);
        }

        List<ListEntry> entries = myList.byStatus(current);
        grid.getChildren().clear();
        for (ListEntry entry : entries) {
            grid.getChildren().add(tile(entry));
        }

        emptyLabel.setText(EMPTY_TEXT.get(current));
        emptyLabel.setVisible(entries.isEmpty());
        emptyLabel.setManaged(entries.isEmpty());
    }

    private VBox tile(ListEntry entry) {

        Anime anime = new Anime(entry.animeId(), entry.title(), entry.imageUrl(), 0);
        VBox tile = new VBox(8, AnimeCards.create(anime, navigator));
        tile.getStyleClass().add("mylist-tile");

        if (entry.status() == ListStatus.PLAN_TO_WATCH) {
            return tile;
        }

        Label progress = new Label("Ep " + entry.progress()
                + (entry.totalEpisodes() > 0 ? " / " + entry.totalEpisodes() : ""));
        progress.getStyleClass().add("mylist-progress");

        HBox row = new HBox(8, progress);
        row.setAlignment(Pos.CENTER_LEFT);

        if (entry.status() == ListStatus.WATCHING) {
            Region spacer = new Region();
            HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
            Button plus = new Button("+1");
            plus.getStyleClass().addAll("progress-btn", "progress-plus");
            plus.setOnAction(e -> myList.increment(entry.animeId()));
            row.getChildren().addAll(spacer, plus);

            AiringInfo info = airing.get(entry.animeId());
            if (info != null && NewEpisode.hasNew(info.airedEpisodes(), entry.progress())) {
                Label badge = new Label("New episode");
                badge.getStyleClass().add("mylist-new");
                tile.getChildren().add(badge);
            }
        }

        tile.getChildren().add(1, row);
        return tile;
    }

    // One request for all series in progress; offline, the badges are simply absent
    private void checkNewEpisodes() {

        List<Integer> ids = myList.byStatus(ListStatus.WATCHING).stream().map(ListEntry::animeId).toList();
        if (ids.isEmpty()) {
            return;
        }
        if (airingTask != null) {
            airingTask.cancel(true);
        }

        Task<Map<Integer, AiringInfo>> task = new Task<>() {
            @Override
            protected Map<Integer, AiringInfo> call() throws Exception {
                return animeService.getAiringInfo(ids);
            }
        };

        task.setOnSucceeded(e -> {
            airing = new HashMap<>(task.getValue());
            airing.forEach((id, info) -> myList.updateTotal(id, info.totalEpisodes()));
            render();
        });
        task.setOnFailed(e -> LOGGER.log(System.Logger.Level.WARNING,
                "Could not check new episodes", task.getException()));

        airingTask = task;
        Thread thread = new Thread(task, "new-episode-check");
        thread.setDaemon(true);
        thread.start();
    }
}

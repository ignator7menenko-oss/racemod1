package com.racemod.client;

import com.racemod.Net;
import com.racemod.PlayerData;
import com.racemod.Quests;
import com.racemod.RaceLogic;
import com.racemod.Races;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Меню на клавише K: раса, дерево прокачки, задания и счетчик ОП. */
public class RaceScreen extends Screen {
    private static int tab = 0;
    private static final int WIDTH = 300;
    private static final int WHITE = 0xFFFFFFFF, GRAY = 0xFFAAAAAA, GREEN = 0xFF55FF55, GOLD = 0xFFFFAA00;

    public RaceScreen() {
        super(Component.literal("Расы"));
    }

    void refresh() {
        rebuildWidgets();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int left() { return width / 2 - WIDTH / 2; }

    private int top() { return Math.max(4, height / 2 - 118); }

    @Override
    protected void init() {
        Net.State s = RaceModClient.state;
        if (s == null) return;
        String[] tabs = {"Дерево", "Задания", "Расы"};
        for (int i = 0; i < tabs.length; i++) {
            int index = i;
            Button button = Button.builder(Component.literal(tabs[i]), b -> {
                tab = index;
                rebuildWidgets();
            }).bounds(left() + i * 101, top() + 26, 98, 18).build();
            button.active = tab != i;
            addRenderableWidget(button);
        }
        if (tab == 0) initTree(s);
        if (tab == 2) initRaces(s);
    }

    private void initTree(Net.State s) {
        Races.Race race = Races.byId(s.race());
        if (race == null) return;
        for (int i = 0; i < race.nodes().size() && i < s.ranks().size(); i++) {
            int index = i;
            Races.Node node = race.nodes().get(i);
            int rank = s.ranks().get(i);
            boolean full = rank >= node.maxRank();
            String label = full ? "Макс." : "Купить: " + node.costs()[rank];
            Button button = Button.builder(Component.literal(label), b -> RaceModClient.send(Net.BUY, index))
                    .bounds(left() + WIDTH - 80, top() + 66 + i * 22, 80, 18).build();
            button.active = !full && s.earned() - s.spent() >= node.costs()[rank];
            addRenderableWidget(button);
        }
    }

    private void initRaces(Net.State s) {
        PlayerData d = new PlayerData();
        d.tier = s.tier();
        d.race = s.race();
        d.spent = s.spent();
        d.free = s.free();
        for (int i = 0; i < Races.ALL.size(); i++) {
            int index = i;
            Races.Race race = Races.ALL.get(i);
            int column = race.tier() - 1;
            int row = i % 3;
            Button button = Button.builder(Component.literal(race.name()), b -> RaceModClient.send(Net.CHOOSE, index))
                    .bounds(left() + column * 101, top() + 80 + row * 24, 98, 20).build();
            button.active = RaceLogic.canChoose(d, race);
            addRenderableWidget(button);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        Net.State s = RaceModClient.state;
        if (s == null) {
            g.drawString(font, "Загрузка...", left(), top(), WHITE, true);
            return;
        }
        Races.Race race = Races.byId(s.race());
        String name = race == null ? "не выбрана" : race.name();
        g.drawString(font, "Раса: " + name + "   Уровень: " + s.tier(), left(), top(), GOLD, true);
        g.drawString(font, "Свободно ОП: " + (s.earned() - s.spent()) + "   Заработано: " + s.earned() + "/100"
                + "   Потрачено: " + s.spent() + "/" + Races.threshold(s.tier()), left(), top() + 12, WHITE, true);

        if (tab == 0) {
            if (race == null) {
                g.drawString(font, "Сначала выбери расу на вкладке \"Расы\"", left(), top() + 54, GRAY, true);
                return;
            }
            for (int i = 0; i < race.nodes().size() && i < s.ranks().size(); i++) {
                Races.Node node = race.nodes().get(i);
                int rank = s.ranks().get(i);
                String next = rank < node.maxRank() ? " -> " + node.show(rank + 1) : "";
                g.drawString(font, node.name() + ": " + node.show(rank) + next, left(), top() + 71 + i * 22, WHITE, true);
            }
        } else if (tab == 1) {
            var quests = Quests.of(s.tier());
            for (int i = 0; i < quests.size() && i < s.progress().size(); i++) {
                Quests.Quest q = quests.get(i);
                int done = s.progress().get(i);
                int color = done >= q.goal() ? GREEN : WHITE;
                int y = top() + 52 + i * 14;
                g.drawString(font, q.name() + " " + done + "/" + q.goal(), left(), y, color, true);
                g.drawString(font, q.op() + " ОП", left() + WIDTH - 36, y, color, true);
            }
        } else {
            for (int i = 0; i < 3; i++) {
                g.drawString(font, "Уровень " + (i + 1), left() + i * 101, top() + 66, GRAY, true);
            }
            String hint = s.free() ? "Свободная смена рас открыта"
                    : s.race().isEmpty() ? "Выбери расу 1-го уровня"
                    : s.tier() < 3 ? "Следующий уровень: потрать " + Races.threshold(s.tier()) + " ОП"
                    : "Выполни все задания, чтобы менять расы";
            g.drawString(font, hint, left(), top() + 158, GRAY, true);
        }
    }
}

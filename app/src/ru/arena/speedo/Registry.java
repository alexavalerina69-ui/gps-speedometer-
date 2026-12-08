package ru.arena.speedo;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/** All available interfaces (20 completely different speedometers). */
public final class Registry {
    private Registry() { }

    public static final class Entry {
        public final String id;
        public final String title;
        public final String description;
        public final int index;
        Entry(String id, String title, String description, int index) {
            this.id = id; this.title = title; this.description = description; this.index = index;
        }
    }

    private static final Entry[] ENTRIES = {
        new Entry("neon", "Neon Gauge", "Классическая неоновая стрелка с подсветкой шкалы", 1),
        new Entry("rocket", "Космолёт", "Прицел и телеметрия звездолёта: скорость как вектор тяги", 2),
        new Entry("gridpulse", "Grid Pulse", "Шкала-эквалайзер: сетка столбиков скорости", 3),
        new Entry("terminal", "Терминал", "Всё текстом: ASCII-шкала и лог телеметрии", 4),
        new Entry("radar", "Радар", "Круговой радар с разверткой и отметкой цели", 5),
        new Entry("minimal", "Минимал", "Только цифры. Ничего лишнего", 6),
        new Entry("orbit", "Орбита", "Планеты на орбитах: чем быстрее — тем ближе к ядру", 7),
        new Entry("splitflap", "Табло", "Аэропортовое табло с перекидными цифрами", 8),
        new Entry("gauge270", "Классика 270°", "Толстая дуга с крупными делениями и цифрами", 9),
        new Entry("retro88", "Ретро 88", "Тёплая приборка старого авто: латунь и стрелка", 10),
        new Entry("spectrum", "Спектр", "Горизонтальная шкала со спектральным градиентом", 11),
        new Entry("compass", "Компас", "Кольцо сторон света, курс и цифровой HUD", 12),
        new Entry("tacho", "Тахиметр", "Шкала меняет цвет с ростом скорости", 13),
        new Entry("ocean", "Океан", "Волны поднимаются вместе со скоростью", 14),
        new Entry("particle", "Частицы", "Кольцо из частиц, разгоняющихся со скоростью", 15),
        new Entry("brutal", "Брутализм", "Гигантские цифры и красные полосы. Стиль плаката", 16),
        new Entry("stacked", "Столбцы", "Вертикальные сегменты заполняют экран по мере разгона", 17),
        new Entry("cyber", "Кибер-Худ", "Hex-панели, рамки и куча мелкой телеметрии", 18),
        new Entry("analog", "Парный аналог", "Две стрелки: скорость и средняя скорость", 19),
        new Entry("runway", "Взлётка", "Полоса с разметкой, убегающей под ноги", 20),
    };

    public static List<Entry> list() {
        List<Entry> out = new ArrayList<Entry>();
        for (Entry e : ENTRIES) out.add(e);
        return out;
    }

    public static Entry entry(String id) {
        for (Entry e : ENTRIES) if (e.id.equals(id)) return e;
        return ENTRIES[0];
    }

    public static Dial create(Context c, String id) {
        Dial d;
        if ("rocket".equals(id)) d = new Dials1.SpaceRocket(c);
        else if ("gridpulse".equals(id)) d = new Dials1.GridPulse(c);
        else if ("terminal".equals(id)) d = new Dials1.Terminal(c);
        else if ("radar".equals(id)) d = new Dials1.Radar(c);
        else if ("minimal".equals(id)) d = new Dials1.Minimal(c);
        else if ("orbit".equals(id)) d = new Dials1.Orbit(c);
        else if ("splitflap".equals(id)) d = new Dials2.SplitFlap(c);
        else if ("gauge270".equals(id)) d = new Dials2.Gauge270(c);
        else if ("retro88".equals(id)) d = new Dials2.Retro88(c);
        else if ("spectrum".equals(id)) d = new Dials2.SpectrumBar(c);
        else if ("compass".equals(id)) d = new Dials2.Compass(c);
        else if ("tacho".equals(id)) d = new Dials2.TachoDynamic(c);
        else if ("ocean".equals(id)) d = new Dials2.OceanWave(c);
        else if ("particle".equals(id)) d = new Dials3.ParticleRing(c);
        else if ("brutal".equals(id)) d = new Dials3.Brutalist(c);
        else if ("stacked".equals(id)) d = new Dials3.StackedBars(c);
        else if ("cyber".equals(id)) d = new Dials3.CyberHud(c);
        else if ("analog".equals(id)) d = new Dials3.AnalogDual(c);
        else if ("runway".equals(id)) d = new Dials3.Runway(c);
        else d = new Dials1.NeonGauge(c);
        return d;
    }
}

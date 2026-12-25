package com.twohearts.romantic;

/** Все взаимодействия. duration = 0 означает «пока кто-то не прекратит». */
public enum Action {
    KISS("Чмокнуть в носик", 36, Kind.STANDING),
    HUG("Обняться", 60, Kind.STANDING),
    HUG_BACK("Обнять со спины", 80, Kind.STANDING),
    HUG_LONG("Долгие объятия", 200, Kind.STANDING),
    HOLD_HANDS("Взять за ручку", 0, Kind.HANDS),
    CARRY("Взять на ручки", 0, Kind.CARRY),
    CARRY_BRIDAL("Как невесту", 0, Kind.CARRY),
    SIT_TOGETHER("Сесть рядом", 0, Kind.SEATED),
    LEAN("Прислониться к плечу", 0, Kind.SEATED),
    TEA("Выпить какао", 120, Kind.SEATED),
    SLEEP("Уснуть на плече", 0, Kind.SEATED),
    WISH("Загадать желание", 80, Kind.STANDING),
    SIT("Сесть на землю", 0, Kind.SOLO);

    public enum Kind { STANDING, HANDS, CARRY, SEATED, SOLO }

    public final String title;
    public final int duration;
    public final Kind kind;

    Action(String title, int duration, Kind kind) {
        this.title = title;
        this.duration = duration;
        this.kind = kind;
    }

    public static Action byId(int id) {
        return id >= 0 && id < values().length ? values()[id] : null;
    }
}

package com.campusgrid.observer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ScheduleEventManager {
    private static final ScheduleEventManager INSTANCE = new ScheduleEventManager();
    private final List<ScheduleObserver> observers = new CopyOnWriteArrayList<>();

    private ScheduleEventManager() {}

    public static ScheduleEventManager getInstance() {
        return INSTANCE;
    }

    public void addObserver(ScheduleObserver observer) {
        observers.add(observer);
    }

    public void removeObserver(ScheduleObserver observer) {
        observers.remove(observer);
    }

    public void notifyScheduleChanged() {
        for (ScheduleObserver observer : observers) {
            observer.onScheduleChanged();
        }
    }
}
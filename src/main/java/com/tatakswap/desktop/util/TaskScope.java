package com.tatakswap.desktop.util;

import javafx.concurrent.Task;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class TaskScope {
    private final Map<Task<?>, String> tasks = new ConcurrentHashMap<>();

    public void submit(String name, Runnable operation) {
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                operation.run();
                return null;
            }
        };
        tasks.put(task, name);
        task.setOnSucceeded(event -> tasks.remove(task));
        task.setOnCancelled(event -> tasks.remove(task));
        task.setOnFailed(event -> {
            tasks.remove(task);
            Throwable error = task.getException();
            Thread.UncaughtExceptionHandler handler = Thread.getDefaultUncaughtExceptionHandler();
            if (handler != null) {
                handler.uncaughtException(Thread.currentThread(), error);
            } else {
                error.printStackTrace();
            }
        });
        Thread worker = new Thread(task, name);
        worker.setDaemon(true);
        worker.start();
    }

    public void cancelAll() {
        tasks.keySet().forEach(task -> task.cancel(true));
        tasks.clear();
    }

    public void cancel(String name) {
        tasks.forEach((task, taskName) -> {
            if (taskName.equals(name) && task.cancel(true)) tasks.remove(task);
        });
    }
}

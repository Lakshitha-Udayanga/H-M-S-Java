package com.hms.util;

import javax.swing.SwingWorker;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class AsyncTask {
    private AsyncTask() {}

    public static <T> void run(Supplier<T> backgroundWork, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return backgroundWork.get();
            }

            @Override
            protected void done() {
                try {
                    T result = get();
                    if (onSuccess != null) {
                        onSuccess.accept(result);
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    if (onError != null) onError.accept(ex);
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    if (onError != null) onError.accept(cause);
                }
            }
        }.execute();
    }

    public static void runVoid(Runnable backgroundWork, Runnable onSuccess, Consumer<Throwable> onError) {
        run(() -> {
            backgroundWork.run();
            return null;
        }, ignored -> {
            if (onSuccess != null) onSuccess.run();
        }, onError);
    }
}

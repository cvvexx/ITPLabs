package edu.course.lab08;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

/**
 * Учебный каркас: оба метода реализует студент в ЛР 8.
 */
public final class BatchProcessor<T, R> {

    public List<TaskResult<R>> processSequentially(
            List<T> inputs,
            TaskFunction<T, R> function
    ) {
        List<TaskResult<R>> results = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i++) {
            try {
                results.add(TaskResult.success(i, function.apply(inputs.get(i))));
            } catch (Exception e) {
                results.add(TaskResult.failure(i, e));
            }
        }

        return results;
    }

    public List<TaskResult<R>> processConcurrentlyWithFuture(
            List<T> inputs,
            TaskFunction<T, R> function,
            ExecutorService executor
    ) throws InterruptedException {
        List<Callable<TaskResult<R>>> tasks = new ArrayList<>();

        for (int i = 0; i < inputs.size(); i++) {
            final int index = i;
            final T input = inputs.get(i);
            tasks.add(() -> {
                try {
                    return TaskResult.success(index, function.apply(input));
                } catch (Exception e) {
                    return TaskResult.failure(index, e);
                }
            });
        }

        List<Future<TaskResult<R>>> futures = new ArrayList<>();
        for (Callable<TaskResult<R>> task : tasks) {
            futures.add(executor.submit(task));
        }

        List<TaskResult<R>> results = new ArrayList<>();
        for (int i = 0; i < futures.size(); i++) {
            try {
                results.add(futures.get(i).get());
            } catch (ExecutionException e) {
                results.add(TaskResult.failure(i, e));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw e;
            }
        }

        return results;
    }

    public List<TaskResult<R>> processConcurrentlyWithCompletableFuture(
            List<T> inputs,
            TaskFunction<T, R> function,
            ExecutorService executor
    ) throws InterruptedException {
        if (inputs.isEmpty()) {
            return List.of();
        }

        List<CompletableFuture<TaskResult<R>>> futures = IntStream.range(0, inputs.size())
                .mapToObj(
                        i -> CompletableFuture.supplyAsync(() -> {
                            try {
                                return TaskResult.success(i, function.apply(inputs.get(i)));
                            } catch (Exception e) {
                                return TaskResult.<R>failure(i, e);
                            }
                        }, executor)
                )
                .toList();

        CompletableFuture<Void> allOf = CompletableFuture.allOf(
                futures.toArray(new CompletableFuture[0])
        );

        try {
            allOf.get();
        } catch (ExecutionException ignored) {
            //...
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw e;
        }

        return futures.stream()
                .map(CompletableFuture::join)
                .toList();
    }
}

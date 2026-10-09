package edu.course.lab08;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CallableTestTest {

    @Test
    void testPreparatoryCallableTasks() throws ExecutionException, InterruptedException {
        Callable<Integer> task1 = () -> 10;
        Callable<Integer> task2 = () -> 20;
        Callable<Integer> task3 = () -> 30;

        List<Callable<Integer>> tasks = List.of(task1, task2, task3);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            List<Future<Integer>> futures = new ArrayList<>();
            for (Callable<Integer> task : tasks) {
                futures.add(executor.submit(task));
            }

            List<Integer> results = new ArrayList<>();
            for (Future<Integer> future : futures) {
                results.add(future.get());
            }

            assertEquals(List.of(10, 20, 30), results);
        } finally {
            executor.shutdown();
        }
    }
}
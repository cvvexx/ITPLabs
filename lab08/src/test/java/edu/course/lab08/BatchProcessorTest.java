package edu.course.lab08;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class BatchProcessorTest {

    private ExecutorService executor;
    private BatchProcessor<String, Integer> processor;

    @BeforeEach
    void setUp() {
        executor = Executors.newFixedThreadPool(4);
        processor = new BatchProcessor<>();
    }

    @AfterEach
    void tearDown() {
        if (executor != null && !executor.isShutdown()) {
            executor.shutdownNow();
        }
    }

    @Test
    void testEmptyInput() throws InterruptedException {
        List<String> inputs = Collections.emptyList();

        List<TaskResult<Integer>> results = processor.processConcurrentlyWithFuture(
                inputs, String::length, executor);

        assertTrue(results.isEmpty(), "Результат для пустого списка должен быть пустым");
    }

    @Test
    void testMultipleSuccessfulTasks() throws InterruptedException {
        List<String> inputs = List.of("java", "concurrency", "test");

        List<TaskResult<Integer>> results = processor.processConcurrentlyWithFuture(
                inputs, String::length, executor);

        assertEquals(3, results.size());
        assertEquals(4, results.get(0).value());
        assertEquals(11, results.get(1).value());
        assertEquals(4, results.get(2).value());
    }

    @Test
    void testOrderPreservationWithVaryingExecutionTime() throws InterruptedException {
        List<String> inputs = List.of("first", "second");
        CountDownLatch latch = new CountDownLatch(1);

        TaskFunction<String, Integer> delayedFunction = input -> {
            if (input.equals("first")) {
                latch.await();
            } else {
                latch.countDown();
            }
            return input.length();
        };

        List<TaskResult<Integer>> results = processor.processConcurrentlyWithFuture(
                inputs, delayedFunction, executor);

        assertEquals(2, results.size());
        assertEquals(0, results.get(0).index());
        assertEquals(5, results.get(0).value());

        assertEquals(1, results.get(1).index());
        assertEquals(6, results.get(1).value());
    }

    @Test
    void testSingleFailingTaskDoesNotRuinOthers() throws InterruptedException {
        List<String> inputs = List.of("10", "not-a-number", "30");

        List<TaskResult<Integer>> results = processor.processConcurrentlyWithFuture(
                inputs, Integer::parseInt, executor);

        assertEquals(3, results.size(), "Должны вернуться результаты для всех задач");

        assertEquals(10, results.get(0).value());

        assertNotNull(results.get(1).error(), "Вторая задача должна содержать ошибку");
        assertInstanceOf(NumberFormatException.class, results.get(1).error());

        assertEquals(30, results.get(2).value());
    }

    @Test
    void testInputListIsNotModified() throws InterruptedException {
        List<String> originalInputs = List.of("a", "bb", "ccc");
        List<String> inputsToProcess = new ArrayList<>(originalInputs);

        processor.processConcurrentlyWithFuture(inputsToProcess, String::length, executor);

        assertEquals(originalInputs, inputsToProcess, "Входной список не должен изменяться");
    }

    @Test
    void testExecutorLifetimeIsManagedByCaller() throws InterruptedException {
        List<String> inputs = List.of("test");

        processor.processConcurrentlyWithFuture(inputs, String::length, executor);

        assertFalse(executor.isShutdown(), "BatchProcessor не должен вызывать shutdown() у переданного ему executor'а");
    }
}
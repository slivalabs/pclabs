import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Пример использования {@link Promise}.
 *
 * <p>Promise — одноразовое обещание значения: один (или несколько) потоков ждут
 * результата через {@code get()}, а поток-производитель публикует его через
 * {@code complete(value)}. После публикации значение больше не меняется, а все
 * ожидающие (и будущие) вызовы {@code get()} сразу возвращают его.</p>
 *
 * <p>Запуск:</p>
 * <pre>
 *   java PromiseDemo.java
 * </pre>
 */
public class PromiseDemo {

    public static void main(String[] args) throws Exception {
        basicExample();
        multipleWaitersExample();
        lateGetExample();
        completeOnceExample();
        futureExample();
        System.out.println("OK: all Promise examples passed");
    }

    /**
     * Пример использования Future/FutureImpl поверх Promise.
     */
    private static void futureExample() throws InterruptedException {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> future = new FutureImpl<Integer>()
                    .apply(() -> 6 * 7, executor);
            if (future.isComplete() || future.await() != 42 || !future.isComplete()) {
                throw new AssertionError("futureExample: unexpected FutureImpl result");
            }

            Promise<String> promise = new Promise<>();
            Future<String> fromPromise = promise.toFuture();
            executor.execute(() -> promise.complete("from Promise"));
            if (!"from Promise".equals(fromPromise.await())) {
                throw new AssertionError("futureExample: unexpected toFuture result");
            }
            System.out.println("futureExample: FutureImpl and Promise.toFuture work");
        } finally {
            executor.shutdown();
        }
    }

    /**
     * Базовый сценарий: один поток считает, другой ждёт результат.
     */
    private static void basicExample() throws InterruptedException {
        Promise<Integer> promise = new Promise<>();

        Thread worker = new Thread(() -> {
            try {
                Thread.sleep(200); // имитация долгой работы
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            boolean first = promise.complete(42);
            System.out.println("  worker: complete(42) returned " + first);
        }, "worker");

        worker.start();

        long started = System.nanoTime();
        int value = promise.get(); // блокируется, пока worker не вызовет complete
        long elapsedMs = (System.nanoTime() - started) / 1_000_000;

        worker.join();

        if (value != 42) {
            throw new AssertionError("basic: expected 42, got " + value);
        }
        System.out.println("basic: get() returned " + value + " after " + elapsedMs + " ms");
    }

    /**
     * Несколько потоков ждут один и тот же результат.
     */
    private static void multipleWaitersExample() throws InterruptedException {
        Promise<String> promise = new Promise<>();
        int waiters = 5;
        CountDownLatch allStarted = new CountDownLatch(waiters);
        List<Thread> threads = new ArrayList<>();
        AtomicInteger received = new AtomicInteger();

        for (int i = 0; i < waiters; i++) {
            Thread t = new Thread(() -> {
                allStarted.countDown();
                String value = null;
                try {
                    value = promise.get();
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                if ("done".equals(value)) {
                    received.incrementAndGet();
                }
            }, "waiter-" + i);
            threads.add(t);
            t.start();
        }

        allStarted.await();          // дожидаемся, что все начали ждать
        Thread.sleep(50);           // гарантируем, что они уснули в get()
        promise.complete("done");   // будим всех

        for (Thread t : threads) {
            t.join();
        }

        if (received.get() != waiters) {
            throw new AssertionError("multipleWaiters: received=" + received.get()
                    + ", expected=" + waiters);
        }
        System.out.println("multipleWaiters: all " + waiters + " waiters received \"done\"");
    }

    /**
     * Поздний get(): если значение уже опубликовано, get() возвращается сразу.
     */
    private static void lateGetExample() throws InterruptedException {
        Promise<Integer> promise = new Promise<>();
        promise.complete(7);

        long started = System.nanoTime();
        int value = promise.get();
        long elapsedMs = (System.nanoTime() - started) / 1_000_000;

        if (value != 7) {
            throw new AssertionError("lateGet: expected 7, got " + value);
        }
        if (elapsedMs > 50) {
            throw new AssertionError("lateGet: get() blocked for " + elapsedMs + " ms");
        }
        System.out.println("lateGet: get() returned " + value + " without waiting");
    }

    /**
     * Promise одноразовый: повторный complete возвращает false и не меняет значение.
     */
    private static void completeOnceExample() throws InterruptedException {
        Promise<Integer> promise = new Promise<>();

        if (!promise.complete(1)) {
            throw new AssertionError("completeOnce: first complete should succeed");
        }
        if (promise.complete(2)) {
            throw new AssertionError("completeOnce: second complete should fail");
        }
        if (promise.get() != 1) {
            throw new AssertionError("completeOnce: value changed after second complete");
        }
        System.out.println("completeOnce: first value preserved, repeated complete rejected");
    }
}
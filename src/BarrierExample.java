import java.util.ArrayList;
import java.util.List;

public final class BarrierExample {

    public static void main(String[] args) throws InterruptedException {
        int parties = 3;
        BarrierImpl barrier = new BarrierImpl(parties);

        List<Thread> threads = new ArrayList<>();
        for (int i = 1; i <= parties; i++) {
            int id = i;
            Thread t = new Thread(() -> {
                try {
                    // разное время подхода, чтобы продемонстрировать блокировку
                    Thread.sleep((long) (Math.random() * 400 + 100));
                    System.out.println("Поток " + id + " подошёл к барьеру");
                    barrier.await();
                    System.out.println("Поток " + id + " прошёл барьер");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, "worker-" + i);
            t.start();
            threads.add(t);
        }

        for (Thread t : threads) {
            t.join();
        }
        System.out.println("Все прошли барьер");
    }
}

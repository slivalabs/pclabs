import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;

public final class SemaphoreImpl {

    private final AtomicInteger permits;
    private final ConcurrentLinkedQueue<Thread> waiters = new ConcurrentLinkedQueue<>();

    public SemaphoreImpl(int permits) {
        if (permits < 0) throw new IllegalArgumentException("permits < 0");
        this.permits = new AtomicInteger(permits);
    }

    public void acquire() throws InterruptedException {
        acquire(1);
    }

    // блокирующий acquire
    public void acquire(int n) throws InterruptedException {
        if (n < 0) throw new IllegalArgumentException("n < 0");
        if (tryAcquire(n)) return; // получилось взять разрешение

        Thread current = Thread.currentThread();
        waiters.add(current); // добавим в ожидающие
        try {
            while (true) { // если поток разбудили, он опять пытается взять разрешение
                if (Thread.interrupted()) throw new InterruptedException();
                if (tryAcquire(n)) return; // получилось взять разрешение

                LockSupport.park(this); // не получилось, поток идет спать
            }
        } finally {
            waiters.remove(current); // exception или сняли блокировку - больше не ждет
        }
    }

    public boolean tryAcquire() {
        return tryAcquire(1);
    }

    // неблокирующий acquire - false если не получилось
    public boolean tryAcquire(int n) {
        if (n < 0) throw new IllegalArgumentException("n < 0");

        while (true) {
            int current = permits.get();
            if (current < n) return false; // разрешений нет

            if (permits.compareAndSet(current, current - n)) {
                return true; // CAS выполнился, разрешения выдались
            }
        }
    }

    public void release() {
        release(1);
    }

    public void release(int n) {
        if (n < 0) throw new IllegalArgumentException("n < 0");

        permits.addAndGet(n); // вернуть разрешения.
        for (Thread waiter : waiters) {
            LockSupport.unpark(waiter); // разбудить тех, кто спал, чтобы они повторно взяли пермит
        }
    }

    public int availablePermits() {
        return permits.get();
    }
}
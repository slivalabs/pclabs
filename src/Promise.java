import java.util.concurrent.ConcurrentLinkedQueue;

public final class Promise<T> {

    private T value;
    private volatile boolean ready = false;
    private final ConcurrentLinkedQueue<Thread> waiters = new ConcurrentLinkedQueue<>();

    public synchronized boolean complete(T newVal) {
       if(value != null) return false;

       value = newVal;
       ready = true;
       notifyAll();

       return true;
    }

    public T get() throws InterruptedException {
        if(!ready) {
            synchronized (this) {
                if(value == null) {
                    wait();
                }
            }
        }
        return value;
    }
}

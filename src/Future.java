import java.util.concurrent.ExecutorService;
import java.util.function.Supplier;

public interface Future<T> {

    T await() throws InterruptedException;

    boolean isComplete();

    Future<T> apply(Supplier<T> eval, ExecutorService ex);
}

import java.util.concurrent.ExecutorService;
import java.util.function.Supplier;

public class FutureImpl<T> implements Future<T> {

    private final Promise<T> promise;

    public FutureImpl(Promise<T> promise) {
        this.promise = promise;
    }

    public FutureImpl() {
        this(new Promise<>());
    }

    @Override
    public T await() throws InterruptedException {
        return promise.get();
    }

    @Override
    public boolean isComplete() {
        return promise.isReady();
    }

    @Override
    public Future<T> apply(Supplier<T> eval, ExecutorService ex) {
        ex.execute(() -> {
            promise.complete(eval.get());
        });

        return this;
    }
}

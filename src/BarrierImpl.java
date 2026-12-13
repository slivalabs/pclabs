public final class BarrierImpl {

    private final int parties; // сколько потоков нужно чтобы разблокировать
    private int count;         // сколько зашло
    private int generation;    // поколение барьера

    public BarrierImpl(int parties) {
        if (parties <= 0) {
            throw new IllegalArgumentException("parties must be > 0, got " + parties);
        }
        this.parties = parties;
    }

    // безопасность r/w обеспечивается блоком synchronized (mutex)
    public synchronized void await() throws InterruptedException {
        if(Thread.interrupted()) throw new InterruptedException();

        int myGeneration = generation; // сохранить текущее поколение

        if (++count == parties) { // инкрементировать и получить, сравнить с лимитом
            // Последний участник: сбросить счётчик
            // разбудить всех ожидающих.
            count = 0;
            generation++; // чтобы все вылетели с while
            notifyAll();  // выбить все потоки с wait'ов
        } else {
            while (generation == myGeneration) { // поток вылетит с while когда будет следующий цикл барьера
                wait();
            }
        }
    }
}

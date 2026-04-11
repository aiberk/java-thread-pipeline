package cs131.pa2.filter;

import java.util.concurrent.LinkedBlockingQueue;

/**
 * A filter that runs as its own thread. Each filter pulls from a blocking input
 * queue,
 * processes lines, and pushes results to a blocking output queue.
 *
 * Linking sets this.output = next.input (shared LinkedBlockingQueue).
 * The POISON_PILL sentinel signals downstream filters that no more data is
 * coming.
 *
 * Key difference from SequentialFilter:
 * - Sequential: caller iterates filters in a loop, each drains its queue
 * synchronously
 * - Concurrent: each filter is a Thread, all run in parallel, blocked on take()
 * when idle
 */
public abstract class ConcurrentFilter extends Thread {

    protected static final String POISON_PILL = "\0__DONE__\0";

    protected LinkedBlockingQueue<String> input;
    protected LinkedBlockingQueue<String> output;
    protected volatile boolean done = false;

    protected ConcurrentFilter next;
    protected ConcurrentFilter prev;

    public ConcurrentFilter() {
        this.input = new LinkedBlockingQueue<>();
        this.output = new LinkedBlockingQueue<>();
    }

    /**
     * Link this filter to the next one by sharing the blocking queue.
     * This is the concurrent equivalent of Unix pipes — the queue IS the pipe.
     */
    public void setNextFilter(ConcurrentFilter nextFilter) {
        this.next = nextFilter;
        nextFilter.prev = this;
        nextFilter.input = this.output;
    }

    /**
     * The thread's run loop: pull lines from input, process, push to output.
     * Blocks on input.take() when no data is available (backpressure).
     * Terminates when it receives the POISON_PILL, then forwards it downstream.
     */
    @Override
    public void run() {
        try {
            while (true) {
                String line = input.take();
                if (line.equals(POISON_PILL)) {
                    output.put(POISON_PILL);
                    break;
                }
                String result = processLine(line);
                if (result != null) {
                    output.put(result);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            done = true;
        }
    }

    public boolean isDone() {
        return done;
    }

    protected abstract String processLine(String line);
}

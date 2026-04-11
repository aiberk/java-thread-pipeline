# Concurrent Pipe Simulator  -  Thread-Per-Filter Pipeline with Blocking Queues and Poison Pill Termination

> **Origin:** Selected code from shipped production software

## Problem

A sequential shell simulator processes filters one at a time: cat reads the entire file, then grep scans all lines, then wc counts. For large files, this means the full dataset must pass through each stage before the next one starts. Real Unix pipes don't work this way  -  they stream data in parallel.

## Solution

Each filter runs as its own `Thread`, connected to the next by a shared `LinkedBlockingQueue`. Data flows through the pipeline in parallel: cat is still reading the file while grep is already filtering the first lines and wc is already counting.

- **`ConcurrentFilter`**  -  abstract base that extends `Thread`. The `run()` loop calls `input.take()` (blocks when empty), processes the line, and calls `output.put()`. Backpressure is automatic  -  if a downstream filter is slow, `put()` blocks the upstream filter.
- **`ConcurrentCommandBuilder`**  -  parses the command string, constructs filter objects, links them by sharing blocking queues (`filterN.output = filterN+1.input`), and starts all threads.
- **Poison pill termination**  -  when a source filter (cat, ls, pwd) finishes, it sends `POISON_PILL` into the output queue. Each filter checks for it, forwards it downstream, then exits. The entire pipeline shuts down without external coordination.

## What Makes This Interesting

- **True pipelining**  -  not "run filter 1, then filter 2." All filters run simultaneously. A `cat file.txt | grep error | head 10` pipeline stops reading the file as soon as head has its 10 lines.
- **`LinkedBlockingQueue` as a pipe**  -  the blocking queue IS the Unix pipe. `take()` blocks when empty (consumer waits for producer), `put()` blocks when full (backpressure). Zero polling, zero busy-waiting.
- **Poison pill propagation**  -  no shared "done" flag, no countdown latch, no external coordinator. The termination signal flows through the same channel as the data. Each filter forwards it before dying.
- **Source vs transform vs sink**  -  source filters (cat, ls, pwd) override `run()` to produce data. Transform filters (grep, uniq, head) use the base `run()` loop. Sink filters (print, redirect) override `run()` to consume without producing.

## Files

- `ConcurrentFilter.java`  -  thread base class with blocking queue I/O and poison pill
- `ConcurrentCommandBuilder.java`  -  parser, linker, and thread launcher
- `ConcurrentREPL.java`  -  the main loop
- `ConcurrentCatFilter.java`  -  source: file reader that streams lines into the pipeline
- `ConcurrentGrepFilter.java`  -  transform: regex filter running in its own thread
- `ConcurrentWordCountFilter.java`  -  accumulator: buffers counts, emits summary at end
- `ConcurrentTailFilter.java`  -  sliding window: keeps last N lines in an ArrayDeque

## Concepts Demonstrated

- Thread-per-filter concurrent pipeline architecture
- `LinkedBlockingQueue` for producer-consumer data flow with backpressure
- Poison pill pattern for decentralized pipeline termination
- Source / transform / sink filter taxonomy
- `Thread.join()` for pipeline completion awaiting
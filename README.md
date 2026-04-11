# Java Thread Pipeline

> **Origin:** Selected code from shipped production software

![Java](https://img.shields.io/badge/Java-ED8B00?style=flat&logo=openjdk&logoColor=white)
![Concurrency](https://img.shields.io/badge/Concurrency-4B0082?style=flat)

A Unix shell simulator where each piped command runs as its own thread, connected by `LinkedBlockingQueue` for true parallel pipelining. Features poison pill termination, backpressure via blocking queues, and a thread-per-filter architecture.

## Tech Stack

Java, `Thread`, `LinkedBlockingQueue`, poison pill pattern

## What's Inside

| Folder                                                   | What It Shows                                                               |
| :------------------------------------------------------- | :-------------------------------------------------------------------------- |
| [concurrent-pipe-simulator](./concurrent-pipe-simulator) | Thread-per-filter pipeline with blocking queues and poison pill termination |

The folder has its own README with problem, solution, and design decisions.
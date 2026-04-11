package cs131.pa2.filter;

import java.util.ArrayList;
import java.util.List;

/**
 * Parses a command string into a pipeline of ConcurrentFilters,
 * links them via shared LinkedBlockingQueues, and starts each as a thread.
 *
 * The pipeline runs in parallel: cat reads the file while grep is already
 * filtering the first lines, while wc is already counting — true pipelining.
 */
public class ConcurrentCommandBuilder {

    private static final String PIPE = "|";
    private static final String REDIRECT = ">";

    public static List<ConcurrentFilter> createAndStartPipeline(String command) {
        command = command.trim().replace(REDIRECT, PIPE + REDIRECT);
        String[] subcommands = command.split("\\s*\\" + PIPE + "\\s*");

        List<ConcurrentFilter> filters = new ArrayList<>();
        for (String sub : subcommands) {
            if (!sub.isBlank()) {
                filters.add(constructFilter(sub.trim()));
            }
        }

        ConcurrentFilter last = filters.get(filters.size() - 1);
        if (!(last instanceof ConcurrentRedirectFilter) && !(last instanceof ConcurrentCdFilter)) {
            filters.add(new ConcurrentPrintFilter());
        }

        // Link: filterN.output = filterN+1.input (shared blocking queue)
        for (int i = 0; i < filters.size() - 1; i++) {
            filters.get(i).setNextFilter(filters.get(i + 1));
        }

        // Start all filter threads — they block on take() until data arrives
        for (ConcurrentFilter filter : filters) {
            filter.start();
        }

        return filters;
    }

    public static void awaitPipeline(List<ConcurrentFilter> filters) {
        for (ConcurrentFilter filter : filters) {
            try {
                filter.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private static ConcurrentFilter constructFilter(String subcommand) {
        String[] tokens = subcommand.split("\\s+");
        return switch (tokens[0]) {
            case "cat" -> new ConcurrentCatFilter(tokens[1]);
            case "grep" -> new ConcurrentGrepFilter(tokens[1]);
            case "wc" -> new ConcurrentWordCountFilter();
            case "uniq" -> new ConcurrentUniqFilter();
            case "head" -> new ConcurrentHeadFilter(Integer.parseInt(tokens[1]));
            case "tail" -> new ConcurrentTailFilter(Integer.parseInt(tokens[1]));
            case "pwd" -> new ConcurrentPwdFilter();
            case "ls" -> new ConcurrentLsFilter();
            case "cd" -> new ConcurrentCdFilter(tokens[1]);
            case ">" -> new ConcurrentRedirectFilter(tokens[1]);
            default -> throw new IllegalArgumentException("Unknown command: " + tokens[0]);
        };
    }
}

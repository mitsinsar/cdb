package com.mitsinsar.cdb.agent;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class SleepingHost {
    public static final String READY_LINE = "ready";
    public static final String EXIT_LINE = "exit";

    private SleepingHost() {
    }

    public static void main(String[] arguments) throws IOException, InterruptedException {
        System.out.println(READY_LINE);
        System.out.flush();
        BufferedReader commands = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        if (EXIT_LINE.equals(commands.readLine())) {
            System.exit(0);
        }
        Thread.sleep(Long.MAX_VALUE);
    }
}

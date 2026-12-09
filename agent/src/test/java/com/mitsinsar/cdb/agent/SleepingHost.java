package com.mitsinsar.cdb.agent;

public final class SleepingHost {
    public static final String READY_LINE = "ready";

    private SleepingHost() {
    }

    public static void main(String[] arguments) throws InterruptedException {
        System.out.println(READY_LINE);
        System.out.flush();
        Thread.sleep(Long.MAX_VALUE);
    }
}

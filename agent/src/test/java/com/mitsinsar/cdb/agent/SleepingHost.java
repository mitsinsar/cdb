package com.mitsinsar.cdb.agent;

public final class SleepingHost {
    private SleepingHost() {
    }

    public static void main(String[] arguments) throws InterruptedException {
        Thread.sleep(Long.MAX_VALUE);
    }
}

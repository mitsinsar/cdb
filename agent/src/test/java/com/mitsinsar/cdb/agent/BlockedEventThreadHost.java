package com.mitsinsar.cdb.agent;

import java.awt.EventQueue;
import java.util.concurrent.CountDownLatch;

public final class BlockedEventThreadHost {
    private BlockedEventThreadHost() {
    }

    public static void main(String[] arguments) throws InterruptedException {
        CountDownLatch neverReleased = new CountDownLatch(1);
        EventQueue.invokeLater(() -> blockOn(neverReleased));
        Thread.sleep(Long.MAX_VALUE);
    }

    private static void blockOn(CountDownLatch latch) {
        System.out.println("blocked");
        System.out.flush();
        try {
            latch.await();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}

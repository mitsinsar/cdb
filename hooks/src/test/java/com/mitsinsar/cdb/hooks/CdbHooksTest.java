package com.mitsinsar.cdb.hooks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CdbHooksTest {
    private static final int REGISTERING_THREADS = 8;
    private static final int STATES_PER_THREAD = 50;

    private final List<Registration> registrations = new ArrayList<>();

    @AfterEach
    void closeRegistrations() {
        registrations.forEach(Registration::close);
    }

    private Registration registerState(String name, Supplier<?> reader) {
        Registration registration = CdbHooks.state(name, reader);
        registrations.add(registration);
        return registration;
    }

    private Registration registerRoute(String name, Consumer<Map<String, String>> handler) {
        Registration registration = CdbHooks.route(name, handler);
        registrations.add(registration);
        return registration;
    }

    private Registration registerLinks(Consumer<URI> handler) {
        Registration registration = CdbHooks.links(handler);
        registrations.add(registration);
        return registration;
    }

    private static Map<String, Supplier<?>> states() {
        return HookRegistry.INSTANCE.statesCopy();
    }

    @Test
    @DisplayName("replaces a state when its name is registered again")
    void replacesAStateWhenItsNameIsRegisteredAgain() {
        Supplier<?> replacement = () -> "second";
        registerState("replaced", () -> "first");

        registerState("replaced", replacement);

        assertSame(replacement, states().get("replaced"));
    }

    @Test
    @DisplayName("keeps the replacement when the replaced registration is closed")
    void keepsTheReplacementWhenTheReplacedRegistrationIsClosed() {
        Supplier<?> replacement = () -> "second";
        Registration replaced = registerState("kept", () -> "first");
        registerState("kept", replacement);

        replaced.close();

        assertSame(replacement, states().get("kept"));
    }

    @Test
    @DisplayName("removes a state when its registration is closed")
    void removesAStateWhenItsRegistrationIsClosed() {
        Registration registration = registerState("removed", () -> "value");

        registration.close();

        assertFalse(states().containsKey("removed"));
    }

    @Test
    @DisplayName("ignores a second close")
    void ignoresASecondClose() {
        Supplier<?> later = () -> "later";
        Registration registration = registerState("closedTwice", () -> "first");
        registration.close();
        registerState("closedTwice", later);

        registration.close();

        assertSame(later, states().get("closedTwice"));
    }

    @Test
    @DisplayName("keeps states in the order their names were first registered")
    void keepsStatesInTheOrderTheirNamesWereFirstRegistered() {
        registerState("order.first", () -> 1);
        registerState("order.second", () -> 2);
        registerState("order.first", () -> 3);

        List<String> names = states().keySet().stream()
                .filter(name -> name.startsWith("order."))
                .collect(Collectors.toList());

        assertEquals(List.of("order.first", "order.second"), names);
    }

    @Test
    @DisplayName("replaces the link handler when another is registered")
    void replacesTheLinkHandlerWhenAnotherIsRegistered() {
        Consumer<URI> replacement = link -> { };
        registerLinks(link -> { });

        registerLinks(replacement);

        assertSame(replacement, HookRegistry.INSTANCE.linkHandler());
    }

    @Test
    @DisplayName("clears the link handler when its registration is closed")
    void clearsTheLinkHandlerWhenItsRegistrationIsClosed() {
        Registration registration = registerLinks(link -> { });

        registration.close();

        assertNull(HookRegistry.INSTANCE.linkHandler());
    }

    @Test
    @DisplayName("keeps a state registered again with the same reader when the first registration is closed")
    void keepsAStateRegisteredAgainWithTheSameReaderWhenTheFirstRegistrationIsClosed() {
        Supplier<?> reader = () -> "same";
        Registration first = registerState("sameReader", reader);
        registerState("sameReader", reader);

        first.close();

        assertSame(reader, states().get("sameReader"));
    }

    @Test
    @DisplayName("keeps a route registered again with the same handler when the first registration is closed")
    void keepsARouteRegisteredAgainWithTheSameHandlerWhenTheFirstRegistrationIsClosed() {
        Consumer<Map<String, String>> handler = parameters -> { };
        Registration first = registerRoute("sameHandler", handler);
        registerRoute("sameHandler", handler);

        first.close();

        assertSame(handler, HookRegistry.INSTANCE.routesCopy().get("sameHandler"));
    }

    @Test
    @DisplayName("keeps the link handler registered again when the first registration is closed")
    void keepsTheLinkHandlerRegisteredAgainWhenTheFirstRegistrationIsClosed() {
        Consumer<URI> handler = link -> { };
        Registration first = registerLinks(handler);
        registerLinks(handler);

        first.close();

        assertSame(handler, HookRegistry.INSTANCE.linkHandler());
    }

    @Test
    @DisplayName("refuses a name with a space")
    void refusesANameWithASpace() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> registerState("my page", () -> 1));

        assertEquals("Hook name \"my page\" has a character outside A-Z, a-z, 0-9, \".\", \"_\", \"/\" and \"-\".", error.getMessage());
    }

    @Test
    @DisplayName("refuses a null reader")
    void refusesANullReader() {
        NullPointerException error = assertThrows(NullPointerException.class, () -> registerState("nullReader", null));

        assertEquals("reader", error.getMessage());
    }

    @Test
    @DisplayName("keeps every state registered from several threads")
    void keepsEveryStateRegisteredFromSeveralThreads() throws InterruptedException {
        CountDownLatch start = new CountDownLatch(1);
        List<Thread> threads = IntStream.range(0, REGISTERING_THREADS)
                .mapToObj(threadIndex -> new Thread(() -> registerFromThread(start, threadIndex)))
                .collect(Collectors.toList());
        threads.forEach(Thread::start);

        start.countDown();
        for (Thread thread : threads) {
            thread.join();
        }

        long registered = states().keySet().stream().filter(name -> name.startsWith("thread.")).count();
        assertEquals(REGISTERING_THREADS * STATES_PER_THREAD, registered);
    }

    private void registerFromThread(CountDownLatch start, int threadIndex) {
        awaitStart(start);
        for (int stateIndex = 0; stateIndex < STATES_PER_THREAD; stateIndex++) {
            Registration registration = CdbHooks.state("thread." + threadIndex + "." + stateIndex, () -> 1);
            synchronized (registrations) {
                registrations.add(registration);
            }
        }
    }

    private static void awaitStart(CountDownLatch start) {
        try {
            start.await();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted before registering", error);
        }
    }
}

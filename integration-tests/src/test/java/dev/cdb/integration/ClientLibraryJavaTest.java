package dev.cdb.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.cdb.client.Cdb;
import dev.cdb.client.CdbApp;
import dev.cdb.client.CdbAppActions;
import dev.cdb.client.CdbAppReading;
import dev.cdb.client.CdbAppWaits;
import dev.cdb.client.ConnectOptions;
import dev.cdb.client.Select;
import dev.cdb.protocol.json.JsonBoolean;
import dev.cdb.protocol.json.JsonNumber;
import dev.cdb.protocol.response.AppState;
import dev.cdb.protocol.tree.UiNode;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class ClientLibraryJavaTest {
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(30);

    @ParameterizedTest
    @MethodSource(SampleAppsKt.SAMPLE_APPS_SOURCE)
    @DisplayName("taps and waits when called from Java")
    void tapsAndWaitsWhenCalledFromJava(SampleAppBuild sample, @TempDir Path cdbHome) {
        try (SampleAppProcess process = SampleAppProcess.Companion.start(sample, cdbHome, new SampleAppOptions())) {
            process.awaitReady();
            String pid = String.valueOf(process.getPortFile().getPid());
            CdbApp app = Cdb.connect(pid, new ConnectOptions().withHome(cdbHome).withTimeout(CONNECT_TIMEOUT));

            CdbAppActions.tap(app, Select.text("Increment"));
            UiNode node = CdbAppWaits.waitFor(app, Select.text("Count: 1"));

            assertEquals("Count: 1", node.getName());
        }
    }

    @ParameterizedTest
    @MethodSource(SampleAppsKt.SAMPLE_APPS_SOURCE)
    @DisplayName("reads state and opens a route when called from Java")
    void readsStateAndOpensARouteWhenCalledFromJava(SampleAppBuild sample, @TempDir Path cdbHome) {
        try (SampleAppProcess process = SampleAppProcess.Companion.start(sample, cdbHome, new SampleAppOptions())) {
            process.awaitReady();
            String pid = String.valueOf(process.getPortFile().getPid());
            CdbApp app = Cdb.connect(pid, new ConnectOptions().withHome(cdbHome).withTimeout(CONNECT_TIMEOUT));

            AppState counter = CdbAppReading.readState(app, "counter");
            CdbAppActions.open(app, "dialog");
            AppState dialogOpen = CdbAppReading.readState(app, "dialogOpen");

            assertEquals(new AppState.Read("counter", new JsonNumber(0.0)), counter);
            assertEquals(new AppState.Read("dialogOpen", new JsonBoolean(true)), dialogOpen);
        }
    }
}

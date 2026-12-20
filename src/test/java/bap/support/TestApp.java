package bap.support;

import bap.App;
import bap.boss.FakeClaude;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The app under test: started once per test run on a free loopback port, with its data in a
 * folder of its own that the run throws away, and stopped when the JVM ends. A story can
 * restart it on the same data, as the owner would after a power cut.
 */
public final class TestApp {
    private static HttpServer server;
    private static Path data;

    private TestApp() {}

    /** The app's address, such as http://127.0.0.1:41234/ (it starts on first use). */
    public static synchronized String url() {
        if (server == null) {
            try {
                if (data == null) {
                    data = Files.createTempDirectory("bap-test-data");
                    data.toFile().deleteOnExit();
                }
                server = App.start(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), data, FakeClaude.get().url());
            } catch (IOException e) {
                throw new UncheckedIOException("The app did not start", e);
            }
            HttpServer started = server;
            Runtime.getRuntime().addShutdownHook(new Thread(() -> started.stop(0)));
        }
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/";
    }

    /** The app's data folder (it starts the app if need be). */
    public static synchronized Path data() {
        url();
        return data;
    }

    /** Stops the app and starts it again on the same data, as a restart of the server would. */
    public static synchronized void restart() {
        url();
        server.stop(0);
        server = null;
        url();
    }
}

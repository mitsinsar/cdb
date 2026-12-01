package dev.cdb.agent;

import java.io.BufferedReader;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.logging.Logger;

public final class EchoHost {
    private static final String THROWER_THREAD_NAME = "echo-thrower";

    private EchoHost() {
    }

    public static void main(String[] arguments) throws IOException, InterruptedException {
        BufferedReader commands = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        String command = commands.readLine();
        while (command != null) {
            run(command);
            System.err.println("done " + commandWord(command));
            command = commands.readLine();
        }
    }

    private static String commandWord(String command) {
        int space = command.indexOf(' ');
        return space < 0 ? command : command.substring(0, space);
    }

    private static void run(String command) throws InterruptedException {
        String word = commandWord(command);
        String text = command.length() > word.length() ? command.substring(word.length() + 1) : "";
        if (word.equals("out")) {
            System.out.println(text);
        } else if (word.equals("err")) {
            System.err.println(text);
        } else if (word.equals("jul")) {
            Logger.getLogger("echo").warning(text);
        } else if (word.equals("throw")) {
            throwOnNewThread(text);
        } else if (word.equals("replace-out")) {
            System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true));
        } else if (word.equals("handler")) {
            Thread.setDefaultUncaughtExceptionHandler((thread, error) -> System.err.println("previous handler ran"));
        } else {
            System.err.println("unknown command " + command);
        }
    }

    private static void throwOnNewThread(String text) throws InterruptedException {
        Thread thrower = new Thread(() -> {
            throw new IllegalStateException(text);
        }, THROWER_THREAD_NAME);
        thrower.start();
        thrower.join();
    }
}

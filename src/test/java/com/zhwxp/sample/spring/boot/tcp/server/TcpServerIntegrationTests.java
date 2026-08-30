package com.zhwxp.sample.spring.boot.tcp.server;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.integration.ip.tcp.connection.AbstractServerConnectionFactory;

/**
 * Exercises the server over a real TCP connection: send a CRLF terminated line, read the reply.
 *
 * <p>The port is set to 0 so the OS assigns a free one, which keeps the test independent of a
 * locally running instance of the application.
 */
@SpringBootTest(properties = "tcp.server.port=0")
class TcpServerIntegrationTests {

    private static final long LISTEN_TIMEOUT_MILLIS = 10_000L;

    private static final int SOCKET_TIMEOUT_MILLIS = 5_000;

    @Autowired
    private AbstractServerConnectionFactory serverConnectionFactory;

    @BeforeEach
    void waitUntilListening() throws InterruptedException {
        long deadline = System.currentTimeMillis() + LISTEN_TIMEOUT_MILLIS;
        while (!serverConnectionFactory.isListening() && System.currentTimeMillis() < deadline) {
            Thread.sleep(50L);
        }
        assertThat(serverConnectionFactory.isListening())
                .as("server did not start listening within %d ms", LISTEN_TIMEOUT_MILLIS)
                .isTrue();
    }

    @Test
    void repliesToARequest() throws Exception {
        try (Socket socket = openConnection()) {
            BufferedReader reader = readerFor(socket);

            send(socket, "Hello");

            assertThat(reader.readLine()).isEqualTo("Message \"Hello\" is processed");
        }
    }

    @Test
    void keepsTheConnectionOpenForFurtherRequests() throws Exception {
        try (Socket socket = openConnection()) {
            BufferedReader reader = readerFor(socket);

            send(socket, "first");
            assertThat(reader.readLine()).isEqualTo("Message \"first\" is processed");

            send(socket, "second");
            assertThat(reader.readLine()).isEqualTo("Message \"second\" is processed");
        }
    }

    private Socket openConnection() throws Exception {
        Socket socket = new Socket();
        socket.connect(
                new InetSocketAddress(InetAddress.getLoopbackAddress(), serverConnectionFactory.getPort()),
                SOCKET_TIMEOUT_MILLIS);
        socket.setSoTimeout(SOCKET_TIMEOUT_MILLIS);
        return socket;
    }

    /**
     * The connection factory uses the default {@code ByteArrayCrLfSerializer}, so requests have to
     * be terminated by CRLF.
     */
    private void send(Socket socket, String message) throws Exception {
        OutputStream outputStream = socket.getOutputStream();
        outputStream.write((message + "\r\n").getBytes(UTF_8));
        outputStream.flush();
    }

    private BufferedReader readerFor(Socket socket) throws Exception {
        return new BufferedReader(new InputStreamReader(socket.getInputStream(), UTF_8));
    }

}

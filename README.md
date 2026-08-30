# Spring Boot TCP Server Sample

A minimal TCP server built with Spring Boot and Spring Integration IP. It listens on a TCP port, hands each inbound message to a service bean, and writes the result back on the same connection (request/reply via `TcpInboundGateway`).

The matching client sample is [spring-boot-tcp-client-sample](https://github.com/zhwxp/spring-boot-tcp-client-sample).

Older versions live on their own branches: [`jdk17`](https://github.com/zhwxp/spring-boot-tcp-server-sample/tree/jdk17) (Spring Boot 3.5.16 on Java 17) and [`jdk8`](https://github.com/zhwxp/spring-boot-tcp-server-sample/tree/jdk8) (Spring Boot 2.7.18 on Java 8).

## Requirements

* JDK 21 or later
* No Maven installation required — the bundled wrapper (`mvnw` / `mvnw.cmd`) provisions Maven 3.9.16 on first use

Built with Spring Boot 4.1.1, which requires Java 17 as a minimum and is compatible up to Java 26.

## Build

```bash
./mvnw clean package
```

```powershell
.\mvnw.cmd clean package
```

## Run

```bash
java -jar target/spring-boot-tcp-server-sample-0.0.1-SNAPSHOT.jar
```

Or during development:

```bash
./mvnw spring-boot:run
```

The server logs `port=10001 Listening` once it is ready.

## Wire protocol

The connection factory uses Spring Integration's default `ByteArrayCrLfSerializer`, so **every request must be terminated by CRLF (`\r\n`)**. A message without the terminator leaves the server waiting for more bytes and no reply is sent. Replies are CRLF-terminated as well.

Try it with telnet — type a line and press Enter:

```bash
telnet 127.0.0.1 10001
Hello
Message "Hello" is processed
```

Or from PowerShell:

```powershell
$client = New-Object System.Net.Sockets.TcpClient('127.0.0.1', 10001)
$stream = $client.GetStream()
$bytes = [System.Text.Encoding]::UTF8.GetBytes("Hello`r`n")
$stream.Write($bytes, 0, $bytes.Length)
$buffer = New-Object byte[] 1024
$read = $stream.Read($buffer, 0, $buffer.Length)
[System.Text.Encoding]::UTF8.GetString($buffer, 0, $read)
$client.Close()
```

## Tests

```bash
./mvnw test
```

`TcpServerIntegrationTests` starts the application on an OS-assigned port (`tcp.server.port=0`), connects with a plain socket, and asserts the reply for a single request and for two requests on the same connection — the automated equivalent of the telnet session above.

## Configuration

`src/main/resources/application.properties`:

| Property | Default | Description |
| --- | --- | --- |
| `tcp.server.port` | `10001` | Port the TCP server listens on |

Override at startup when needed:

```bash
java -jar target/spring-boot-tcp-server-sample-0.0.1-SNAPSHOT.jar --tcp.server.port=20001
```

## How it works

```
TCP client → TcpNioServerConnectionFactory → TcpInboundGateway → inboundChannel
                                                                      ↓
TCP client ←──────────────── reply ──────────────── TcpServerEndpoint → MessageService
```

| Class | Responsibility |
| --- | --- |
| `Application` | Spring Boot entry point |
| `config/TcpServerConfig` | NIO server connection factory, inbound channel, inbound gateway |
| `endpoint/TcpServerEndpoint` | `@ServiceActivator` on `inboundChannel`; its return value becomes the TCP reply |
| `service/MessageService` | Message processing contract |
| `service/impl/MessageServiceImpl` | Logs the request and returns `Message "<payload>" is processed` |

To change the framing (length header, custom delimiter, fixed length), set a serializer/deserializer on the connection factory in `TcpServerConfig`. To change the reply, edit `MessageServiceImpl`.

## Note

The server binds to all network interfaces and performs no authentication — it is a sample, not something to expose on an untrusted network.

## Built With

* [Maven](https://maven.apache.org) — dependency management
* [Spring Boot](https://spring.io/projects/spring-boot) — application framework, executable jar
* [Spring Integration IP](https://docs.spring.io/spring-integration/reference/ip.html) — TCP inbound gateway

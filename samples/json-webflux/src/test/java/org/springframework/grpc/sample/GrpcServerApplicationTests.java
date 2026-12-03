package org.springframework.grpc.sample;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.util.Iterator;
import java.util.concurrent.atomic.AtomicBoolean;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webclient.test.autoconfigure.AutoConfigureWebClient;
import org.springframework.grpc.client.ImportGrpcClients;
import org.springframework.grpc.sample.proto.HelloReply;
import org.springframework.grpc.sample.proto.HelloRequest;
import org.springframework.grpc.sample.proto.SimpleGrpc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.web.reactive.function.client.WebClient;

import io.grpc.stub.StreamObserver;
import reactor.core.publisher.Flux;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = { "spring.grpc.server.enabled=false",
		"spring.grpc.client.channel.default.target=0.0.0.0:${local.server.port}" })
@DirtiesContext
@AutoConfigureWebClient
@ImportGrpcClients({ SimpleGrpc.SimpleBlockingStub.class, SimpleGrpc.SimpleStub.class })
public class GrpcServerApplicationTests {

	public static void main(String[] args) {
		new SpringApplicationBuilder(GrpcServerApplication.class).run();
	}

	private static Log log = LogFactory.getLog(GrpcServerApplicationTests.class);

	private WebClient rest;

	@Autowired
	private SimpleGrpc.SimpleBlockingStub stub;

	@Autowired
	private SimpleGrpc.SimpleStub asyncStub;

	@BeforeEach
	void setUp(@Autowired WebClient.Builder builder, @LocalServerPort int port) {
		this.rest = builder.baseUrl("http://localhost:" + port).build();
	}

	@Test
	void contextLoads() {
	}

	@Test
	void serverResponds() {
		Bar response = rest
				.post()
				.uri("Simple/SayHello")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new Foo("Alien"))
				.retrieve()
				.bodyToMono(Bar.class)
				.block();
		assertEquals("Hello ==> Alien", response.getMessage());
	}

	@Test
	void serverRespondsGrpc() {
		HelloReply response = stub.sayHello(HelloRequest.newBuilder().setName("Alien").build());
		assertEquals("Hello ==> Alien", response.getMessage());
	}

	@Test
	void serverStreams() {
		Bar response = rest
				.post()
				.uri("Simple/StreamHello")
				.contentType(MediaType.APPLICATION_JSON)
				.bodyValue(new Foo("Alien"))
				.retrieve()
				.bodyToFlux(Bar.class)
				.blockFirst();
		assertEquals("Hello(0) ==> Alien", response.getMessage());
	}

	@Test
	void streamRespondsGrpc() {
		Iterator<HelloReply> response = stub.streamHello(HelloRequest.newBuilder().setName("Alien(3)").build());
		assertEquals("Hello(0) ==> Alien", response.next().getMessage());
		while (response.hasNext()) {
			log.info(response.next().getMessage());
		}
	}

	@Test
	void parallelStreams() {
		Bar response = rest
				.post()
				.uri("Simple/ParallelHello")
				.contentType(MediaType.APPLICATION_NDJSON)
				.body(Flux.interval(Duration.ofSeconds(1))
						.take(10)
						.map(count -> new Foo("Alien(" + count + ")")), Foo.class)
				.retrieve()
				.bodyToFlux(Bar.class)
				.doOnNext(bar -> System.out.println("Received: " + bar.getMessage()))
				// Use blockLast() to see the arrival of the entire stream
				.blockFirst();
		assertEquals("Hello ==> Alien(0)", response.getMessage());
	}

	@Test
	void parallelStreamsGrpc() {
		HelloRequest.Builder request = HelloRequest.newBuilder();
		request.setName("Alien");
		AtomicBoolean done = new AtomicBoolean();
		StreamObserver<HelloRequest> requests = asyncStub.parallelHello(new StreamObserver<HelloReply>() {
			@Override
			public void onNext(HelloReply value) {
				assertEquals("Hello ==> Alien", value.getMessage());
			}

			@Override
			public void onCompleted() {
				done.set(true);
			}

			@Override
			public void onError(Throwable t) {
			}
		});
		requests.onNext(request.build());
		requests.onCompleted();
		Awaitility.await().until(() -> done.get());
	}

	static class Foo {
		private String name;

		public Foo(String name) {
			this.name = name;
		}

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
		}
	}

	static class Bar {
		private String message;

		public Bar() {
		}

		public Bar(String message) {
			this.message = message;
		}

		public String getMessage() {
			return message;
		}

		public void setMessage(String name) {
			this.message = name;
		}
	}

}
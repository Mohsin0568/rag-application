package com.systa.rag;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalManagementPort;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Smoke test for the actuator hardening in application.yml.
 * Management runs on a random port in tests (management.server.port=0) so it cannot collide with 9090.
 */
@SpringBootTest(
		webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		properties = { "management.server.port=0", "management.server.address=127.0.0.1" })
class ActuatorSmokeTest {

	@LocalServerPort
	private int appPort;

	@LocalManagementPort
	private int managementPort;

	private final HttpClient client = HttpClient.newHttpClient();

	@Test
	void healthIsUpWithoutDetails() throws Exception {
		HttpResponse<String> response = get(managementPort, "/actuator/health");

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("\"status\":\"UP\"").doesNotContain("components");
	}

	@Test
	void infoDoesNotExposeEnvironment() throws Exception {
		HttpResponse<String> response = get(managementPort, "/actuator/info");

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).doesNotContain("\"env\"");
	}

	@Test
	void sensitiveEndpointsAreNotExposed() throws Exception {
		String[] hidden = { "/actuator/env", "/actuator/beans", "/actuator/mappings", "/actuator/heapdump",
				"/actuator/threaddump", "/actuator/loggers", "/actuator/configprops" };

		for (String path : hidden) {
			assertThat(get(managementPort, path).statusCode()).as(path).isEqualTo(404);
		}
	}

	@Test
	void actuatorIsNotServedOnApplicationPort() throws Exception {
		assertThat(get(appPort, "/actuator/health").statusCode()).isEqualTo(404);
		assertThat(get(appPort, "/actuator/env").statusCode()).isEqualTo(404);
	}

	@Test
	void applicationHealthEndpointStillWorks() throws Exception {
		HttpResponse<String> response = get(appPort, "/health");

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("\"status\":\"UP\"");
	}

	private HttpResponse<String> get(int port, String path) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).GET().build();
		return client.send(request, BodyHandlers.ofString());
	}

}

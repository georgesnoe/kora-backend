package com.kora.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Boots the application and writes the generated OpenAPI description to
 * {@code target/openapi.yaml}, which is the build output consumed by CI and
 * API consumers.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OpenApiDocumentationTest {

	@Value("${local.server.port}")
	private int port;

	@Test
	void writesOpenApiSpecificationToBuildOutput() throws Exception {
		HttpClient client = HttpClient.newBuilder()
				.connectTimeout(Duration.ofSeconds(5))
				.build();

		HttpRequest request = HttpRequest.newBuilder()
				.uri(URI.create("http://localhost:" + port + "/v3/api-docs.yaml"))
				.timeout(Duration.ofSeconds(20))
				.GET()
				.build();

		HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

		assertThat(response.statusCode()).isEqualTo(200);

		String yaml = response.body();

		assertThat(yaml).isNotBlank();
		assertThat(yaml).contains("openapi:");
		assertThat(yaml).contains("/api/auth/sign-up");
		assertThat(yaml).contains("/api/auth/sign-in");
		assertThat(yaml).contains("/api/auth/me");
		assertThat(yaml).contains("getCurrentUser");
		assertThat(yaml).contains("/api/auth/refresh");
		assertThat(yaml).contains("/api/auth/sign-out");
		assertThat(yaml).contains("/api/auth/verify");
		assertThat(yaml).contains("/api/auth/resend-verification");
		assertThat(yaml).contains("/api/enterprises");
		assertThat(yaml).contains("/api/enterprises/{id}");
		assertThat(yaml).contains("createEnterprise");
		assertThat(yaml).contains("listEnterprises");
		assertThat(yaml).contains("getEnterprise");
		assertThat(yaml).contains("updateEnterprise");
		assertThat(yaml).contains("/api/enterprises/{enterpriseId}/stores");
		assertThat(yaml).contains("/api/enterprises/{enterpriseId}/stores/{storeId}");
		assertThat(yaml).contains("/api/categories");
		assertThat(yaml).contains("/api/enterprises/{enterpriseId}/products");
		assertThat(yaml).contains("/api/enterprises/{enterpriseId}/products/{productId}");
		assertThat(yaml).contains("/api/enterprises/{enterpriseId}/products/{productId}/variants");
		assertThat(yaml).contains("/api/enterprises/{enterpriseId}/stores/{storeId}/stock");
		assertThat(yaml).contains("/api/enterprises/{enterpriseId}/stores/{storeId}/stock/{stockId}/movements");
		assertThat(yaml).contains("createStore");
		assertThat(yaml).contains("listStores");
		assertThat(yaml).contains("listCategories");
		assertThat(yaml).contains("createProduct");
		assertThat(yaml).contains("listProducts");
		assertThat(yaml).contains("createProductVariant");
		assertThat(yaml).contains("createStock");
		assertThat(yaml).contains("listStock");
		assertThat(yaml).contains("recordStockMovement");
		assertThat(yaml).contains("listStockMovements");
		assertThat(yaml).contains("bearerAuth");
		assertThat(yaml).contains("SignUpRequest");
		assertThat(yaml).contains("CreateEnterpriseRequest");
		assertThat(yaml).contains("UpdateEnterpriseRequest");
		assertThat(yaml).contains("EnterpriseResponse");
		assertThat(yaml).contains("StoreResponse");
		assertThat(yaml).contains("CategoryResponse");
		assertThat(yaml).contains("ProductResponse");
		assertThat(yaml).contains("VariantResponse");
		assertThat(yaml).contains("StockResponse");
		assertThat(yaml).contains("StockMovementResponse");

		Path output = Path.of("target", "openapi.yaml");
		Files.createDirectories(output.getParent());
		Files.writeString(output, yaml);
	}

}

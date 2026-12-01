package com.kora.backend.service;

import com.kora.backend.dto.request.CreateBatchRequest;
import com.kora.backend.dto.request.CreatePackagingRequest;
import com.kora.backend.dto.request.UpdateSerialNumberRequest;
import com.kora.backend.dto.response.BatchResponse;
import com.kora.backend.dto.response.PackagingResponse;
import com.kora.backend.dto.response.SerialNumberResponse;
import com.kora.backend.entity.Batch;
import com.kora.backend.entity.BatchStatus;
import com.kora.backend.entity.Enterprise;
import com.kora.backend.entity.Packaging;
import com.kora.backend.entity.Product;
import com.kora.backend.entity.ProductVariant;
import com.kora.backend.entity.SerialNumber;
import com.kora.backend.entity.SerialNumberStatus;
import com.kora.backend.entity.Unit;
import com.kora.backend.exception.ConflictException;
import com.kora.backend.repository.BatchRepository;
import com.kora.backend.repository.PackagingRepository;
import com.kora.backend.repository.ProductRepository;
import com.kora.backend.repository.ProductVariantRepository;
import com.kora.backend.repository.SerialNumberRepository;
import com.kora.backend.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VariantTrackingServiceTest {

	private static final Instant NOW = Instant.parse("2026-11-28T10:00:00Z");
	private static final AuthenticatedUser PRINCIPAL = new AuthenticatedUser(
			"user-1", "owner@example.com", "session-1");

	@Mock
	private PackagingRepository packagingRepository;

	@Mock
	private BatchRepository batchRepository;

	@Mock
	private SerialNumberRepository serialNumberRepository;

	@Mock
	private ProductRepository productRepository;

	@Mock
	private ProductVariantRepository variantRepository;

	@Mock
	private EnterpriseAccessService enterpriseAccessService;

	@InjectMocks
	private VariantTrackingService variantTrackingService;

	@BeforeEach
	void setUp() {
		lenient().when(productRepository.findByIdAndEnterpriseId("product-1", "enterprise-1"))
				.thenReturn(Optional.of(product()));
		lenient().when(variantRepository.findByIdAndProductId("variant-1", "product-1"))
				.thenReturn(Optional.of(variant()));
	}

	@Test
	void createBatchRejectsDuplicateNumber() {
		when(batchRepository.existsByVariantIdAndNumber("variant-1", "LOT-1"))
				.thenReturn(true);

		assertThatThrownBy(() -> variantTrackingService.createBatch(
				PRINCIPAL,
				"enterprise-1",
				"product-1",
				"variant-1",
				new CreateBatchRequest("LOT-1", null, null, new BigDecimal("100"))))
				.isInstanceOf(ConflictException.class)
				.hasMessage("A batch numbered 'LOT-1' already exists for this variant")
				.satisfies(error -> assertThat(((ConflictException) error).getCode())
						.isEqualTo("BATCH_ALREADY_EXISTS"));

		verify(batchRepository, never()).save(any(Batch.class));
	}

	@Test
	void createBatchDefaultsQuantityAndStatus() {
		when(batchRepository.existsByVariantIdAndNumber("variant-1", "LOT-1"))
				.thenReturn(false);
		when(batchRepository.save(any(Batch.class))).thenAnswer(invocation -> {
			Batch batch = invocation.getArgument(0);
			batch.setId("batch-1");
			batch.setCreatedAt(NOW);
			batch.setUpdatedAt(NOW);
			return batch;
		});

		BatchResponse response = variantTrackingService.createBatch(
				PRINCIPAL,
				"enterprise-1",
				"product-1",
				"variant-1",
				new CreateBatchRequest("LOT-1", null, null, null));

		assertThat(response.id()).isEqualTo("batch-1");
		assertThat(response.variantId()).isEqualTo("variant-1");
		assertThat(response.number()).isEqualTo("LOT-1");
		assertThat(response.quantity()).isEqualByComparingTo("0");
		assertThat(response.status()).isEqualTo(BatchStatus.AVAILABLE);

		ArgumentCaptor<Batch> batchCaptor = ArgumentCaptor.forClass(Batch.class);
		verify(batchRepository).save(batchCaptor.capture());
		assertThat(batchCaptor.getValue().getVariant().getId()).isEqualTo("variant-1");
	}

	@Test
	void firstPackagingIsMarkedAsDefault() {
		when(packagingRepository.findByVariantIdAndLabelIgnoreCase("variant-1", "Box of 6"))
				.thenReturn(Optional.empty());
		when(packagingRepository.findByVariantIdAndIsDefaultTrue("variant-1"))
				.thenReturn(Optional.empty());
		when(packagingRepository.save(any(Packaging.class))).thenAnswer(invocation -> {
			Packaging packaging = invocation.getArgument(0);
			packaging.setId("packaging-1");
			packaging.setCreatedAt(NOW);
			packaging.setUpdatedAt(NOW);
			return packaging;
		});

		PackagingResponse response = variantTrackingService.createPackaging(
				PRINCIPAL,
				"enterprise-1",
				"product-1",
				"variant-1",
				new CreatePackagingRequest("Box of 6", new BigDecimal("6"), "  ABC123  ", null));

		assertThat(response.id()).isEqualTo("packaging-1");
		assertThat(response.label()).isEqualTo("Box of 6");
		assertThat(response.barcode()).isEqualTo("ABC123");
		assertThat(response.isDefault()).isTrue();

		ArgumentCaptor<Packaging> packagingCaptor = ArgumentCaptor.forClass(Packaging.class);
		verify(packagingRepository).save(packagingCaptor.capture());
		assertThat(packagingCaptor.getValue().isDefault()).isTrue();
		verify(packagingRepository, times(2)).findByVariantIdAndIsDefaultTrue("variant-1");
	}

	@Test
	void updateSerialNumberChangesStatusAndNote() {
		when(serialNumberRepository.findById("sn-1"))
				.thenReturn(Optional.of(serialNumber()));
		when(serialNumberRepository.save(any(SerialNumber.class))).thenAnswer(invocation -> {
			SerialNumber serialNumber = invocation.getArgument(0);
			serialNumber.setUpdatedAt(NOW);
			return serialNumber;
		});

		SerialNumberResponse response = variantTrackingService.updateSerialNumber(
				PRINCIPAL,
				"enterprise-1",
				"product-1",
				"variant-1",
				"sn-1",
				new UpdateSerialNumberRequest(SerialNumberStatus.SOLD, "  Sold to customer  "));

		assertThat(response.id()).isEqualTo("sn-1");
		assertThat(response.status()).isEqualTo(SerialNumberStatus.SOLD);
		assertThat(response.note()).isEqualTo("Sold to customer");

		ArgumentCaptor<SerialNumber> serialCaptor = ArgumentCaptor.forClass(SerialNumber.class);
		verify(serialNumberRepository).save(serialCaptor.capture());
		assertThat(serialCaptor.getValue().getStatus()).isEqualTo(SerialNumberStatus.SOLD);
		assertThat(serialCaptor.getValue().getNote()).isEqualTo("Sold to customer");
	}

	private Enterprise enterprise() {
		Enterprise enterprise = Enterprise.builder()
				.name("Kora Retail")
				.currency("XOF")
				.build();
		enterprise.setId("enterprise-1");
		return enterprise;
	}

	private Product product() {
		Product product = Product.builder()
				.name("Cement")
				.enterprise(enterprise())
				.build();
		product.setId("product-1");
		return product;
	}

	private ProductVariant variant() {
		ProductVariant variant = ProductVariant.builder()
				.name("50 kg bag")
				.sku("CEM-50")
				.unit(Unit.KILOGRAM)
				.product(product())
				.build();
		variant.setId("variant-1");
		return variant;
	}

	private SerialNumber serialNumber() {
		SerialNumber serialNumber = SerialNumber.builder()
				.variant(variant())
				.number("SN-000123")
				.status(SerialNumberStatus.IN_STOCK)
				.build();
		serialNumber.setId("sn-1");
		serialNumber.setCreatedAt(NOW);
		serialNumber.setUpdatedAt(NOW);
		return serialNumber;
	}

}

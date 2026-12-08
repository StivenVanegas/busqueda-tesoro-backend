package com.busqueda.backend.minecraft;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class MojangClientTests {

	@Test
	void convierteUuidSinGuiones() {
		assertThat(MojangClient.aUuid("069a79f444e94726a5befca90e38aaf5"))
				.isEqualTo(UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5"));
	}
}

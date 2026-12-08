package com.busqueda.backend.minecraft;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.busqueda.backend.config.AppProperties;
import com.busqueda.backend.servicio.BusquedaException;

/**
 * Consulta la API pública de Mojang para validar que un nombre de jugador existe.
 */
@Component
public class MojangClient {

	private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(5);

	private final RestClient restClient;

	public MojangClient(RestClient.Builder builder, AppProperties properties) {
		var requestFactory = new JdkClientHttpRequestFactory(
				HttpClient.newBuilder().connectTimeout(TIEMPO_MAXIMO).build());
		requestFactory.setReadTimeout(TIEMPO_MAXIMO);
		this.restClient = builder
				.baseUrl(properties.minecraft().mojangApiUrl())
				.requestFactory(requestFactory)
				.build();
	}

	/**
	 * @return el perfil, o vacío si no existe ninguna cuenta con ese nombre
	 * @throws BusquedaException si la API de Mojang no está disponible
	 */
	public Optional<PerfilMinecraft> buscarPerfil(String nombre) {
		try {
			return restClient.get()
					.uri("/users/profiles/minecraft/{nombre}", nombre)
					.exchange((request, response) -> {
						int status = response.getStatusCode().value();
						if (status == 404 || status == 204) {
							return Optional.<PerfilMinecraft>empty();
						}
						if (!response.getStatusCode().is2xxSuccessful()) {
							throw noDisponible(null);
						}
						RespuestaMojang cuerpo = response.bodyTo(RespuestaMojang.class);
						if (cuerpo == null || cuerpo.id() == null) {
							return Optional.<PerfilMinecraft>empty();
						}
						return Optional.of(new PerfilMinecraft(aUuid(cuerpo.id()), cuerpo.name()));
					});
		}
		catch (RestClientException ex) {
			throw noDisponible(ex);
		}
	}

	private static BusquedaException noDisponible(Throwable causa) {
		return new BusquedaException(BusquedaException.Tipo.MINECRAFT_NO_DISPONIBLE,
				"No se pudo validar el nombre con Minecraft en este momento. Intenta de nuevo en un minuto.",
				causa);
	}

	/** Mojang devuelve el UUID sin guiones (32 caracteres hexadecimales). */
	static UUID aUuid(String id) {
		return new UUID(Long.parseUnsignedLong(id.substring(0, 16), 16),
				Long.parseUnsignedLong(id.substring(16), 16));
	}

	private record RespuestaMojang(String id, String name) {
	}
}

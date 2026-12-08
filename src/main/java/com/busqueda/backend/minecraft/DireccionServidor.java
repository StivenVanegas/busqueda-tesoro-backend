package com.busqueda.backend.minecraft;

import java.util.Hashtable;

import javax.naming.Context;
import javax.naming.NamingException;
import javax.naming.directory.Attribute;
import javax.naming.directory.InitialDirContext;

/**
 * Dirección de un servidor de Minecraft Java. Igual que el juego, si no se indica
 * puerto se busca el registro DNS {@code _minecraft._tcp.<host>} y, si no existe,
 * se usa el 25565.
 */
public record DireccionServidor(String host, int puerto) {

	static final int PUERTO_POR_DEFECTO = 25565;

	public static DireccionServidor resolver(String hostConfigurado, Integer puertoConfigurado) {
		String host = hostConfigurado.strip();
		int separador = host.lastIndexOf(':');
		if (separador > 0) {
			return new DireccionServidor(host.substring(0, separador), Integer.parseInt(host.substring(separador + 1)));
		}
		if (puertoConfigurado != null) {
			return new DireccionServidor(host, puertoConfigurado);
		}
		return buscarRegistroSrv(host);
	}

	private static DireccionServidor buscarRegistroSrv(String host) {
		var entorno = new Hashtable<String, String>();
		entorno.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.dns.DnsContextFactory");
		entorno.put("com.sun.jndi.dns.timeout.initial", "2000");
		entorno.put("com.sun.jndi.dns.timeout.retries", "1");
		try {
			var contexto = new InitialDirContext(entorno);
			try {
				Attribute srv = contexto.getAttributes("_minecraft._tcp." + host, new String[] { "SRV" }).get("SRV");
				if (srv != null && srv.size() > 0) {
					// Formato: "prioridad peso puerto destino."
					String[] partes = srv.get(0).toString().split(" ");
					String destino = partes[3].endsWith(".") ? partes[3].substring(0, partes[3].length() - 1) : partes[3];
					return new DireccionServidor(destino, Integer.parseInt(partes[2]));
				}
			}
			finally {
				contexto.close();
			}
		}
		catch (NamingException | RuntimeException ex) {
			// Sin registro SRV: se usa el puerto por defecto
		}
		return new DireccionServidor(host, PUERTO_POR_DEFECTO);
	}
}

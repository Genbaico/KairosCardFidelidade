package br.com.kairoscartaofidelidade.dto;

import br.com.kairoscartaofidelidade.model.Cliente;

public record ClienteDTOResponse(
		String codCliente,
		String nome,
		String email,
		int carimbos,
		int cartoesCompletos,
		int pontos,
		int nivel
		) {
	
	private static final int CARIMBOS_POR_CARTAO = 10;
	private static final int PONTOS_POR_CARIMBO = 10;
	private static final int PONTOS_POR_CARTAO = 50;
	private static final int PONTOS_POR_NIVEL = 1000;
	
	public static ClienteDTOResponse de(Cliente c) {
		int totalCarimbos = c.getCartoesCompletos() * CARIMBOS_POR_CARTAO + c.getCarimbos();
		int pontos = totalCarimbos * PONTOS_POR_CARIMBO + c.getCartoesCompletos() * PONTOS_POR_CARTAO;
		
		int nivel = pontos <= PONTOS_POR_NIVEL ? 1 : (pontos -1) / PONTOS_POR_NIVEL + 1;
		
		return new ClienteDTOResponse(
				c.getCodCliente(),
                c.getNome(),
                c.getEmail(),
                c.getCarimbos(),
                c.getCartoesCompletos(),
                pontos,
                nivel);
	}
	
}

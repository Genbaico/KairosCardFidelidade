package br.com.kairoscartaofidelidade.dto;

public record CarimboDTOResponse(
		String nomeCliente,
		String codCliente,
		int carimbos,
		int cartoesCompletos,
		boolean completouCartao,
		String mensagem
		) {

}

package br.com.kairoscartaofidelidade.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import br.com.kairoscartaofidelidade.model.Cliente;

@Repository
public interface ClienteRepository extends JpaRepository<Cliente, UUID> {
	
	Optional<Cliente> findByEmail(String email);
	
	boolean existsByEmail(String email);
	
	boolean existsByCpf(String cpf);
	
	boolean existsByCodCliente(String codCliente);
	
	@Query("SELECT COALESCE(SUM(c.cartoesCompletos), 0) FROM Cliente c")
	long somarCartoesCompletos();
	
}

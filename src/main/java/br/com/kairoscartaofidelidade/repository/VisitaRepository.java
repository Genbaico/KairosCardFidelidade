package br.com.kairoscartaofidelidade.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import br.com.kairoscartaofidelidade.model.Visita;

@Repository
public interface VisitaRepository extends JpaRepository<Visita, Long> {

	List<Visita> findTop20ByClienteIdOrderByDataDesc(UUID cliente);
	
	boolean existsByClienteIdAndDataBetween(UUID cliente, LocalDateTime inicio, LocalDateTime fim);
	
	long countByDataBetween(LocalDateTime inicio, LocalDateTime fim);
	
	@EntityGraph(attributePaths = {"cliente", "admin"})
	List<Visita> findTop10ByOrderByDataDesc();
	
}

package it.cngei.assemblee.repositories;

import it.cngei.assemblee.entities.Votazione;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface VotazioneRepository extends JpaRepository<Votazione, Long> {
  @Query("select v from Votazione v where v.idAssemblea = ?1 order by v.id desc")
  List<Votazione> findAllByIdAssemblea(Long idAssemblea);

  @Query("select v from Votazione v where v.idAssemblea = ?1 and v.terminata = true " +
      "order by v.id desc limit 1")
  Optional<Votazione> findUltimaTerminata(Long idAssemblea);

  @Transactional
  @Modifying
  @Query("update Votazione v set v.terminata = true, v.presenti = ?3 " +
      "where v.idAssemblea = ?1 and v.id = ?2 and v.terminata = false")
  int termina(Long idAssemblea, Long idVotazione, long presenti);
}

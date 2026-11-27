package it.cngei.assemblee.controllers;

import it.cngei.assemblee.configuration.KcSecurityConfig;
import it.cngei.assemblee.entities.Assemblea;
import it.cngei.assemblee.repositories.AssembleeRepository;
import it.cngei.assemblee.repositories.SocioRepository;
import it.cngei.assemblee.repositories.VotazioneRepository;
import it.cngei.assemblee.repositories.VotiRepository;
import it.cngei.assemblee.services.AssembleaService;
import it.cngei.assemblee.state.AssembleaState;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VotazioniController.class)
@Import(KcSecurityConfig.class)
@MockitoBean(types = {VotazioneRepository.class, VotiRepository.class, SocioRepository.class,
    AssembleaState.class, MessageController.class, AssembleaService.class, JwtDecoder.class,
    ClientRegistrationRepository.class})
class PublicResultsSecurityTest {
  @Autowired MockMvc mvc;
  @MockitoBean AssembleeRepository assemblee;

  @Test
  void onlyThePublicResultsGetAllowsAnonymousAccess() throws Exception {
    when(assemblee.findById(1L)).thenReturn(Optional.of(Assemblea.builder().id(1L).nome("Prova").build()));
    mvc.perform(get("/assemblea/1/votazione/ultima/risultati")).andExpect(status().isOk());
    mvc.perform(get("/assemblea/1/votazione/2/risultati").accept(MediaType.TEXT_HTML))
        .andExpect(status().is3xxRedirection());
    mvc.perform(post("/assemblea/1/votazione/ultima/risultati").accept(MediaType.TEXT_HTML))
        .andExpect(status().is3xxRedirection());
  }
}

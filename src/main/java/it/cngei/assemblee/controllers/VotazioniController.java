package it.cngei.assemblee.controllers;

import it.cngei.assemblee.dtos.MessageModel;
import it.cngei.assemblee.dtos.VotazioneEditModel;
import it.cngei.assemblee.entities.Assemblea;
import it.cngei.assemblee.entities.Socio;
import it.cngei.assemblee.entities.Votazione;
import it.cngei.assemblee.entities.Voto;
import it.cngei.assemblee.enums.TipoMessaggio;
import it.cngei.assemblee.enums.TipoVotazione;
import it.cngei.assemblee.repositories.AssembleeRepository;
import it.cngei.assemblee.repositories.SocioRepository;
import it.cngei.assemblee.repositories.VotazioneRepository;
import it.cngei.assemblee.repositories.VotiRepository;
import it.cngei.assemblee.services.AssembleaService;
import it.cngei.assemblee.state.AssembleaState;
import it.cngei.assemblee.utils.Utils;
import jakarta.servlet.http.HttpServletResponse;
import lombok.Data;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Controller
@RequestMapping("/assemblea/{id}/votazione")
public class VotazioniController {
  private final AssembleeRepository assembleeRepository;
  private final VotazioneRepository votazioneRepository;
  private final VotiRepository votiRepository;
  private final SocioRepository socioRepository;
  private final AssembleaState assembleaState;
  private final MessageController messageController;
  private final AssembleaService assembleaService;

  public VotazioniController(AssembleeRepository assembleeRepository, VotazioneRepository votazioneRepository, VotiRepository votiRepository, SocioRepository socioRepository, AssembleaState assembleaState, MessageController messageController, AssembleaService assembleaService) {
    this.assembleeRepository = assembleeRepository;
    this.votazioneRepository = votazioneRepository;
    this.votiRepository = votiRepository;
    this.socioRepository = socioRepository;
    this.assembleaState = assembleaState;
    this.messageController = messageController;
    this.assembleaService = assembleaService;
  }

  @ModelAttribute(name = "votazioneModel")
  public VotazioneEditModel votazioneModel() {
    return new VotazioneEditModel();
  }

  @GetMapping("/crea")
  public String getVotazioneView(Model model, @PathVariable("id") Long id) {
    var assemblea = assembleaService.getAssemblea(id);
    model.addAttribute("assemblea", assemblea);
    return "votazioni/create";
  }

  @PostMapping("/crea")
  public String createVotazione(@ModelAttribute("votazioneModel") VotazioneEditModel votazioneModel,
      BindingResult bindingResult, @PathVariable("id") Long id, Principal principal, Model model) {
    var idUtente = Utils.getUserIdFromPrincipal(principal);
    assembleaService.checkIsAdmin(id, idUtente);
    if (votazioneModel.getNumeroScelte() == null || votazioneModel.getNumeroScelte() < 1) {
      bindingResult.rejectValue("numeroScelte", "votazione.numeroScelte", "Il numero massimo di scelte deve essere almeno 1.");
    }
    if (bindingResult.hasErrors()) {
      model.addAttribute("assemblea", assembleaService.getAssemblea(id));
      return "votazioni/create";
    }
    var scelte = Arrays.stream(votazioneModel.getScelte().split("\n")).map(String::trim).filter(x -> !x.isBlank()).collect(Collectors.toList());
    scelte.add("Astenuto");
    var newVotazione = Votazione.builder()
        .idAssemblea(id)
        .quesito(votazioneModel.getQuesito())
        .descrizione(votazioneModel.getDescrizione())
        .tipoVotazione(votazioneModel.isVotoPalese() ? TipoVotazione.PALESE : TipoVotazione.SEGRETO)
        .scelte(scelte.toArray(String[]::new))
        .numeroScelte(votazioneModel.getNumeroScelte())
        .quorum(votazioneModel.getQuorum())
        .quorumPerOpzione(votazioneModel.getQuorumPerOpzione())
        .aperta(votazioneModel.isAperta())
        .statutaria(votazioneModel.isStatutaria())
        .terminata(false)
        .build();
    votazioneRepository.save(newVotazione);
    messageController.send(MessageModel.builder().idAssemblea(id).tipoMessaggio(TipoMessaggio.VOTAZIONE).build());

    return "redirect:/assemblea/" + id;
  }

  @GetMapping("/{idVotazione}/apri")
  public String apriVotazione(@PathVariable("id") Long id, @PathVariable("idVotazione") Long idVotazione, Principal principal) {
    assembleaService.checkIsAdmin(id, Utils.getUserIdFromPrincipal(principal));
    var votazione = votazioneRepository.getById(idVotazione);
    votazione.setAperta(true);
    votazioneRepository.save(votazione);

    return "redirect:/assemblea/" + id;
  }

  @GetMapping("/{idVotazione}/termina")
  public String terminaVotazione(@PathVariable("id") Long id, @PathVariable("idVotazione") Long idVotazione) {
    var assemblea = assembleeRepository.findById(id);
    if (assemblea.isEmpty()) {
      return "redirect:/";
    }
    Map.Entry<Long, Long> presentiTotali = assembleaService.getPresentiTotali(id);
    if (votazioneRepository.termina(id, idVotazione, presentiTotali.getKey() + presentiTotali.getValue()) > 0) {
      messageController.send(MessageModel.builder().idAssemblea(id).tipoMessaggio(TipoMessaggio.VOTAZIONE).build());
    }

    return "redirect:/assemblea/" + id + "/votazione/" + idVotazione + "/risultati";
  }

  @GetMapping("/{idVotazione}/risultati")
  public String getVotazioneView(Model model, @PathVariable("id") Long id, @PathVariable("idVotazione") Long idVotazione) {
    var assemblea = assembleaService.getAssemblea(id);
    var maybeVotazione = votazioneRepository.findById(idVotazione);
    var votazione = maybeVotazione.get();
    var voti = votiRepository.findAllByIdVotazione(idVotazione).stream()
        .peek(x -> x.setId(x.getId().split("-")[0])).collect(Collectors.toList());
    var isPalese = votazione.getTipoVotazione() == TipoVotazione.PALESE;

    addRiepilogo(model, assemblea, votazione, voti);
    model.addAttribute("idAssemblea", id);
    model.addAttribute("voti", voti.stream().peek(x -> {
      if (isPalese) {
        x.setId(socioRepository.findById(Long.valueOf(x.getId())).map(Socio::getNome).orElse(x.getId()));
      }
    }).collect(Collectors.toList()));
    return "votazioni/risultati";
  }

  @GetMapping("/ultima/risultati")
  public String getRisultatiPubblici(@PathVariable("id") Long id, Model model, HttpServletResponse response) {
    var assemblea = assembleeRepository.findById(id);
    if (assemblea.isEmpty()) {
      response.setStatus(HttpServletResponse.SC_NOT_FOUND);
    } else {
      model.addAttribute("nomeAssemblea", assemblea.get().getNome());
      votazioneRepository.findUltimaTerminata(id).ifPresent(votazione ->
          addRiepilogo(model, assemblea.get(), votazione, votiRepository.findAllByIdVotazione(votazione.getId())));
    }
    return "votazioni/risultatiPubblici";
  }

  private void addRiepilogo(Model model, Assemblea assemblea, Votazione votazione, List<Voto> voti) {
    var inProprio = IntStream.range(0, votazione.getScelte().length)
        .mapToLong(i -> voti.stream().filter(x -> !x.isPerDelega() && Arrays.stream(x.getScelte()).anyMatch(y -> y == i)).count()).toArray();
    var perDelega = IntStream.range(0, votazione.getScelte().length)
        .mapToLong(i -> voti.stream().filter(x -> x.isPerDelega() && Arrays.stream(x.getScelte()).anyMatch(y -> y == i)).count()).toArray();

    model.addAttribute("quorumRaggiunto", true);
    Long baseQuorum = votazione.isStatutaria() ? assemblea.getTotaleDelegati() : votazione.getPresenti();
    if (votazione.isTerminata() && votazione.getScelte().length == 3 && votazione.getQuorum() != null && baseQuorum != null) {
      var maxVoti = IntStream.range(0, votazione.getScelte().length)
          .mapToLong(i -> voti.stream().filter(x -> Arrays.stream(x.getScelte()).anyMatch(y -> y == i)).count()).max().getAsLong();
      var percentualeVoti = ((double) maxVoti) / baseQuorum;
      if (percentualeVoti <= ((double) votazione.getQuorum() / 100)) {
        model.addAttribute("quorumRaggiunto", false);
      }
    }

    List<OpzioneModel> opzioni = new ArrayList<>();
    for (int i = 0; i < votazione.getScelte().length; i++) {
      OpzioneModel opzioneModel = new OpzioneModel();
      opzioneModel.setTitolo(votazione.getScelte()[i]);
      opzioneModel.setInProprio(inProprio[i]);
      opzioneModel.setPerDelega(perDelega[i]);
      opzioneModel.setTotale(opzioneModel.inProprio + opzioneModel.perDelega);
      opzioni.add(opzioneModel);
    }

    if(votazione.getScelte().length >= 3) {
      opzioni = opzioni.stream().sorted(Comparator.comparingLong(x -> -x.totale)).toList();
    }

    model.addAttribute("votazione", votazione);
    model.addAttribute("opzioni", opzioni);
  }

  @Data
  static class OpzioneModel {
    private String titolo;
    private Long inProprio;
    private Long perDelega;
    private Long totale;
  }
}

package com.leadway.service;

import com.leadway.dto.request.InteracaoRequestDTO;
import com.leadway.dto.request.NotaLeadRequestDTO;
import com.leadway.dto.response.InteracaoResponseDTO;
import com.leadway.entity.*;
import com.leadway.repository.ContatoRepository;
import com.leadway.repository.EtapaRepository;
import com.leadway.repository.InteracaoRepository;
import com.leadway.repository.LeadRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class InteracaoServiceTest {

    @Mock
    InteracaoRepository interacaoRepository;
    @Mock
    LeadRepository leadRepository;
    @Mock
    ContatoRepository contatoRepository;
    @Mock
    EtapaRepository etapaRepository;
    @Mock
    LeadService leadService;

    @InjectMocks
    InteracaoService interacaoService;


    @Nested
    @DisplayName("listar()")
    class ListarTest {

        @Test
        @DisplayName("Dado um Lead existente com interações, quando listar, deve retornar as interações ordenadas")
        void deveRetornarInteracoesOrdenadas() {
            Lead lead = new Lead();
            lead.setId(1);

            Interacao interacaoAntiga = new Interacao();
            interacaoAntiga.setLead(lead);
            interacaoAntiga.setTipo("LIGACAO");
            interacaoAntiga.setDescricao("Primeira interação");
            interacaoAntiga.setDataHora(LocalDateTime.of(2026, 12, 1, 10, 0));

            Interacao interacaoRecente = new Interacao();
            interacaoRecente.setLead(lead);
            interacaoRecente.setTipo("EMAIL");
            interacaoRecente.setDescricao("Segunda interação");
            interacaoRecente.setDataHora(LocalDateTime.of(2026, 12, 2, 10, 0));

            Mockito.when(leadRepository.findById(1))
                    .thenReturn(Optional.of(lead));
            Mockito.when(interacaoRepository.findByLead_Id(1))
                    .thenReturn(List.of(interacaoAntiga, interacaoRecente));

            List<InteracaoResponseDTO> resultado = interacaoService.listar(1);

            assertEquals(2, resultado.size());
            assertEquals("Segunda interação", resultado.get(0).descricao());
            assertEquals("Primeira interação", resultado.get(1).descricao());

            Mockito.verify(leadRepository).findById(1);
            Mockito.verify(interacaoRepository).findByLead_Id(1);
        }

        @Test
        @DisplayName("Dado um lead sem interações, quando listar, deve retornar uma lista vazia")
        void deveRetornarListaVazia() {
            Lead lead = new Lead();
            lead.setId(1);

            Mockito.when(leadRepository.findById(1))
                    .thenReturn(Optional.of(lead));
            Mockito.when(interacaoRepository.findByLead_Id(1))
                    .thenReturn(List.of());

            List<InteracaoResponseDTO> resultado = interacaoService.listar(1);

            assertNotNull(resultado);
            assertTrue(resultado.isEmpty());

            Mockito.verify(interacaoRepository).findByLead_Id(1);
        }

        @Test
        @DisplayName("Dado id inexistente, quando listar, deve lançar exceção")
        void deveLancarExcecaoQuandoLeadNaoExiste() {
            Mockito.when(leadRepository.findById(99))
                    .thenReturn(Optional.empty());

            ResponseStatusException excecao = assertThrows(
                    ResponseStatusException.class,
                    () -> interacaoService.listar(99)
            );

            assertEquals(HttpStatus.NOT_FOUND, excecao.getStatusCode());

            Mockito.verify(interacaoRepository, Mockito.never()).findByLead_Id(Mockito.any());
        }
    }

    @Nested
    @DisplayName("criar()")
    class CriarTest {

        @Test
        @DisplayName("Dado um Lead existente, quando criar, deve cadastrar a interação")
        void deveCriarInteracao() {
            Lead lead = new Lead();
            lead.setId(1);

            Vendedor vendedor = new Vendedor();
            vendedor.setNome("Maria");
            lead.setVendedor(vendedor);

            LocalDateTime dataHora = LocalDateTime.of(2026, 12, 1, 10, 0);

            InteracaoRequestDTO dto = new InteracaoRequestDTO(
                    null,
                    "LIGACAO",
                    dataHora,
                    " Cliente entrou em contato "
            );

            Mockito.when(leadRepository.findById(1))
                    .thenReturn(Optional.of(lead));
            Mockito.when(interacaoRepository.saveAndFlush(Mockito.any(Interacao.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            InteracaoResponseDTO resultado = interacaoService.criar(1, dto);

            assertNotNull(resultado);
            assertEquals(1, resultado.leadId());
            assertEquals("LIGACAO", resultado.tipo());
            assertEquals("Cliente entrou em contato", resultado.descricao());
            assertEquals(dataHora, resultado.dataHora());

            Mockito.verify(interacaoRepository).saveAndFlush(Mockito.any(Interacao.class));
        }

        @Test
        @DisplayName("Dado um contato válido, quando criar, deve associar o contato à interação")
        void deveAssociarContato() {
            Lead lead = new Lead();
            lead.setId(1);

            Lead leadDoContato = new Lead();
            leadDoContato.setId(1);

            Contato contato = Mockito.mock(Contato.class);
            Mockito.when(contato.getId()).thenReturn(10);
            Mockito.when(contato.getNome()).thenReturn("João");
            Mockito.when(contato.getLead()).thenReturn(leadDoContato);

            InteracaoRequestDTO dto = new InteracaoRequestDTO(
                    10,
                    "LIGACAO",
                    LocalDateTime.now(),
                    "Contato realizado"
            );

            Mockito.when(leadRepository.findById(1))
                    .thenReturn(Optional.of(lead));
            Mockito.when(contatoRepository.findById(10))
                    .thenReturn(Optional.of(contato));
            Mockito.when(interacaoRepository.saveAndFlush(Mockito.any(Interacao.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            InteracaoResponseDTO resultado = interacaoService.criar(1, dto);

            assertEquals(10, resultado.contatoId());
            assertEquals("João", resultado.contatoNome());

            Mockito.verify(contatoRepository).findById(10);
        }

        @Test
        @DisplayName("Dado um Lead inexistente, quando criar, deve lançar exceção e não salva")
        void deveLancarExcecaoQuandoLeadNaoExiste() {
            InteracaoRequestDTO dto = new InteracaoRequestDTO(
                    null, "LIGACAO", LocalDateTime.now(), "Contato realizado"
            );

            Mockito.when(leadRepository.findById(99))
                    .thenReturn(Optional.empty());

            ResponseStatusException excecao = assertThrows(
                    ResponseStatusException.class,
                    () -> interacaoService.criar(99, dto)
            );

            assertEquals(HttpStatus.NOT_FOUND, excecao.getStatusCode());

            Mockito.verify(interacaoRepository, Mockito.never()).saveAndFlush(Mockito.any());
        }

        @Test
        @DisplayName("Dado um contato inexistente, quando criar, deve lançar exceção e não deve salvar")
        void deveLancarExcecaoQuandoContatoNaoExiste() {
            Lead lead = new Lead();
            lead.setId(1);

            InteracaoRequestDTO dto = new InteracaoRequestDTO(
                    10, "LIGACAO", LocalDateTime.now(), "Contato realizado"
            );

            Mockito.when(leadRepository.findById(1))
                    .thenReturn(Optional.of(lead));
            Mockito.when(contatoRepository.findById(10))
                    .thenReturn(Optional.empty());

            ResponseStatusException excecao = assertThrows(
                    ResponseStatusException.class,
                    () -> interacaoService.criar(1, dto)
            );

            assertEquals(HttpStatus.NOT_FOUND, excecao.getStatusCode());

            Mockito.verify(interacaoRepository, Mockito.never()).saveAndFlush(Mockito.any());
        }

        @Test
        @DisplayName("Dado um contato de outro Lead, quando criar, deve lançar exceção e não deve salvar")
        void deveLancarExcecaoQuandoContatoPertenceOutroLead() {
            Lead lead = new Lead();
            lead.setId(1);

            Lead outroLead = new Lead();
            outroLead.setId(2);

            Contato contato = Mockito.mock(Contato.class);
            Mockito.when(contato.getLead()).thenReturn(outroLead);

            InteracaoRequestDTO dto = new InteracaoRequestDTO(
                    10, "LIGACAO", LocalDateTime.now(), "Contato realizado"
            );

            Mockito.when(leadRepository.findById(1))
                    .thenReturn(Optional.of(lead));
            Mockito.when(contatoRepository.findById(10))
                    .thenReturn(Optional.of(contato));

            ResponseStatusException excecao = assertThrows(
                    ResponseStatusException.class,
                    () -> interacaoService.criar(1, dto)
            );

            assertEquals(HttpStatus.BAD_REQUEST, excecao.getStatusCode());

            Mockito.verify(interacaoRepository, Mockito.never()).saveAndFlush(Mockito.any());
        }
    }

    @Nested
    @DisplayName("cadastrarNota()")
    class CadastrarNotaTest {

        @Test
        @DisplayName("Dado uma nota válida, quando cadastrar, deve salvar a anotação")
        void deveCadastrarNota() {
            Lead lead = new Lead();
            lead.setId(1);

            NotaLeadRequestDTO dto = new NotaLeadRequestDTO();
            dto.setTipo("ANOTACAO");
            dto.setDescricao("Cliente demonstrou interesse");

            Mockito.when(leadRepository.findById(1))
                    .thenReturn(Optional.of(lead));
            Mockito.when(interacaoRepository.saveAndFlush(Mockito.any(Interacao.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            InteracaoResponseDTO resultado = interacaoService.cadastrarNota(1, dto);

            assertNotNull(resultado);
            assertEquals(1, resultado.leadId());
            assertEquals("ANOTACAO", resultado.tipo());
            assertEquals("Cliente demonstrou interesse", resultado.descricao());
            assertNotNull(resultado.dataHora());

            Mockito.verify(interacaoRepository).saveAndFlush(Mockito.any(Interacao.class));
            Mockito.verify(leadService, Mockito.never()).registrarEtapa(Mockito.any());
        }

        @Test
        @DisplayName("Dado um tipo nulo, quando cadastrar nota, deve utilizar tipo ANOTACAO")
        void deveUtilizarTipoPadraoQuandoTipoNulo() {
            Lead lead = new Lead();
            lead.setId(1);

            NotaLeadRequestDTO dto = new NotaLeadRequestDTO();
            dto.setTipo(null);
            dto.setDescricao("Cliente demonstrou interesse");

            Mockito.when(leadRepository.findById(1))
                    .thenReturn(Optional.of(lead));
            Mockito.when(interacaoRepository.saveAndFlush(Mockito.any(Interacao.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            InteracaoResponseDTO resultado = interacaoService.cadastrarNota(1, dto);

            assertEquals("ANOTACAO", resultado.tipo());
        }

        @Test
        @DisplayName("Dado um tipo em branco, quando cadastrar nota, deve utilizar tipo ANOTACAO")
        void deveUtilizarTipoPadraoQuandoTipoEmBranco() {
            // Given
            Lead lead = new Lead();
            lead.setId(1);

            NotaLeadRequestDTO dto = new NotaLeadRequestDTO();
            dto.setTipo("   ");
            dto.setDescricao("Cliente demonstrou interesse");

            Mockito.when(leadRepository.findById(1))
                    .thenReturn(Optional.of(lead));
            Mockito.when(interacaoRepository.saveAndFlush(Mockito.any(Interacao.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            InteracaoResponseDTO resultado = interacaoService.cadastrarNota(1, dto);

            assertEquals("ANOTACAO", resultado.tipo());
        }

        @Test
        @DisplayName("Dado um tipo com espaços, quando cadastrar nota, deve remover os espaços extras")
        void deveRemoverEspacosDoTipo() {
            Lead lead = new Lead();
            lead.setId(1);

            NotaLeadRequestDTO dto = new NotaLeadRequestDTO();
            dto.setTipo("  EMAIL  ");
            dto.setDescricao("Cliente respondeu ao e-mail");

            Mockito.when(leadRepository.findById(1))
                    .thenReturn(Optional.of(lead));
            Mockito.when(interacaoRepository.saveAndFlush(Mockito.any(Interacao.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            InteracaoResponseDTO resultado = interacaoService.cadastrarNota(1, dto);

            assertEquals("EMAIL", resultado.tipo());
        }

        @Test
        @DisplayName("Dado um contato válido, quando cadastrar nota, deve associar o contato")
        void deveAssociarContato() {
            Lead lead = new Lead();
            lead.setId(1);

            Lead leadDoContato = new Lead();
            leadDoContato.setId(1);

            Contato contato = Mockito.mock(Contato.class);
            Mockito.when(contato.getId()).thenReturn(10);
            Mockito.when(contato.getNome()).thenReturn("João");
            Mockito.when(contato.getLead()).thenReturn(leadDoContato);

            NotaLeadRequestDTO dto = new NotaLeadRequestDTO();
            dto.setTipo("ANOTACAO");
            dto.setDescricao("Cliente demonstrou interesse");
            dto.setContatoId(10);

            Mockito.when(leadRepository.findById(1))
                    .thenReturn(Optional.of(lead));
            Mockito.when(contatoRepository.findById(10))
                    .thenReturn(Optional.of(contato));
            Mockito.when(interacaoRepository.saveAndFlush(Mockito.any(Interacao.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            InteracaoResponseDTO resultado = interacaoService.cadastrarNota(1, dto);

            assertEquals(10, resultado.contatoId());
            assertEquals("João", resultado.contatoNome());
        }

        @Test
        @DisplayName("Dado uma etapa diferente, quando cadastrar nota, deve alterar a etapa e registrar no histórico")
        void deveAlterarEtapaERegistrarHistorico() {
            Lead lead = new Lead();
            lead.setId(1);

            Etapa novaEtapa = Mockito.mock(Etapa.class);

            NotaLeadRequestDTO dto = new NotaLeadRequestDTO();
            dto.setTipo("ANOTACAO");
            dto.setDescricao("Cliente avançou de etapa");
            dto.setEtapaId(2);

            Mockito.when(leadRepository.findById(1))
                    .thenReturn(Optional.of(lead));
            Mockito.when(etapaRepository.findById(2))
                    .thenReturn(Optional.of(novaEtapa));
            Mockito.when(interacaoRepository.saveAndFlush(Mockito.any(Interacao.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            interacaoService.cadastrarNota(1, dto);

            assertEquals(novaEtapa, lead.getEtapa());

            Mockito.verify(leadService).registrarEtapa(lead);
        }

        @Test
        @DisplayName("Dado que o Lead já está na etapa informada, quando cadastrar nota, não deve registrar no histórico")
        void naoDeveRegistrarHistoricoQuandoEtapaForIgual() {
            Lead lead = new Lead();
            lead.setId(1);

            Etapa etapaAtual = Mockito.mock(Etapa.class);
            Etapa mesmaEtapa = Mockito.mock(Etapa.class);

            Mockito.when(etapaAtual.getId()).thenReturn(2);
            Mockito.when(mesmaEtapa.getId()).thenReturn(2);

            lead.setEtapa(etapaAtual);

            NotaLeadRequestDTO dto = new NotaLeadRequestDTO();
            dto.setTipo("ANOTACAO");
            dto.setDescricao("Cliente continua na mesma etapa");
            dto.setEtapaId(2);

            Mockito.when(leadRepository.findById(1))
                    .thenReturn(Optional.of(lead));
            Mockito.when(etapaRepository.findById(2))
                    .thenReturn(Optional.of(mesmaEtapa));
            Mockito.when(interacaoRepository.saveAndFlush(Mockito.any(Interacao.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            interacaoService.cadastrarNota(1, dto);

            Mockito.verify(leadService, Mockito.never()).registrarEtapa(Mockito.any());
        }

        @Test
        @DisplayName("Dado uma etapa inexistente, quando cadastrar nota, deve lançar exceção e não salva")
        void deveLancarExcecaoQuandoEtapaNaoExiste() {
            Lead lead = new Lead();
            lead.setId(1);

            NotaLeadRequestDTO dto = new NotaLeadRequestDTO();
            dto.setTipo("ANOTACAO");
            dto.setDescricao("Cliente demonstrou interesse");
            dto.setEtapaId(2);

            Mockito.when(leadRepository.findById(1))
                    .thenReturn(Optional.of(lead));
            Mockito.when(etapaRepository.findById(2))
                    .thenReturn(Optional.empty());

            ResponseStatusException excecao = assertThrows(
                    ResponseStatusException.class,
                    () -> interacaoService.cadastrarNota(1, dto)
            );

            assertEquals(HttpStatus.NOT_FOUND, excecao.getStatusCode());

            Mockito.verify(interacaoRepository, Mockito.never()).saveAndFlush(Mockito.any());
            Mockito.verify(leadService, Mockito.never()).registrarEtapa(Mockito.any());
        }

        @Test
        @DisplayName("Dado um contato inexistente, quando cadastrar nota, deve lançar exceção e não salva")
        void deveLancarExcecaoQuandoContatoNaoExiste() {
            Lead lead = new Lead();
            lead.setId(1);

            NotaLeadRequestDTO dto = new NotaLeadRequestDTO();
            dto.setTipo("ANOTACAO");
            dto.setDescricao("Cliente demonstrou interesse");
            dto.setContatoId(10);

            Mockito.when(leadRepository.findById(1))
                    .thenReturn(Optional.of(lead));
            Mockito.when(contatoRepository.findById(10))
                    .thenReturn(Optional.empty());

            ResponseStatusException excecao = assertThrows(
                    ResponseStatusException.class,
                    () -> interacaoService.cadastrarNota(1, dto)
            );

            assertEquals(HttpStatus.NOT_FOUND, excecao.getStatusCode());

            Mockito.verify(interacaoRepository, Mockito.never()).saveAndFlush(Mockito.any());
        }

        @Test
        @DisplayName("Dado um contato de outro lead, quando cadastrar nota, deve lançar exceção")
        void deveLancarExcecaoQuandoContatoPertenceOutroLead() {
            Lead lead = new Lead();
            lead.setId(1);

            Lead outroLead = new Lead();
            outroLead.setId(2);

            Contato contato = Mockito.mock(Contato.class);
            Mockito.when(contato.getLead()).thenReturn(outroLead);

            NotaLeadRequestDTO dto = new NotaLeadRequestDTO();
            dto.setTipo("ANOTACAO");
            dto.setDescricao("Cliente demonstrou interesse");
            dto.setContatoId(10);

            Mockito.when(leadRepository.findById(1))
                    .thenReturn(Optional.of(lead));
            Mockito.when(contatoRepository.findById(10))
                    .thenReturn(Optional.of(contato));

            // When / Then
            ResponseStatusException excecao = assertThrows(
                    ResponseStatusException.class,
                    () -> interacaoService.cadastrarNota(1, dto)
            );

            assertEquals(HttpStatus.BAD_REQUEST, excecao.getStatusCode());

            Mockito.verify(interacaoRepository, Mockito.never()).saveAndFlush(Mockito.any());
        }

        @Test
        @DisplayName("Dado um lead inexistente, quando cadastrar nota, deve lança exceção")
        void deveLancarExcecaoQuandoLeadNaoExiste() {
            NotaLeadRequestDTO dto = new NotaLeadRequestDTO();
            dto.setDescricao("Cliente demonstrou interesse");

            Mockito.when(leadRepository.findById(99))
                    .thenReturn(Optional.empty());

            ResponseStatusException excecao = assertThrows(
                    ResponseStatusException.class,
                    () -> interacaoService.cadastrarNota(99, dto)
            );

            assertEquals(HttpStatus.NOT_FOUND, excecao.getStatusCode());

            Mockito.verify(interacaoRepository, Mockito.never()).saveAndFlush(Mockito.any());
        }
    }

    @Nested
    @DisplayName("atualizar()")
    class AtualizarTest {

        @Test
        @DisplayName("Dado uma interação existente, quando atualizar, deve alterar seus dados")
        void deveAtualizarInteracao() {
            Lead lead = new Lead();
            lead.setId(1);

            Interacao interacao = new Interacao();
            interacao.setLead(lead);
            interacao.setTipo("LIGACAO");
            interacao.setDescricao("Descrição antiga");

            LocalDateTime dataHora = LocalDateTime.of(2026, 12, 3, 15, 0);

            InteracaoRequestDTO dto = new InteracaoRequestDTO(
                    null, "EMAIL", dataHora, " Nova descrição "
            );

            Mockito.when(interacaoRepository.findById(10))
                    .thenReturn(Optional.of(interacao));
            Mockito.when(interacaoRepository.saveAndFlush(Mockito.any(Interacao.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            InteracaoResponseDTO resultado = interacaoService.atualizar(1, 10, dto);

            assertEquals("EMAIL", resultado.tipo());
            assertEquals("Nova descrição", resultado.descricao());
            assertEquals(dataHora, resultado.dataHora());

            Mockito.verify(interacaoRepository).saveAndFlush(interacao);
        }

        @Test
        @DisplayName("Dado um novo contato válido, quando atualizar, deve alterar o contato")
        void deveAtualizarContato() {
            Lead lead = new Lead();
            lead.setId(1);

            Lead leadDoContato = new Lead();
            leadDoContato.setId(1);

            Contato contato = Mockito.mock(Contato.class);
            Mockito.when(contato.getId()).thenReturn(10);
            Mockito.when(contato.getNome()).thenReturn("João");
            Mockito.when(contato.getLead()).thenReturn(leadDoContato);

            Interacao interacao = new Interacao();
            interacao.setLead(lead);

            InteracaoRequestDTO dto = new InteracaoRequestDTO(
                    10, "EMAIL", LocalDateTime.now(), "Nova descrição"
            );

            Mockito.when(interacaoRepository.findById(10))
                    .thenReturn(Optional.of(interacao));
            Mockito.when(contatoRepository.findById(10))
                    .thenReturn(Optional.of(contato));
            Mockito.when(interacaoRepository.saveAndFlush(Mockito.any(Interacao.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            InteracaoResponseDTO resultado = interacaoService.atualizar(1, 10, dto);

            assertEquals(10, resultado.contatoId());
            assertEquals("João", resultado.contatoNome());
        }

        @Test
        @DisplayName("Dado contatoId nulo, quando atualizar, deve remover o contato associado")
        void deveRemoverContato() {
            Lead lead = new Lead();
            lead.setId(1);

            Interacao interacao = new Interacao();
            interacao.setLead(lead);

            InteracaoRequestDTO dto = new InteracaoRequestDTO(
                    null, "EMAIL", LocalDateTime.now(), "Nova descrição"
            );

            Mockito.when(interacaoRepository.findById(10))
                    .thenReturn(Optional.of(interacao));
            Mockito.when(interacaoRepository.saveAndFlush(Mockito.any(Interacao.class)))
                    .thenAnswer(invocacao -> invocacao.getArgument(0));

            InteracaoResponseDTO resultado = interacaoService.atualizar(1, 10, dto);

            assertNull(resultado.contatoId());
            assertNull(resultado.contatoNome());
        }

        @Test
        @DisplayName("Dado uma interação inexistente, quando atualizar, deve lançar exceção")
        void deveLancarExcecaoQuandoInteracaoNaoExiste() {
            Mockito.when(interacaoRepository.findById(10))
                    .thenReturn(Optional.empty());

            InteracaoRequestDTO dto = new InteracaoRequestDTO(
                    null, "EMAIL", LocalDateTime.now(), "Nova descrição"
            );

            ResponseStatusException excecao = assertThrows(
                    ResponseStatusException.class,
                    () -> interacaoService.atualizar(1, 10, dto)
            );

            assertEquals(HttpStatus.NOT_FOUND, excecao.getStatusCode());

            Mockito.verify(interacaoRepository, Mockito.never()).saveAndFlush(Mockito.any());
        }

        @Test
        @DisplayName("Dado uma interação de outro lead, quando atualizar, deve lançar exceção")
        void deveLancarExcecaoQuandoInteracaoPertenceOutroLead() {
            Lead outroLead = new Lead();
            outroLead.setId(2);

            Interacao interacao = new Interacao();
            interacao.setLead(outroLead);

            InteracaoRequestDTO dto = new InteracaoRequestDTO(
                    null, "EMAIL", LocalDateTime.now(), "Nova descrição"
            );

            Mockito.when(interacaoRepository.findById(10))
                    .thenReturn(Optional.of(interacao));

            ResponseStatusException excecao = assertThrows(
                    ResponseStatusException.class,
                    () -> interacaoService.atualizar(1, 10, dto)
            );

            assertEquals(HttpStatus.NOT_FOUND, excecao.getStatusCode());

            Mockito.verify(interacaoRepository, Mockito.never()).saveAndFlush(Mockito.any());
        }

        @Test
        @DisplayName("Dado um contato inexistente, quando atualizar, deve lançar exceção")
        void deveLancarExcecaoQuandoContatoNaoExiste() {
            Lead lead = new Lead();
            lead.setId(1);

            Interacao interacao = new Interacao();
            interacao.setLead(lead);

            InteracaoRequestDTO dto = new InteracaoRequestDTO(
                    10, "EMAIL", LocalDateTime.now(), "Nova descrição"
            );

            Mockito.when(interacaoRepository.findById(10))
                    .thenReturn(Optional.of(interacao));
            Mockito.when(contatoRepository.findById(10))
                    .thenReturn(Optional.empty());

            ResponseStatusException excecao = assertThrows(
                    ResponseStatusException.class,
                    () -> interacaoService.atualizar(1, 10, dto)
            );

            assertEquals(HttpStatus.NOT_FOUND, excecao.getStatusCode());

            Mockito.verify(interacaoRepository, Mockito.never()).saveAndFlush(Mockito.any());
        }

        @Test
        @DisplayName("Dado um contato de outro lead, quando atualizar, deve lançar exceção")
        void deveLancarExcecaoQuandoContatoPertenceOutroLead() {
            Lead lead = new Lead();
            lead.setId(1);

            Lead outroLead = new Lead();
            outroLead.setId(2);

            Contato contato = Mockito.mock(Contato.class);
            Mockito.when(contato.getLead()).thenReturn(outroLead);

            Interacao interacao = new Interacao();
            interacao.setLead(lead);

            InteracaoRequestDTO dto = new InteracaoRequestDTO(
                    10, "EMAIL", LocalDateTime.now(), "Nova descrição"
            );

            Mockito.when(interacaoRepository.findById(10))
                    .thenReturn(Optional.of(interacao));
            Mockito.when(contatoRepository.findById(10))
                    .thenReturn(Optional.of(contato));

            ResponseStatusException excecao = assertThrows(
                    ResponseStatusException.class,
                    () -> interacaoService.atualizar(1, 10, dto)
            );

            assertEquals(HttpStatus.BAD_REQUEST, excecao.getStatusCode());

            Mockito.verify(interacaoRepository, Mockito.never()).saveAndFlush(Mockito.any());
        }
    }

    @Nested
    @DisplayName("excluir()")
    class ExcluirTest {

        @Test
        @DisplayName("Dado uma interação existente, quando excluir, deve remover a interação")
        void deveExcluirInteracao() {
            Lead lead = new Lead();
            lead.setId(1);

            Interacao interacao = new Interacao();
            interacao.setLead(lead);

            Mockito.when(interacaoRepository.findById(10))
                    .thenReturn(Optional.of(interacao));

            interacaoService.excluir(1, 10);

            Mockito.verify(interacaoRepository).delete(interacao);
        }

        @Test
        @DisplayName("Dado uma interação inexistente, quando excluir, deve lançar exceção e não deve remover")
        void deveLancarExcecaoQuandoInteracaoNaoExiste() {
            Mockito.when(interacaoRepository.findById(10))
                    .thenReturn(Optional.empty());

            ResponseStatusException excecao = assertThrows(
                    ResponseStatusException.class,
                    () -> interacaoService.excluir(1, 10)
            );

            assertEquals(HttpStatus.NOT_FOUND, excecao.getStatusCode());

            Mockito.verify(interacaoRepository, Mockito.never()).delete(Mockito.any(Interacao.class));
        }

        @Test
        @DisplayName("Dado uma interação de outro lead, quando excluir, deve lançar exceção e não deve remover")
        void deveLancarExcecaoQuandoInteracaoPertenceOutroLead() {
            Lead outroLead = new Lead();
            outroLead.setId(2);

            Interacao interacao = new Interacao();
            interacao.setLead(outroLead);

            Mockito.when(interacaoRepository.findById(10))
                    .thenReturn(Optional.of(interacao));

            ResponseStatusException excecao = assertThrows(
                    ResponseStatusException.class,
                    () -> interacaoService.excluir(1, 10)
            );

            assertEquals(HttpStatus.NOT_FOUND, excecao.getStatusCode());

            Mockito.verify(interacaoRepository, Mockito.never()).delete(Mockito.any(Interacao.class));
        }
    }
}
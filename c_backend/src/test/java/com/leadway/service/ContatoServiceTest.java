package com.leadway.service;

import com.leadway.dto.request.AtualizarContatoRequestDTO;
import com.leadway.dto.request.ContatoRequestDTO;
import com.leadway.entity.Contato;
import com.leadway.entity.Lead;
import com.leadway.exception.*;
import com.leadway.repository.ContatoRepository;
import com.leadway.repository.LeadRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class ContatoServiceTest {

    @Mock
    ContatoRepository contatoRepository;

    @Mock
    LeadRepository leadRepository;

    @InjectMocks
    ContatoService contatoService;

    @Nested
    @DisplayName("Teste de listagem por termo")
    public class ListagemPorTermoTest {

        @Test
        @DisplayName("Fornecer um termo válido resultará em uma listagem filtrada")
        void fornecerUmTermoVálidoResultaraEmUmaListagemFiltradaTest() {

            Integer leadId = 2;
            String termo = "Pedro";
            Contato contato = new Contato();
            contato.setNome("Pedro Henrique");
            List<Contato> lista = List.of(contato);

            Mockito.when(contatoRepository.findByFiltros(termo, leadId)).thenReturn(lista);

            List<Contato> resultado = contatoService.listarPorFiltro(termo, leadId);

            assertEquals(1, resultado.size());
            assertSame(contato, resultado.getFirst());
            Mockito.verify(contatoRepository).findByFiltros(termo, leadId);
        }

    }

    @Nested
    @DisplayName("Teste de cadastro de contato")
    public class SalvarContatoTest{

        @Test
        @DisplayName("Quando o contato informar dados válidos, deve retornar corretamente")
        void informarDadosValidosDeveCadastrarContatoCorretamenteTest(){

            Lead lead = new Lead();
            lead.setId(1);

            ContatoRequestDTO dto = new ContatoRequestDTO();
            dto.setNome("Paulo");
            dto.setEmail("paulo@email.com");
            dto.setWhatsapp("11222222222");
            dto.setLeadId(1);

            Mockito.when(contatoRepository.existsByEmailIgnoreCase(dto.getEmail())).thenReturn(false);
            Mockito.when(leadRepository.findById(dto.getLeadId())).thenReturn(Optional.of(lead));

            Contato salvo = contatoService.salvar(dto);

            assertEquals("Paulo", salvo.getNome());
            assertEquals("paulo@email.com", salvo.getEmail());
            assertEquals("11222222222", salvo.getWhatsapp());

            Mockito.verify(contatoRepository).save(salvo);
        }

        @Test
        @DisplayName("Quando tentar cadastrar com e-mail já existente, deve lançar uma Exception")
        void informarEmailJaExistenteDeveLancarExcecaoTest(){

            ContatoRequestDTO dto = new ContatoRequestDTO();
            dto.setEmail("teste@email.com");

            Mockito.when(contatoRepository.existsByEmailIgnoreCase(dto.getEmail())).thenReturn(true);

            assertThrows(EmailJaCadastradoException.class, () -> contatoService.salvar(dto));
            Mockito.verify(contatoRepository, Mockito.never()).save(Mockito.any());
        }

        @Test
        @DisplayName("Informar ID de lead inexistente deve lançar LeadNaoEncontradoException")
        void informarIDdeLeadInexistenteDeveLancarLeadNaoEncontradoExceptionTest(){

            Integer leadId = 3;
            ContatoRequestDTO dto = new ContatoRequestDTO();
            dto.setLeadId(leadId);

            Mockito.when(leadRepository.findById(dto.getLeadId())).thenReturn(Optional.empty());

            assertThrows(LeadNaoEncontradoException.class, () -> contatoService.salvar(dto));
            Mockito.verify(contatoRepository, Mockito.never()).save(Mockito.any());
        }
    }

    @Nested
    @DisplayName("Teste de renovação de dados do contato")
    public class RenovarContatoTest {

        @Test
        @DisplayName("Quando informar dados válidos, deve atualizar o contato corretamente")
        void informarDadosValidosDeveAtualizarCorretamenteTest() {

            Integer id = 3;
            Integer leadId = 2;

            Lead lead = new Lead();
            lead.setId(leadId);
            lead.setAtivo(true);

            Contato contato = new Contato();
            contato.setLead(lead);
            contato.setEmail("antigo@email.com");
            contato.setCargo("ANALISTA");
            contato.setWhatsapp("11555555555");
            contato.setAtivo(true);

            AtualizarContatoRequestDTO dto = new AtualizarContatoRequestDTO();
            dto.setEmail("novo@email.com");
            dto.setCargo("VENDEDOR");
            dto.setWhatsapp("11666666666");
            dto.setAtivo(false);

            Mockito.when(contatoRepository.findById(id)).thenReturn(Optional.of(contato));
            Mockito.when(contatoRepository.existsByEmailIgnoreCase("novo@email.com")).thenReturn(false);
            Mockito.when(contatoRepository.save(Mockito.any(Contato.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            Contato atualizado = contatoService.renovar(leadId, id, dto);

            assertNotNull(atualizado);
            assertEquals("novo@email.com", atualizado.getEmail());
            assertEquals("VENDEDOR", atualizado.getCargo());
            assertEquals("11666666666", atualizado.getWhatsapp());
            assertFalse(atualizado.getAtivo());
            assertEquals(leadId, atualizado.getLead().getId());

            Mockito.verify(contatoRepository).save(contato);
        }

        @Test
        @DisplayName("Informar ID de contato inexistente deve lançar ContatoNaoEncontradoException")
        void informarIDdeContatoInexistenteDeveLancarExcecaoTest(){

            Integer id = 3;
            Integer leadId = 2;
            AtualizarContatoRequestDTO dto = new AtualizarContatoRequestDTO();
            Contato contato = new Contato();

            Mockito.when(contatoRepository.findById(id)).thenReturn(Optional.empty());

            assertThrows(ContatoNaoExistenteException.class, () -> contatoService.renovar(leadId, id, dto));
            Mockito.verify(contatoRepository, Mockito.never()).save(Mockito.any());
        }

        @Test
        @DisplayName("Informar ID de lead diferente do cadastrado no contato deve lançar LeadDiferenteException")
        void informarIDdeLeadDiferenteDoCadastradoNoContatoDeveLancarLeadDiferenteExceptionTest(){

            Integer id = 2;
            Integer leadIdCorreto = 3;
            Integer leadIdErrado = 6;
            Lead lead = new Lead();
            lead.setId(leadIdCorreto);
            Contato contato = new Contato();
            contato.setLead(lead);
            AtualizarContatoRequestDTO dto = new AtualizarContatoRequestDTO();

            Mockito.when(contatoRepository.findById(id)).thenReturn(Optional.of(contato));

            assertThrows(LeadDiferenteException.class, () -> contatoService.renovar(leadIdErrado, id, dto));

            Mockito.verify(contatoRepository).findById(id);
            Mockito.verify(contatoRepository, Mockito.never()).save(Mockito.any(Contato.class));
        }

        @Test
        @DisplayName("Atualizar contato com lead inativo no momento deve lançar InativoException")
        void atualizarContatoComLeadInativoNoMomentoDeveLancarInativoExceptionTest(){

            Integer id = 2;
            Integer leadId = 3;
            Lead lead = new Lead();
            lead.setId(leadId);
            lead.setAtivo(false);
            Contato contato = new Contato();
            contato.setLead(lead);
            AtualizarContatoRequestDTO dto = new AtualizarContatoRequestDTO();

            Mockito.when(contatoRepository.findById(id)).thenReturn(Optional.of(contato));

            assertThrows(InativoException.class, () -> contatoService.renovar(leadId, id, dto));

            Mockito.verify(contatoRepository).findById(id);
            Mockito.verify(contatoRepository, Mockito.never()).save(Mockito.any(Contato.class));
        }

        @Test
        @DisplayName("Informar e-mail já existente deve lançar EmailJaCadastradoException")
        void informarEmailJaExistenteDeveLancarEmailJaCadastradoExceptionTest(){

            AtualizarContatoRequestDTO dto = new AtualizarContatoRequestDTO();
            dto.setEmail("igual@email.com");
            Integer id = 2;
            Integer leadId = 3;
            Lead lead = new Lead();
            lead.setId(leadId);
            Contato contato = new Contato();
            contato.setEmail("antigo@email.com");
            contato.setLead(lead);

            Mockito.when(contatoRepository.findById(id)).thenReturn(Optional.of(contato));
            Mockito.when(contatoRepository.existsByEmailIgnoreCase(dto.getEmail())).thenReturn(true);

            assertThrows(EmailJaCadastradoException.class, () -> contatoService.renovar(leadId, id, dto));

            Mockito.verify(contatoRepository).findById(id);
            Mockito.verify(contatoRepository).existsByEmailIgnoreCase("igual@email.com");
            Mockito.verify(contatoRepository, Mockito.never()).save(Mockito.any(Contato.class));
        }
    }

    @Nested
    @DisplayName("Testes para atualização do lead do contato")
    public class AtualizarLeadContatoTest{

        @Test
        @DisplayName("Informar um novo ID válido de lead deve permitir atualizar o dado de lead do contato")
        void informarNovoIDdeLeadValidoDeveAtualizarCorretamenteTest(){

            Lead leadAntigo = new Lead();
            leadAntigo.setId(3);

            Integer contatoId = 2;
            Contato contato = new Contato();
            contato.setLead(leadAntigo);

            Integer leadId = 4;
            Lead leadNovo = new Lead();
            leadNovo.setId(leadId);

            Mockito.when(contatoRepository.findById(contatoId)).thenReturn(Optional.of(contato));
            Mockito.when(leadRepository.findById(leadId)).thenReturn(Optional.of(leadNovo));
            Mockito.when(contatoRepository.save(Mockito.any(Contato.class))).thenAnswer(inv -> inv.getArgument(0));

            Contato atualizado = contatoService.renovarLead(contatoId, leadId);

            assertSame(leadNovo, atualizado.getLead());
            assertEquals(leadId, atualizado.getLead().getId());

            Mockito.verify(leadRepository).findById(leadId);
            Mockito.verify(contatoRepository).save(contato);
        }

        @Test
        @DisplayName("Informar ID de contato inexistente deve lançar ContatoNaoExistenteException")
        void informarIDdeContatoInexistenteDeveLancarContatoNaoExistenteExceptionTest(){

            Integer id = 4;
            Integer leadId = 2;

            Mockito.when(contatoRepository.findById(id)).thenReturn(Optional.empty());

            assertThrows(ContatoNaoExistenteException.class, () -> contatoService.renovarLead(4, 2));

            Mockito.verify(contatoRepository, Mockito.never()).save(Mockito.any());
        }
    }

        @Nested
        @DisplayName("Testes de apagamento de contato")
        public class ApagarContatoTest {

            @Test
            @DisplayName("Fornecer ID de um contato existente deve permitir sua exclusão")
            void fornecerIDValidoDevePermitirApagarCorretamenteTest() {

                Integer id = 1;

                Mockito.when(contatoRepository.existsById(id)).thenReturn(true);
                Mockito.doNothing().when(contatoRepository).deleteById(id);

                contatoService.apagar(id);

                Mockito.verify(contatoRepository, Mockito.times(1)).existsById(id);
            }

            @Test
            @DisplayName("Informar ID de contato inexistente deve lançar ContatoNaoExistenteException")
            void informarIDdeContatoInexistenteDeveLancarContatoNaoExistenteExceptionTest(){

                Integer id = 7;

                Mockito.when(contatoRepository.existsById(id)).thenReturn(false);

                assertThrows(ContatoNaoExistenteException.class, () -> contatoService.apagar(id));
                Mockito.verify(contatoRepository, Mockito.never()).deleteById(id);
            }
        }
}

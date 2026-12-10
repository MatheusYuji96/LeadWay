package com.leadway.service;

import com.leadway.dto.request.ContatoRequestDTO;
import com.leadway.entity.Cargo;
import com.leadway.entity.Contato;
import com.leadway.entity.Lead;
import com.leadway.exception.EmailJaCadastradoException;
import com.leadway.mapper.ContatoMapper;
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

    }

}
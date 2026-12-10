package com.leadway.service;

import com.leadway.dto.request.CadastroLeadRequestDTO;
import com.leadway.entity.*;
import com.leadway.exception.LeadNaoEncontradoException;
import com.leadway.exception.LeadVazioException;
import com.leadway.exception.VendedorNaoEncontradoException;
import com.leadway.mapper.CadastroLeadMapper;
import com.leadway.repository.*;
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
class LeadServiceTest {

    @Mock
    LeadRepository leadRepository;
    @Mock
    LeadEtapaHistoricoRepository historicoRepository;
    @Mock
    EtapaRepository etapaRepository;
    @Mock
    SetorRepository setorRepository;
    @Mock
    VendedorRepository vendedorRepository;
    @Mock
    CadastroLeadMapper cadastroLeadMapper = new CadastroLeadMapper();
    @Mock
    EnderecoRepository enderecoRepository;
    @Mock
    LogRepository logRepository;
    @Mock
    CepService cepService;

    @InjectMocks
    LeadService leadService;

    @Nested
    @DisplayName("Teste de listagem por Id")
    public class ListarPorIdTest{

        @Test
        @DisplayName("Informar um ID válido deve permitir fazer uma listagem do lead")
        void fazerListagemComIdValidoDeveRetornarCorretamenteTest(){

            Lead lead = new Lead();
            lead.setId(2);

            Mockito.when(leadRepository.findById(Mockito.anyInt())).thenReturn(Optional.of(lead));

            Lead listar = leadService.listarId(lead.getId());

            assertEquals(lead, listar);
        }

        @Test
        @DisplayName("Informar um ID inválido deve lançar a LeadNaoEncontradoException")
        void listarComIdInvalidoDeveLancarExcecaoTest(){

            Lead lead = new Lead();
            lead.setId(-2);
            Optional<Lead> leadOptional = Optional.empty();

            Mockito.when(leadRepository.findById(Mockito.anyInt())).thenReturn(leadOptional);

            assertThrows(LeadNaoEncontradoException.class, () -> leadService.listarId(lead.getId()));
        }
    }

    @Nested
    @DisplayName("Teste de cadastro de lead")
    public class SalvarLeadTest{

        @Test
        @DisplayName("Informar dados válidos deve permitir o cadastramento correto do lead")
        void cadastrarComDadosValidosDeveSalvarCorretamenteTest(){
            Vendedor vendedor = new Vendedor();
            vendedor.setId(1);
            vendedor.setEmail("fulano@email.com");
            vendedor.setNome("José Alves");
            vendedor.setCodVendedor("AT-011");
            vendedor.setAtivo(true);

            CadastroLeadRequestDTO.EnderecoDto enderecoDto = new CadastroLeadRequestDTO.EnderecoDto();
            enderecoDto.setCep("00000000");
            enderecoDto.setBairro("Vila José");
            enderecoDto.setCidade("Álvares Penteado");
            enderecoDto.setEstado("SP");
            enderecoDto.setPais("Brasil");
            enderecoDto.setNumero("100");
            enderecoDto.setRua("Rua das Flores");

            Endereco endereco =  new Endereco();
            CadastroLeadRequestDTO requestDTO = new CadastroLeadRequestDTO();

            requestDTO.setCnpj("30300300000111");
            requestDTO.setEmail("testing@email.com");
            requestDTO.setNomeFantasia("EmpresaTeste");
            requestDTO.setRazaoSocial("Teste LTDA.");
            requestDTO.setPotencial(2);
            requestDTO.setVendedorId(1);
            requestDTO.setSetorId(2);
            requestDTO.setEtapaId(1);
            requestDTO.setEndereco(enderecoDto);

            Lead lead = new Lead();
            lead.setCnpj("30300300000111");
            lead.setEmail("testing@email.com");
            lead.setNomeFantasia("EmpresaTeste");
            lead.setRazaoSocial("Teste LTDA.");
            lead.setPotencial(2);
            lead.setVendedor(vendedor);

            Setor setor = new Setor();

            Etapa etapa = new Etapa();

            Mockito.when(leadRepository.existsByEmailIgnoreCase(requestDTO.getEmail())).thenReturn(false);
            Mockito.when(leadRepository.existsBycnpj(requestDTO.getCnpj())).thenReturn(false);
            Mockito.when(cadastroLeadMapper.toEntity(requestDTO)).thenReturn(lead);
            Mockito.when(vendedorRepository.findById(requestDTO.getVendedorId())).thenReturn(Optional.of(vendedor));
            Mockito.when(setorRepository.findById(requestDTO.getSetorId())).thenReturn(Optional.of(setor));
            Mockito.when(etapaRepository.findById(requestDTO.getEtapaId())).thenReturn(Optional.of(etapa));
            Mockito.when(cadastroLeadMapper.toEndereco(enderecoDto)).thenReturn(endereco);
            Mockito.when(leadRepository.save(Mockito.any(Lead.class))).thenReturn(new Lead());

            leadService.salvar(requestDTO);

            Mockito.verify(leadRepository).save(Mockito.argThat(l ->
                    "30300300000111".equals(l.getCnpj())
                            && "testing@email.com".equals(l.getEmail())
                            && "EmpresaTeste".equals(l.getNomeFantasia())
                            && "Teste LTDA.".equals(l.getRazaoSocial())
                            && Integer.valueOf(2).equals(l.getPotencial())
                            && l.getVendedor() == vendedor
                            && l.getSetor() == setor
                            && l.getEtapa() == etapa));
        }

        @Test
        @DisplayName("Informar um vendedor inexistente deve lançar a VendedorNaoEncontradoException")
        void cadastrarComVendedorInexistenteDeveLancarExcecaoTest(){

            Vendedor vendedor = new Vendedor();
            vendedor.setId(1);
            vendedor.setEmail("fulano@email.com");
            vendedor.setNome("José Alves");
            vendedor.setCodVendedor("AT-011");
            vendedor.setAtivo(true);

            CadastroLeadRequestDTO.EnderecoDto enderecoDto = new CadastroLeadRequestDTO.EnderecoDto();
            enderecoDto.setCep("00000000");
            enderecoDto.setBairro("Vila José");
            enderecoDto.setCidade("Álvares Penteado");
            enderecoDto.setEstado("SP");
            enderecoDto.setPais("Brasil");
            enderecoDto.setNumero("100");
            enderecoDto.setRua("Rua das Flores");

            CadastroLeadRequestDTO requestDTO = new CadastroLeadRequestDTO();
            requestDTO.setCnpj("30300300000111");
            requestDTO.setEmail("testing@email.com");
            requestDTO.setNomeFantasia("EmpresaTeste");
            requestDTO.setRazaoSocial("Teste LTDA.");
            requestDTO.setPotencial(2);
            requestDTO.setVendedorId(1);
            requestDTO.setSetorId(2);
            requestDTO.setEtapaId(1);
            requestDTO.setEndereco(enderecoDto);

            Lead lead = new Lead();
            lead.setCnpj("30300300000111");
            lead.setEmail("testing@email.com");
            lead.setNomeFantasia("EmpresaTeste");
            lead.setRazaoSocial("Teste LTDA.");
            lead.setPotencial(2);
            lead.setVendedor(vendedor);

            Mockito.when(leadRepository.existsByEmailIgnoreCase(requestDTO.getEmail())).thenReturn(false);
            Mockito.when(leadRepository.existsBycnpj(requestDTO.getCnpj())).thenReturn(false);
            Mockito.when(cadastroLeadMapper.toEntity(requestDTO)).thenReturn(lead);
            Mockito.when(vendedorRepository.findById(Mockito.anyInt())).thenReturn(Optional.empty());

            assertThrows(VendedorNaoEncontradoException.class, () -> leadService.salvar(requestDTO));
        }
    }

    @Nested
    @DisplayName("Teste de registro de etapa")
    public class registrarEtapaTest{

        @Test
        @DisplayName("Registrar uma etapa com lead válido deve lançar o histórico")
        void registrarEtapaComLeadValidoDeveLancarHistoricoTest(){

            Etapa etapa = new Etapa();
            LeadEtapaHistorico leadEtapaHistorico = new LeadEtapaHistorico();
            Lead lead = new Lead();
            lead.setEtapa(etapa);

            leadService.registrarEtapa(lead);

            Mockito.verify(historicoRepository).save(Mockito.argThat(historico -> historico.getLead() == lead && historico.getEtapa() == etapa));
        }

        @Test
        @DisplayName("Tentar registrar uma etapa sem defini-la não deve permitir o salvamento")
        void registrarEtapaSemEtapaNaoDeveSalvarTest(){
            Lead lead = new Lead();

            leadService.registrarEtapa(lead);

            Mockito.verify(historicoRepository, Mockito.never()).save(Mockito.any());
        }
    }

}
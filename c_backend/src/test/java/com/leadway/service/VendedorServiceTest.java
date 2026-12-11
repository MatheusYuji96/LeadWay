package com.leadway.service;

import com.leadway.dto.request.AtualizarSenhaRequestDTO;
import com.leadway.dto.request.AtualizarVendedorRequestDTO;
import com.leadway.dto.request.VendedorRequestDTO;
import com.leadway.entity.Cargo;
import com.leadway.entity.Vendedor;
import com.leadway.exception.EmailJaCadastradoException;
import com.leadway.exception.VendedorNaoEncontradoException;
import com.leadway.repository.CargoRepository;
import com.leadway.repository.LeadRepository;
import com.leadway.repository.VendedorRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class VendedorServiceTest {

    @Mock
    VendedorRepository vendedorRepository;

    @Mock
    PasswordHashService passwordHash;

    @Mock
    CargoRepository cargoRepository;

    @Mock
    LeadRepository leadRepository;

    @InjectMocks
    VendedorService vendedorService;

    @Nested
    @DisplayName("Teste de listagem por termo")
    public class ListagemPorTermoTest{

        @Test
        @DisplayName("Fornecer um termo válido resultará em uma listagem filtrada")
        void fornecerUmTermoVálidoResultaraEmUmaListagemFiltradaTest(){

            String termo = "João";
            Vendedor vendedor = new Vendedor();
            vendedor.setNome("João Paulo");
            List<Vendedor> lista = List.of(vendedor);

            Mockito.when(vendedorRepository.findByFiltros(termo)).thenReturn(lista);
            List<Vendedor> resultado = vendedorService.listarPorFiltro(termo);

            assertEquals(1, resultado.size());
            assertSame(vendedor, resultado.getFirst());
            Mockito.verify(vendedorRepository).findByFiltros(termo);
        }
    }

    @Nested
    @DisplayName("Teste de busca por ID")
    public class BuscarPorIDTest{

        @Test
        @DisplayName("Informar ID de vendedor existente deve fazer a busca corretamente")
        void informarIDdeVendedorExistenteDeveFazerBuscaCorretamenteTest(){

            Integer id = 2;
            Vendedor vendedor = new Vendedor();
            vendedor.setId(id);

            Mockito.when(vendedorRepository.findById(id)).thenReturn(Optional.of(vendedor));

            Vendedor buscado = vendedorService.buscar(id);

            assertEquals(2, buscado.getId());
        }

        @Test
        @DisplayName("Informar ID inexistente deve lançar VendedorNaoLocalizadoException")
        void informarIDInexistenteDeveLancarVendedorNaoLocalizadoExceptionTest(){

            Integer id = 9;

            Mockito.when(vendedorRepository.findById(id)).thenReturn(Optional.empty());

            assertThrows(VendedorNaoEncontradoException.class, () -> vendedorService.buscar(id));
        }
    }

    @Nested
    @DisplayName("Teste de cadastro de vendedor")
    public class CadastrarVendedorTest{

        @Test
        @DisplayName("Quando os dados informados estiverem nos formatos adequados, deve cadastrar corretamente")
        void informarDadosValidosDeveCadastrarCorretamenteTest(){

            Vendedor lider = new Vendedor();
            lider.setId(1);

            VendedorRequestDTO dto = new VendedorRequestDTO();
            dto.setNome("José");
            dto.setCargo("VENDEDOR");
            dto.setEmail("jose@email.com");
            dto.setSenha("Abaco123!");
            dto.setTelefone("11111111111");
            dto.setAtivo(true);
            dto.setCodVendedor("AT-123");
            dto.setRegiao("São Paulo");
            dto.setLiderId(1);

            Cargo cargo = new Cargo();
            cargo.setNome("VENDEDOR");

            Mockito.when(vendedorRepository.existsByEmailIgnoreCase(Mockito.anyString())).thenReturn(false);
            Mockito.when(vendedorRepository.findById(1)).thenReturn(Optional.of(lider));
            Mockito.when(cargoRepository.findByNome("VENDEDOR")).thenReturn(Optional.of(cargo));
            Mockito.when(passwordHash.hash("Abaco123!")).thenReturn("senha-criptografada");

            Vendedor vendedor = vendedorService.cadastrar(dto);

            assertEquals("José", vendedor.getNome());
            assertEquals("jose@email.com", vendedor.getEmail());
            assertEquals("senha-criptografada", vendedor.getSenha());
            assertEquals("11111111111", vendedor.getTelefone());
            assertTrue(vendedor.getAtivo());
            assertEquals("AT-123", vendedor.getCodVendedor());
            assertEquals("São Paulo", vendedor.getRegiao());
            assertSame(lider, vendedor.getLider());
            assertSame(cargo, vendedor.getCargo());
            Mockito.verify(vendedorRepository).save(vendedor);
        }

        @Test
        @DisplayName("Quando tentar cadastrar um vendedor com e-mail já existente, deve lançar uma Exception")
        void cadastrarEmailJaExistenteDeveLancarExcecaoTest(){

            VendedorRequestDTO dto = new VendedorRequestDTO();
            dto.setEmail("jose@email.com");

            Mockito.when(vendedorRepository.existsByEmailIgnoreCase(dto.getEmail())).thenReturn(true);

            assertThrows(EmailJaCadastradoException.class, () -> vendedorService.cadastrar(dto));
            Mockito.verify(vendedorRepository, Mockito.never()).save(Mockito.any());
        }
    }

    @Nested
    @DisplayName("Teste de atualização de dados do vendedor")
    public class AtualizarVendedorTest{

        @Test
        @DisplayName("Deve atualizar corretamente quando os dados informados forem válidos")
        void informarDadosValidosDeveAtualizarCorretamenteTest(){

            Integer id = 2;
            Vendedor vendedorExistente = new Vendedor();
            vendedorExistente.setId(id);
            vendedorExistente.setEmail("antigo@email.com");

            Vendedor lider = new Vendedor();
            lider.setId(1);
            lider.setEmail("lider@email.com");

            AtualizarVendedorRequestDTO dto = new AtualizarVendedorRequestDTO();
            dto.setNome("Ronaldo Alves");
            dto.setSenha("BetaGama300?");
            dto.setEmail("ronaldo@email.com");
            dto.setTelefone("11555555555");
            dto.setAtivo(true);
            dto.setCargo("VENDEDOR");
            dto.setCodVendedor("VD-600");
            dto.setRegiao("São Paulo");
            dto.setLiderId(1);

            Cargo cargo = new Cargo();
            cargo.setNome("VENDEDOR");

            Vendedor vendedor = new Vendedor();

            Mockito.when(vendedorRepository.findById(id)).thenReturn(Optional.of(vendedorExistente));
            Mockito.when(vendedorRepository.findById(1)).thenReturn(Optional.of(lider));
            Mockito.when(cargoRepository.findByNome("VENDEDOR")).thenReturn(Optional.of(cargo));
            Mockito.when(vendedorRepository.existsByEmailIgnoreCase("ronaldo@email.com")).thenReturn(false);
            Mockito.when(passwordHash.hash("BetaGama300?")).thenReturn("senha-criptografada");
            Mockito.when(vendedorRepository.save(Mockito.any(Vendedor.class))).thenAnswer(invocation -> invocation.getArgument(0));

            Vendedor atualizar = vendedorService.atualizar(id, dto);

            assertEquals("Ronaldo Alves", atualizar.getNome());
            assertEquals("ronaldo@email.com", atualizar.getEmail());
            assertEquals("senha-criptografada", atualizar.getSenha());
            assertEquals("11555555555", atualizar.getTelefone());
            assertTrue(atualizar.getAtivo());
            assertEquals("VD-600", atualizar.getCodVendedor());
            assertEquals("São Paulo", atualizar.getRegiao());
            assertSame(cargo, atualizar.getCargo());
            assertSame(lider, atualizar.getLider());

            Mockito.verify(vendedorRepository).save(atualizar);
        }

        @Test
        @DisplayName("Quando informar um ID de Vendedor não existente, deve lançar a VendedorNaoEncontradoException")
        void buscarComIDUmVendedorNaoCadastradoDeveLancarExcecaoTest(){

            Vendedor vendedor = new Vendedor();
            vendedor.setId(1);

            AtualizarVendedorRequestDTO dto = new AtualizarVendedorRequestDTO();

            Mockito.when(vendedorRepository.findById(Mockito.anyInt())).thenReturn(Optional.empty());

            assertThrows(VendedorNaoEncontradoException.class, () -> vendedorService.atualizar(vendedor.getId(), dto));
            Mockito.verify(vendedorRepository, Mockito.never()).save(Mockito.any());
        }
    }

    @Nested
    @DisplayName("Teste de atualização da senha do vendedor")
    public class AtualizarSenhaTest{

        @Test
        @DisplayName("Ao informar uma senha válida para os padrões definidos, deve atualizar corretamente")
        void informarSenhaValidaDeveAtualizarCorretamenteTest(){

            AtualizarSenhaRequestDTO dto = new AtualizarSenhaRequestDTO();
            dto.setSenhaAtual("França!1998");
            dto.setNovaSenha("Brasil!2002");

            Vendedor vendedorAnterior = new Vendedor();
            vendedorAnterior.setId(2);
            vendedorAnterior.setSenha("hash-atual");

            Mockito.when(vendedorRepository.findById(2)).thenReturn(Optional.of(vendedorAnterior));
            Mockito.when(passwordHash.verify(dto.getSenhaAtual(), "hash-atual")).thenReturn(true);
            Mockito.when(passwordHash.hash(dto.getNovaSenha())).thenReturn("nova-senha");

            vendedorService.atualizarPasswd(dto, vendedorAnterior.getId());

            assertEquals("nova-senha", vendedorAnterior.getSenha());
            Mockito.verify(passwordHash).verify(dto.getSenhaAtual(), "hash-atual");
            Mockito.verify(passwordHash).hash(dto.getNovaSenha());
            Mockito.verify(vendedorRepository).save(vendedorAnterior);
        }

        @Test
        @DisplayName("Tentar atulizar a senha de um ID inexistente deve resultar na VendedorNaoEncontradoException")
        void informarIDinexistenteDeveLancarExcecaoTest(){

            Integer id = 3;
            AtualizarSenhaRequestDTO dto = new AtualizarSenhaRequestDTO();

            Mockito.when(vendedorRepository.findById(id)).thenReturn(Optional.empty());

            assertThrows(VendedorNaoEncontradoException.class, () -> vendedorService.atualizarPasswd(dto, id));
        }
    }

    @Nested
    @DisplayName("Teste de apagamento de vendedor")
    public class ApagarVendedorTest{

        @Test
        @DisplayName("Fornecer um ID existente deve permitir o apagamento correto do vendedor")
        void trazerIDvalidoDeveApagarVendedorCorretamenteTest(){

            Integer id = 2;
            Vendedor vendedor = new Vendedor();
            vendedor.setId(id);

            Mockito.when(vendedorRepository.existsById(id)).thenReturn(true);
            Mockito.when(leadRepository.existsByVendedor_Id(id)).thenReturn(false);
            Mockito.when(vendedorRepository.existsByLider_Id(id)).thenReturn(false);
            Mockito.doNothing().when(vendedorRepository).deleteById(id);

            vendedorService.apagar(id);

            Mockito.verify(vendedorRepository, Mockito.times(1)).existsById(2);
        }

        @Test
        @DisplayName("Informar um ID inexistente deve lançar a VendedorNaoEncontradoException")
        void trazerIDInvalidoDeveLancarExcecaoTest(){

            Integer id = 6;

            Mockito.when(vendedorRepository.existsById(6)).thenReturn(false);

            assertThrows(VendedorNaoEncontradoException.class, () -> vendedorService.apagar(id));
            Mockito.verify(vendedorRepository, Mockito.never()).deleteById(id);
        }
    }

}
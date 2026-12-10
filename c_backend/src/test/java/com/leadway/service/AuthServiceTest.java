package com.leadway.service;

import com.leadway.entity.Cargo;
import com.leadway.entity.Vendedor;
import com.leadway.exception.CredenciaisInvalidasException;
import com.leadway.exception.EntidadeConflitoException;
import com.leadway.exception.SenhasDiferentesException;
import com.leadway.repository.CargoRepository;
import com.leadway.repository.VendedorRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    VendedorRepository vendedorRepository;
    @Mock
    CargoRepository cargoRepository;
    @Mock
    PasswordHashService passwordHashService;

    @InjectMocks
    AuthService authService;

    @Nested
    @DisplayName("Testes de cadastro")
    public class CadastrarTest {

        @Test
        @DisplayName("Deve retornar vendedor cadastrado quando os dados forem válidos")
        void cadastrarDeveRetornarVendedorQuandoDadosForemValidos() {
            Vendedor vendedor = new Vendedor();
            vendedor.setNome("Maria Souza");
            vendedor.setEmail("maria@email.com");
            vendedor.setSenha("Senha@123");

            Cargo cargo = Mockito.mock(Cargo.class);

            Mockito.when(vendedorRepository.existsByEmail(vendedor.getEmail()))
                    .thenReturn(false);

            Mockito.when(passwordHashService.hash(vendedor.getSenha()))
                    .thenReturn("senha_criptografada");

            Mockito.when(cargoRepository.findByNome("ADMINISTRADOR"))
                    .thenReturn(Optional.of(cargo));

            Mockito.when(vendedorRepository.save(vendedor))
                    .thenReturn(vendedor);

            Vendedor resultado = authService.cadastrar(vendedor, "Senha@123");

            assertNotNull(resultado);
            assertEquals("Maria Souza", resultado.getNome());
            assertEquals("maria@email.com", resultado.getEmail());
        }

        @Test
        @DisplayName("Deve criptografar senha antes de salvar o vendedor")
        void cadastrarDeveCriptografarSenhaAntesDeSalvar() {
            Vendedor vendedor = new Vendedor();
            vendedor.setEmail("maria@email.com");
            vendedor.setSenha("Senha@123");

            Cargo cargo = Mockito.mock(Cargo.class);

            Mockito.when(vendedorRepository.existsByEmail(vendedor.getEmail()))
                    .thenReturn(false);

            Mockito.when(passwordHashService.hash(vendedor.getSenha()))
                    .thenReturn("senha_criptografada");

            Mockito.when(cargoRepository.findByNome("ADMINISTRADOR"))
                    .thenReturn(Optional.of(cargo));

            Mockito.when(vendedorRepository.save(vendedor))
                    .thenReturn(vendedor);

            authService.cadastrar(vendedor, "Senha@123");

            assertEquals("senha_criptografada", vendedor.getSenha());

            Mockito.verify(passwordHashService, Mockito.times(1))
                    .hash("Senha@123");
        }

        @Test
        @DisplayName("Deve lançar SenhasDiferentesException quando senha e confirmação senha não forem iguais")
        void cadastrarDeveLancarExcecaoQuandoSenhasForemDiferentes() {
            Vendedor vendedor = new Vendedor();
            vendedor.setSenha("Senha@123");

            assertThrows(SenhasDiferentesException.class,
                    () -> authService.cadastrar(vendedor, "Senha@456"));
        }

        @Test
        @DisplayName("Deve lançar EntidadeConflitoException quando o e-mail já existir")
        void cadastrarDeveLancarExcecaoQuandoEmailJaExistir() {
            Vendedor vendedor = new Vendedor();
            vendedor.setEmail("maria@email.com");
            vendedor.setSenha("Senha@123");

            Mockito.when(vendedorRepository.existsByEmail(vendedor.getEmail()))
                    .thenReturn(true);

            assertThrows(EntidadeConflitoException.class,
                    () -> authService.cadastrar(vendedor, "Senha@123"));
        }
    }

    @Nested
    @DisplayName("Testes de autenticação")
    public class AutenticarTest {

        @Test
        @DisplayName("Deve autenticar vendedor corretamente com credenciais válidas")
        void autenticarDeveFuncionarCorretamente() {

            Vendedor vendedor = new Vendedor();
            vendedor.setEmail("maria@email.com");
            vendedor.setSenha("senha_criptografada");
            vendedor.setAtivo(true);
            vendedor.setTentativasLogin(4);
            vendedor.setBloqueadoAte(null);

            Mockito.when(vendedorRepository.findByEmail("bianca@email.com"))
                    .thenReturn(Optional.of(vendedor));

            Mockito.when(passwordHashService.verify(
                            "Senha@123", "senha_criptografada"))
                    .thenReturn(true);

            Mockito.when(vendedorRepository.save(vendedor))
                    .thenReturn(vendedor);

            Vendedor resultado = authService.autenticar(
                    "bianca@email.com", "Senha@123");

            assertNotNull(resultado,
                    "O resultado da autenticação não deve ser nulo quando as credenciais forem válidas.");
            assertEquals(vendedor, resultado,
                    "O método deve retornar o vendedor após uma autenticação bem-sucedida.");
            assertEquals(0, resultado.getTentativasLogin(),
                    "As tentativas de login devem ser zeradas após uma autenticação bem-sucedida.");
            assertNull(resultado.getBloqueadoAte(),
                    "A data de bloqueio deve ser removida após uma autenticação bem-sucedida.");

            Mockito.verify(vendedorRepository, Mockito.times(1))
                    .save(vendedor);
        }


        @Test
        @DisplayName("Deve lançar CredenciaisInvalidasException quando e-mail não existir")
        void autenticarDeveLancarExcecaoQuandoEmailNaoExistir() {
            String email = "email_inexistente@email.com";

            Mockito.when(vendedorRepository.findByEmail(email))
                    .thenReturn(Optional.empty());

            assertThrows(CredenciaisInvalidasException.class,
                    () -> authService.autenticar(email, "Senha@123"));

        }

        @Test
        @DisplayName("Deve incrementar tentativas de login quando a senha estiver incorreta")
        void autenticarDeveIncrementarTentativasQuandoSenhaEstiverIncorreta() {

            Vendedor vendedor = new Vendedor();
            vendedor.setEmail("maria@email.com");
            vendedor.setSenha("senha_criptografada");
            vendedor.setAtivo(true);
            vendedor.setTentativasLogin(3);

            Mockito.when(vendedorRepository.findByEmail(vendedor.getEmail()))
                    .thenReturn(Optional.of(vendedor));

            Mockito.when(passwordHashService.verify(
                            "SenhaErrada@123", "senha_criptografada"))
                    .thenReturn(false);

            assertThrows(CredenciaisInvalidasException.class,
                    () -> authService.autenticar(
                            vendedor.getEmail(), "SenhaErrada@123"));

            assertEquals(
                    4,
                    vendedor.getTentativasLogin(),
                    "O contador de tentativas deveria ser incrementado de 3 para 4."
            );

            assertNull(
                    vendedor.getBloqueadoAte(),
                    "A conta não deve ser bloqueada antes de atingir cinco tentativas."
            );
            Mockito.verify(vendedorRepository, Mockito.times(1))
                    .save(vendedor);
        }

        @Test
        @DisplayName("Deve bloquear a conta após cinco tentativas de login incorretas")
        void autenticarDeveBloquearContaAposCincoTentativasIncorretas() {

            // Given
            Vendedor vendedor = new Vendedor();
            vendedor.setEmail("maria@email.com");
            vendedor.setSenha("senha_criptografada");
            vendedor.setAtivo(true);
            vendedor.setTentativasLogin(4);

            Mockito.when(vendedorRepository.findByEmail(vendedor.getEmail()))
                    .thenReturn(Optional.of(vendedor));

            Mockito.when(passwordHashService.verify(
                            "SenhaErrada@123", "senha_criptografada"))
                    .thenReturn(false);

            assertThrows(CredenciaisInvalidasException.class,
                    () -> authService.autenticar(
                            vendedor.getEmail(), "SenhaErrada@123"));

            assertEquals(0, vendedor.getTentativasLogin());
            assertNotNull(vendedor.getBloqueadoAte());

            assertTrue(vendedor.getBloqueadoAte()
                    .isAfter(LocalDateTime.now().plusMinutes(14)));

            Mockito.verify(vendedorRepository, Mockito.times(1))
                    .save(vendedor);
        }


        @Test
        @DisplayName("Deve migrar senha legada em texto puro para senha criptografada")
        void autenticarDeveMigrarSenhaLegada() {

            Vendedor vendedor = new Vendedor();
            vendedor.setEmail("maria@email.com");
            vendedor.setSenha("Senha@123");
            vendedor.setAtivo(true);
            vendedor.setTentativasLogin(0);

            Mockito.when(vendedorRepository.findByEmail(vendedor.getEmail()))
                    .thenReturn(Optional.of(vendedor));

            Mockito.when(passwordHashService.verify("Senha@123", "Senha@123"))
                    .thenReturn(false);

            Mockito.when(passwordHashService.hash("Senha@123"))
                    .thenReturn("senha_criptografada");

            Mockito.when(vendedorRepository.save(vendedor))
                    .thenReturn(vendedor);

            Vendedor resultado = authService.autenticar(
                    vendedor.getEmail(), "Senha@123");

            assertNotNull(resultado);
            assertEquals("senha_criptografada", resultado.getSenha());
            assertEquals(0, resultado.getTentativasLogin());
            assertNull(resultado.getBloqueadoAte());

            Mockito.verify(passwordHashService, Mockito.times(1))
                    .hash("Senha@123");

            Mockito.verify(vendedorRepository, Mockito.times(1))
                    .save(vendedor);
        }
    }
}
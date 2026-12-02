package com.test.automation.steps;

import org.bson.Document;
import org.junit.jupiter.api.Assertions;

import com.test.automation.clients.UserClient;
import com.test.automation.context.TestContext;
import com.test.automation.data.DataFactory;
import com.test.automation.data.MassaMongo;
import com.test.automation.data.Usuario;

import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Entao;
import io.restassured.response.Response;

/**
 * Objetivo: passos dos cenários @mongo, que usam a massa de usuários guardada
 * no MongoDB (features/massa/usuarios-mongo.feature).
 *
 * Quando atualizar: ao criar novas frases que leem ou gravam a massa do MongoDB.
 *
 * Depois do Dado, o usuário vira "esse usuário" (context.getUsuario()), então
 * o cenário reaproveita os passos que já existem (login, consulta...).
 */
public class MassaMongoSteps {

    private final TestContext context;
    private final UserClient userClient = new UserClient();

    public MassaMongoSteps(TestContext context) {
        this.context = context;
    }

    /**
     * 1. Busca a massa no MongoDB pela chave (findOne)
     * 2. Cadastra o usuário na API com um e-mail único
     * 3. Grava de volta no MongoDB o _id e o e-mail (updateOne + $set)
     */
    @Dado("que existe o usuário {string} da massa do MongoDB")
    public void queExisteOUsuarioDaMassaDoMongoDB(String chave) {
        // 1. Lê a massa: o Document funciona como um Map (getString("campo"))
        Document massa = MassaMongo.buscarPorChave(chave);
        Usuario usuario = new Usuario(
                massa.getString("nome"),
                DataFactory.emailUnico(),
                massa.getString("password"),
                massa.getString("administrador"));

        // 2. Cadastra na API (pré-condição: tem que dar 201)
        Response response = userClient.create(usuario);
        Assertions.assertEquals(201, response.statusCode(),
                "Pré-condição: não foi possível cadastrar o usuário da massa '" + chave + "'. Resposta: "
                        + response.asString());
        usuario.setId(response.jsonPath().getString("_id"));
        context.registrarUsuario(usuario.getId()); // a faxina pela API continua valendo
        context.setUsuario(usuario);               // vira "esse usuário" do .feature

        // 3. Grava no MongoDB qual usuário da API saiu desta massa
        MassaMongo.registrarCadastro(chave, usuario.getId(), usuario.getEmail());
    }

    /** Confere no MongoDB (consulta NOVA) se o updateOne gravou o _id certo. */
    @Entao("o documento {string} da massa deve guardar o id desse usuário")
    public void oDocumentoDaMassaDeveGuardarOIdDesseUsuario(String chave) {
        Document massa = MassaMongo.buscarPorChave(chave);
        Assertions.assertEquals(context.getUsuario().getId(), massa.getString("idServeRest"),
                "O documento da massa não guardou o id do usuário cadastrado.");
    }
}

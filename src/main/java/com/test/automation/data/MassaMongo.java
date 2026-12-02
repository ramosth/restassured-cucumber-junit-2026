package com.test.automation.data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.bson.Document;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.test.automation.config.ConfigReader;
import com.test.automation.utils.Log;

/**
 * Objetivo: acesso à massa de dados de teste guardada no MongoDB
 * (banco serverest_massa, coleção massa_usuarios). Só os cenários com a tag
 * @mongo usam esta classe.
 *
 * Quando atualizar: ao criar uma nova operação sobre a massa (ex.: massa de
 * produtos) ou ao mudar o nome do banco/coleção.
 *
 * Paralelo com o Dia 1 (mongosh):
 *   use serverest_massa                       -> getDatabase("serverest_massa")
 *   db.massa_usuarios                         -> getCollection("massa_usuarios")
 *   db.massa_usuarios.findOne({ chave: "x" }) -> find(new Document("chave", "x")).first()
 *   db.massa_usuarios.insertMany([...])       -> insertMany(lista)
 *   db.massa_usuarios.deleteMany({})          -> deleteMany(new Document())
 *   db.massa_usuarios.updateOne({ chave: "x" }, { $set: {...} })
 *                                             -> updateOne(filtro, new Document("$set", ...))
 */
public final class MassaMongo {

    private static final String COLECAO = "massa_usuarios";

    // Arquivo com a massa em JSON (mesmo jeito de achar o caminho do ConfigReader)
    private static final String ARQUIVO_MASSA = System.getProperty("user.dir")
            + "/src/test/resources/massa/usuarios.json";

    // A conexão com o banco. É criada UMA vez só e reaproveitada por todos os
    // cenários (abrir conexão é caro, como abrir o navegador no Selenium).
    private static MongoClient cliente;

    private MassaMongo() {
    }

    /**
     * Devolve a coleção massa_usuarios, conectando no banco na primeira chamada.
     * Endereço e nome do banco vêm do config.properties (mongo.uri e mongo.database).
     */
    private static MongoCollection<Document> colecao() {
        if (cliente == null) {
            cliente = MongoClients.create(ConfigReader.get("mongo.uri", "mongodb://localhost:27017"));
        }
        return cliente
                .getDatabase(ConfigReader.get("mongo.database", "serverest_massa"))
                .getCollection(COLECAO);
    }

    /**
     * Busca um documento da massa pela chave (ex.: "cliente_padrao").
     * Equivale a: db.massa_usuarios.findOne({ chave: "cliente_padrao" })
     *
     * Se a chave não existir, falha com uma mensagem clara, em vez de um
     * NullPointerException lá na frente.
     */
    public static Document buscarPorChave(String chave) {
        Document filtro = new Document("chave", chave);
        Document documento = colecao().find(filtro).first();
        if (documento == null) {
            throw new IllegalArgumentException("Massa não encontrada no MongoDB: chave '" + chave + "'.");
        }
        return documento;
    }

    /**
     * SEED: grava no MongoDB os usuários do arquivo massa/usuarios.json.
     *
     * Começa SEMPRE limpando a coleção: se uma execução anterior foi interrompida
     * antes do @After, sobrariam documentos repetidos. Assim todo cenário parte
     * da mesma massa, sem depender do que aconteceu antes (testes independentes).
     */
    public static void semear() {
        limpar();
        try {
            // 1. Lê o arquivo inteiro como texto
            String json = Files.readString(Path.of(ARQUIVO_MASSA));
            // 2. Converte o texto em Document e pega a lista que está em "usuarios"
            List<Document> usuarios = Document.parse(json).getList("usuarios", Document.class);
            // 3. Grava todos de uma vez
            colecao().insertMany(usuarios);
            Log.info("MongoDB: massa semeada com " + usuarios.size() + " usuário(s).");
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível ler a massa em " + ARQUIVO_MASSA, e);
        }
    }

    /**
     * LIMPEZA: apaga todos os documentos da coleção massa_usuarios.
     * new Document() é um filtro vazio, o mesmo { } do deleteMany({}) no mongosh.
     */
    public static void limpar() {
        long apagados = colecao().deleteMany(new Document()).getDeletedCount();
        Log.info("MongoDB: limpeza da massa, " + apagados + " documento(s) apagado(s).");
    }

    /**
     * UPDATE: grava no documento da massa o que a API devolveu no cadastro
     * (o _id e o e-mail gerado), para saber qual usuário da ServeRest saiu
     * de qual massa.
     *
     * Equivale a:
     *   db.massa_usuarios.updateOne(
     *     { chave: "cliente_padrao" },
     *     { $set: { idServeRest: "...", email: "..." } }
     *   )
     */
    public static void registrarCadastro(String chave, String idServeRest, String email) {
        Document filtro = new Document("chave", chave);
        Document novosValores = new Document("idServeRest", idServeRest).append("email", email);
        Document alteracao = new Document("$set", novosValores);
        colecao().updateOne(filtro, alteracao);
    }
}

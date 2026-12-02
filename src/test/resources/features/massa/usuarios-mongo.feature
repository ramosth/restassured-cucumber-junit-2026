# language: pt
# Objetivo: cenários que usam a massa de usuários guardada no MongoDB
#           (seed no @Before e limpeza no @After, pela tag @mongo).
# Quando atualizar: ao incluir uma nova chave em massa/usuarios.json ou um novo uso da massa.
# Precisa do MongoDB rodando (docker start mongo-estudo). Fora da @regression de propósito.
@mongo @massa-mongo
Funcionalidade: Massa de usuários no MongoDB
  Como QA
  Quero buscar os dados de teste numa massa centralizada no MongoDB
  Para alterar os dados num lugar só e citar apenas a chave nos cenários

  Esquema do Cenário: <id> - <descricao>
    Dado que existe o usuário "<chave>" da massa do MongoDB
    Quando faço login com o e-mail e a senha desse usuário
    Então o status da resposta deve ser 200
    E a mensagem deve ser "Login realizado com sucesso"
    E o documento "<chave>" da massa deve guardar o id desse usuário

    Exemplos:
      | id       | descricao                             | chave          |
      | MASSA-01 | Login de cliente vindo da massa       | cliente_padrao |
      | MASSA-02 | Login de administrador vindo da massa | admin_padrao   |

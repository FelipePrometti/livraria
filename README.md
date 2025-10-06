# Projeto Livraria - Deploy Automatizado na Azure

Este repositório contém os scripts e as configurações necessárias para provisionar e implantar uma aplicação Java (API de Livraria) na nuvem da **Microsoft Azure**. O processo utiliza **Azure CLI** para criar a infraestrutura e **GitHub Actions** para automação de CI/CD.

## Integrantes
- RM555174 – Felipe Menezes Prometti
- RM558876 – Samuel Damasceno

## 📜 Arquitetura da Solução

A infraestrutura na Azure é composta pelos seguintes serviços:

* **Grupo de Recursos (`rg-livraria`)**: Um contêiner lógico para agrupar todos os recursos do projeto.
* **Banco de Dados SQL do Azure (`sqlserver-rm555174`)**: Um servidor SQL para hospedar o banco de dados da aplicação.
    * **Database (`livrariadevdb`)**: O banco de dados relacional onde os dados da livraria são armazenados.
* **Plano do Serviço de Aplicativo (`planLivraria`)**: Define a capacidade de computação (SKU F1 - Gratuito, Linux) para rodar a aplicação web.
* **Serviço de Aplicativo (`livraria-rm555174`)**: O serviço que hospeda a aplicação Java 17, tornando-a acessível pela web.
* **Application Insights (`ai-livraria`)**: Ferramenta de monitoramento de performance (APM) para acompanhar a saúde e o desempenho da aplicação em tempo real.
* **DDL das Tabelas**: Criado e gerenciado via migrações com **Flyway**.

### Tabelas Criadas pelo Flyway

Abaixo está o DDL (Data Definition Language) principal executado pelo Flyway para estruturar o banco de dados na primeira inicialização da aplicação.

```sql
CREATE TABLE autor (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    nome VARCHAR(255) NOT NULL,
    nacionalidade VARCHAR(255)
);

CREATE TABLE editora (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    nome VARCHAR(255) NOT NULL,
    cidade VARCHAR(255)
);

CREATE TABLE livro (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    titulo VARCHAR(255) NOT NULL,
    isbn VARCHAR(255) NOT NULL UNIQUE,
    autor_id BIGINT NOT NULL,
    editora_id BIGINT NOT NULL,
    CONSTRAINT fk_livro_autor FOREIGN KEY (autor_id) REFERENCES autor(id),
    CONSTRAINT fk_livro_editora FOREIGN KEY (editora_id) REFERENCES editora(id)
);
```

---

## 🗂️ Arquivos Utilizados

O deploy é orquestrado por meio de dois scripts principais e um workflow do GitHub Actions.

### 1. `create-sql-server.sh`

Este script é responsável por criar toda a infraestrutura do banco de dados na Azure.

**O que ele faz:**
* Cria um grupo de recursos chamado `rg-livraria`.
* Provisiona um servidor SQL.
* Cria um banco de dados vazio chamado `livrariadevdb`.
* Configura uma regra de firewall para permitir acesso público ao servidor (ideal para ambientes de desenvolvimento/estudo).

```bash
#!/bin/bash

# Variáveis de configuração
RG="rg-livraria"
LOCATION="brazilsouth"
SERVER_NAME="sqlserver-rm555174"
USERNAME="admsql"
PASSWORD="Fiap@2tdsvms" # Evite senhas hardcoded em produção
DBNAME="livrariadevdb"

# Cria o grupo de recursos
az group create --name $RG --location $LOCATION

# Cria o servidor SQL
az sql server create -l $LOCATION -g $RG -n $SERVER_NAME -u $USERNAME -p $PASSWORD --enable-public-network true

# Cria o banco de dados
az sql db create -g $RG -s $SERVER_NAME -n $DBNAME --service-objective Basic

# Cria a regra de firewall para permitir acesso de todos os IPs
az sql server firewall-rule create -g $RG -s $SERVER_NAME -n AllowAll --start-ip-address 0.0.0.0 --end-ip-address 255.255.255.255

echo "Infraestrutura do banco de dados criada com sucesso!"
```

***

### 2. `livraria-deploy.sh`

Este script cria os recursos da aplicação e configura o pipeline de deploy automático via GitHub Actions.

**O que ele faz:**
* Cria um recurso do **Application Insights** para monitoramento.
* Cria um **Plano de Serviço de Aplicativo** e um **Serviço de Aplicativo (Web App)** para a aplicação Java 17.
* Configura as variáveis de ambiente no Web App, incluindo as credenciais do banco de dados e a string de conexão do Application Insights.
* Conecta o Web App ao Application Insights.
* Configura e autoriza o **GitHub Actions** a realizar o deploy automático no Web App sempre que houver um push na branch `main`.

```bash
#!/bin/bash

# Variáveis de Configuração da Aplicação
export RESOURCE_GROUP_NAME="rg-livraria"
export WEBAPP_NAME="livraria-rm555174"
export APP_SERVICE_PLAN="planLivraria"
export LOCATION="brazilsouth"
export RUNTIME="JAVA:17-java17"
export GITHUB_REPO_NAME="FelipePrometti/livraria" # Altere para o seu repositório
export BRANCH="main"
export APP_INSIGHTS_NAME="ai-livraria"

# Variáveis do Banco de Dados
export DB_SERVER_NAME="sqlserver-rm555174"
export DB_NAME="livrariadevdb"
export DB_USER="admsql"
export DB_PASSWORD="Fiap@2tdsvms" # Evite senhas hardcoded em produção

# Construção da URL JDBC dinamicamente
export JDBC_URL="jdbc:sqlserver://${DB_SERVER_NAME}.database.windows.net:1433;database=${DB_NAME};encrypt=true;trustServerCertificate=false;hostNameInCertificate=*.database.windows.net;loginTimeout=30;"

# Criação dos recursos (App Insights, Plano, Web App)
az monitor app-insights component create --app "$APP_INSIGHTS_NAME" --location "$LOCATION" --resource-group "$RESOURCE_GROUP_NAME" --application-type web
az appservice plan create --name "$APP_SERVICE_PLAN" --resource-group "$RESOURCE_GROUP_NAME" --location "$LOCATION" --sku F1 --is-linux
az webapp create --name "$WEBAPP_NAME" --resource-group "$RESOURCE_GROUP_NAME" --plan "$APP_SERVICE_PLAN" --runtime "$RUNTIME"

# Recuperar a String de Conexão do Application Insights
CONNECTION_STRING=$(az monitor app-insights component show --app "$APP_INSIGHTS_NAME" --resource-group "$RESOURCE_GROUP_NAME" --query connectionString --output tsv)

# Configurar as Variáveis de Ambiente da Aplicação
az webapp config appsettings set --name "$WEBAPP_NAME" --resource-group "$RESOURCE_GROUP_NAME" --settings \
APPLICATIONINSIGHTS_CONNECTION_STRING="$CONNECTION_STRING" \
ApplicationInsightsAgent_EXTENSION_VERSION="~3" \
SPRING_DATASOURCE_USERNAME="$DB_USER" \
SPRING_DATASOURCE_PASSWORD="$DB_PASSWORD" \
SPRING_DATASOURCE_URL="$JDBC_URL"

# Configurar GitHub Actions para Build e Deploy automático
az webapp deployment github-actions add --name "$WEBAPP_NAME" --resource-group "$RESOURCE_GROUP_NAME" --repo "$GITHUB_REPO_NAME" --branch "$BRANCH" --login-with-github

echo "Deploy feito com sucesso!"
```

***

### 3. `.github/workflows/main.yml`

Este é o arquivo do workflow do GitHub Actions. Ele é criado automaticamente pelo comando `az webapp deployment github-actions add`. Sua função é automatizar o build e o deploy da aplicação.

**O que ele faz:**
* **Gatilho**: É acionado a cada `push` na branch `main`.
* **Build**:
    1.  Prepara o ambiente com Java 17.
    2.  Executa o comando `./gradlew build` para compilar o código e gerar o arquivo `.jar`.
    3.  Utiliza os **GitHub Secrets** (`SPRING_DATASOURCE_URL`, `USERNAME`, `PASSWORD`) para acessar o banco de dados durante o build.
* **Deploy**:
    1.  Envia o arquivo `.jar` gerado para o Azure Web App.
    2.  Utiliza um **Publish Profile**, armazenado como um secret, para autenticar a ação de deploy no Azure.

```yaml
name: 'Build and deploy JAR app to Azure Web App'

on:
  push:
    branches:
      - main
  workflow_dispatch:

jobs:
  build-and-deploy:
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v2

    - name: Set up Java version
      uses: actions/setup-java@v1
      with:
        java-version: '17'

    - name: Grant execute permission to gradlew
      run: chmod +x ./gradlew

    - name: Build with Gradle
      env:
        SPRING_DATASOURCE_URL: ${{ secrets.SPRING_DATASOURCE_URL }}
        SPRING_DATASOURCE_USERNAME: ${{ secrets.SPRING_DATASOURCE_USERNAME }}
        SPRING_DATASOURCE_PASSWORD: ${{ secrets.SPRING_DATASOURCE_PASSWORD }}
      run: ./gradlew build --stacktrace

    - name: Deploy to Azure Web App
      uses: azure/webapps-deploy@v2
      with:
        app-name: 'livraria-rm555174'
        publish-profile: ${{ secrets.AZUREAPPSERVICE_PUBLISHPROFILE_... }}
        package: 'build/libs/*.jar'
```

---

## 🚀 Como Executar

1.  **Pré-requisitos**:
    * Tenha o [Azure CLI](https://docs.microsoft.com/cli/azure/install-azure-cli) instalado.
    * Faça login na sua conta Azure com `az login`.

2.  **Criar a Infraestrutura do Banco de Dados**:
    * Dê permissão de execução ao script: `chmod +x create-sql-server.sh`
    * Execute o script: `./create-sql-server.sh`

3.  **Criar a Aplicação e Configurar o CI/CD**:
    * Dê permissão de execução ao script: `chmod +x livraria-deploy.sh`
    * Execute o script: `./livraria-deploy.sh`. Você será solicitado a autenticar no GitHub.

4.  **Deploy Automático**:
    * Após a execução do segundo script, o workflow do GitHub Actions será criado no seu repositório.
    * Qualquer `push` para a branch `main` irá automaticamente disparar o processo de build e deploy da aplicação para a Azure.

---

## 💻 Interface e Operações

A interface para interagir com a aplicação e realizar as operações de CRUD (Criar, Ler, Atualizar, Excluir) é construída com **Thymeleaf**. As páginas web geradas dinamicamente permitem cadastrar, visualizar, editar e remover livros, autores e editoras diretamente pelo navegador.

Neste projeto, não é utilizada a interface do Swagger UI para a manipulação dos dados. Todas as interações são feitas através das telas da aplicação.

---

## ✅ Verificação

Após o deploy, você pode verificar se os dados foram inseridos corretamente no banco de dados (pela migração do Flyway ou pela interação com a aplicação) com os seguintes comandos SQL:

```sql
SELECT * FROM autor;
SELECT * FROM editora;
SELECT * FROM livro;
```

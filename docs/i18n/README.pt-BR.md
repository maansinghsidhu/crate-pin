# CaixaPin (CratePin)

**Inventário residencial offline-first, pinos interativos em fotos, rastreador de caixas QR e mapa de quadro elétrico para Android — sem anúncios e sem limite de itens.**

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![License](https://img.shields.io/badge/License-Apache--2.0-blue.svg)](../../LICENSE)
[![Android](https://img.shields.io/badge/Android-API%2026%2B%20(Target%2035)-3DDC84.svg)](../../app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF.svg)](../../gradle/libs.versions.toml)
[![FOSS](https://img.shields.io/badge/FOSS%20Flavor-Zero%20Internet%20Permission-0284C7.svg)](../../app/src/foss/AndroidManifest.xml)

> Alvos de distribuição: **F-Droid** · **IzzyOnDroid** · **GitHub Releases (APK FOSS)** · **Google Play (Play AAB)**

---

## Identidade Visual e Recursos Nativos do Android

Projetado com uma estética de **Planta Arquitetônica e Grade Tátil de Rotuladora** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):
- **Temas**: Papel Vegetal (Claro) e Azul Planta (Escuro) com tipografia offline embutida (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono` tabular) e opção de cor dinâmica Material You.
- **Widget Jetpack Glance (`QuickBoxBreakerWidgetReceiver`)**: Widget redimensionável na tela inicial mostrando contagem de caixas e disjuntores, circuitos críticos/desarmados e leitura QR em 1 toque.
- **Atalhos do App**: `Ler QR da Caixa`, `Mapa de Disjuntores` e `Nova Caixa` (`res/xml/shortcuts.xml`).
- **Receptor de Compartilhamento**: Compartilhe qualquer imagem (`image/*`) da câmera ou galeria direto no CaixaPin para fixar itens ou rodar OCR de placas.

---

## Recursos Grátis vs Pro

O CaixaPin usa um `EntitlementRepository` limpo (`BuildConfig.BILLING_ENABLED = false`) com seletor **Prévia Grátis ↔ Pro** em tempo real nas Configurações para testar cada fluxo offline sem credenciais de cobrança.

### Plano Grátis (Cofre Principal Ilimitado)
- **Cômodos, Caixas, Itens e Quadros Ilimitados**: Sem limite de 100 itens e sem barreira de assinatura.
- **Pinos Interativos em Fotos (`InteractivePhotoPinCanvas`)**: Dê zoom com pinça (`1x–4x`) e mova fotos de caixas abertas, painéis ou quadros elétricos, colocando pinos numerados arrastáveis (`[0f..1f]`).
- **Mapeador de Quadro Elétrico (`LoadCenterDiagram`)**: Esquema em duas colunas com número de posição, amperagem, tensão, polos, tipos (`STANDARD`, `GFCI`, `AFCI`, `DUAL_FUNCTION`, `TWO_POLE_240V`, `MAIN`), cômodos vinculados e status `ON` / `OFF` / `TRIPPED`.
- **Etiquetas QR Offline e Vínculo DIY (`QrPayloadCodec`)**: Gere códigos QR `cratepin://bin/...` e `cratepin://breaker/...` com ZXing, ou leia e vincule códigos de barras e adesivos caseiros (`QR`, `Data Matrix`, `Code 128`, `Code 39`, `EAN-13`, `UPC-A`).
- **Backup ZIP Criptografado (`EncryptedVaultCodec`)**: Exporte e restaure cômodos, caixas, itens, quadros, disjuntores e fotos embutidas em ZIP protegido por **AES-256-GCM + PBKDF2-HMAC-SHA256** (120.000 iterações) ou JSON/ZIP simples.

### Plano Pro (IA 100% no Dispositivo e PDFs de Impressão/Seguro)
- **Marcador Visual IA (`BinVisionTagger`)**: Analisa fotos de caixas abertas no dispositivo com correspondência de palavras-chave OCR e heurísticas de cor/contraste para sugerir etiquetas, categorias, valores e coordenadas.
- **OCR de Placas de Eletrodomésticos e Ferramentas (`ApplianceNameplateParser`)**: Extrai marca, modelo, número de série e classificação elétrica (`V` / `A` / `W`) totalmente offline.
- **PDFs de Folhas de Etiquetas QR Multi-Up (`LabelSheetSpec` / `PdfExportEngine`)**: Gere PDFs prontos para impressão em **Avery 5160 (30/folha)**, **Avery 5163 (10/folha)**, **Avery 5164 (6/folha)** e **Térmica 4×6** com deslocamento de posições usadas e resumo do conteúdo.
- **Manifesto de Mudança e PDF de Valor de Reposição (`InsuranceReportCalculator` / `PdfExportEngine`)**: Exporte dossiês multipáginas com totais por categoria, listas detalhadas, diretório de disjuntores e índice de fotos.

---

## Privacidade e Arquitetura Dual-Flavor

O CaixaPin separa ferramentas offline de código aberto (`src/foss/`) de integrações opcionais do Google Play (`src/play/`) por trás de interfaces limpas em `src/main/`.

| Recurso | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
|---|---|---|
| Permissões de Rede | **Removidas (`tools:node="remove"` em `INTERNET` e `ACCESS_NETWORK_STATE`)** | `INTERNET` e `ACCESS_NETWORK_STATE` (apenas sincronização opt-in) |
| Motor OCR e Visão | **Tesseract 5 (`tesseract4android`, Apache-2.0) + ZXing** | **ML Kit Text Recognition v2 + ML Kit Barcode + fallback ZXing** |
| Autenticação | Apenas perfil local offline (zero GMS) | Google OAuth opcional via Credential Manager + Firebase Auth |
| Sincronização na Nuvem | Desativada (`isCloudSyncSupported = false`) | Sincronização opcional de metadados Firestore (com fallback local quando não provisionado) |
| Anúncios / Rastreadores | **Nenhum** | **Nenhum** |
| Metadados Reproduzíveis | `dependenciesInfo { includeInApk = false; includeInBundle = false }` | `dependenciesInfo { includeInApk = false; includeInBundle = false }` |

### Isolamento de Locatário e Banco (Play Cloud Sync)
Quando o backup opcional em nuvem está configurado na build `play`, o CaixaPin aplica isolamento estrito:
- **Locatário Firebase Auth**: `crate-pin-y00ly`
- **Banco Firestore Nomeado**: `crate-pin`
- **Caminhos Firestore**: Estritamente sob `/tenants/crate-pin/users/{uid}/(rooms|bins|breakers|stats)` com regras de segurança de `ownerUid` imutável.
- **Garantia de Privacidade**: Zero PII ou campos de faturamento nos documentos em nuvem. Os dados locais permanecem 100% offline-first ao sair.

### Central Dedicada de Configurações e Pro
O CaixaPin inclui uma **Central de Configurações e Conta**:
- **Login / Cadastro Opcional**: Google OAuth fluido via Credential Manager + Firebase Auth (E-mail/Senha e Google).
- **Exclusão de Conta**: Encerramento completo por autoatendimento que apaga com segurança os dados remotos na nuvem.
- **Gestão do Plano Pro**: Alternância Grátis ↔ Pro em tempo real e status de assinatura para testar e desbloquear IA de caixas, OCR de placas, PDFs Avery/Térmicos e relatórios para seguro.

---

## Compilar e Testar a partir do Código-Fonte

Requer **JDK 17** e **Android SDK Platform 35** (`minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`).

```bash
# Compilar APK debug FOSS 100% open source (zero dependências Google/Firebase)
./gradlew assembleFossDebug

# Executar testes unitários JVM + Robolectric para a variante FOSS
./gradlew testFossDebugUnitTest
```

Outras tarefas úteis:
- `./gradlew assembleFossRelease` — APK FOSS reproduzível de lançamento
- `./gradlew detekt spotlessCheck lintFossDebug` — Análise estática, formatação e Android Lint

---

## Stack Tecnológica

- **Linguagem e UI**: Kotlin `2.0.21`, Jetpack Compose (BOM `2024.12.01`), Material 3 + `WindowSizeClass`, Navigation Compose
- **Persistência**: Room `2.6.1` (KSP), DataStore Preferences `1.1.1`, Kotlinx Serialization JSON `1.7.3`
- **Câmera e Visão**: CameraX `1.4.2`, ExifInterface, ZXing Core `3.5.3`, Tesseract4Android `4.9.0` (`foss`), ML Kit Text & Barcode (`play`)
- **Integração com o Sistema**: Jetpack Glance `1.1.1`, Android `PdfDocument`, `FileProvider`, `javax.crypto` (`AES/GCM/NoPadding`)
- **Qualidade e Ferramentas**: Detekt `1.23.7`, Spotless (`ktlint 1.4.1`), JUnit 4, Robolectric `4.14.1`, Turbine `1.2.0`

---

## Licença

Licenciado sob a **Apache License, Version 2.0**. Veja [`LICENSE`](../../LICENSE) para o texto completo.

# CaixaPin — Política de Privacidade

**Última atualização:** 2026-12-03 · **ID do pacote:** `io.appfactory.cratepin`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | **Português (Brasil)** | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Armazenamento Offline-First
Todos os cômodos, caixas de armazenamento, fotos, avaliações de itens e quadros de disjuntores são armazenados **100% localmente no seu dispositivo** em Room SQLite e armazenamento interno do app. Quadros de câmera, leituras QR e OCR de placas nunca saem do seu telefone.

## 2. Zero Anúncios e Zero Rastreadores
O CaixaPin não contém **nenhum SDK de anúncios**, **nenhuma análise comportamental** e **nenhuma biblioteca de rastreamento de terceiros**.

## 3. Modo Offline de Código Aberto (Variante `foss`)
A compilação `foss` de código aberto (distribuída no F-Droid, IzzyOnDroid e GitHub Releases) remove completamente as permissões `INTERNET` e `ACCESS_NETWORK_STATE` e usa Tesseract 5 + ZXing de código aberto. Todo o inventário, fotos, mapas elétricos e backups ZIP criptografados com AES-256-GCM ficam exclusivamente no seu dispositivo.

## 4. Sincronização Opcional na Nuvem (Variante `play`)
O login de conta é estritamente opcional. Se você optar por ativar na variante Google Play via Google ou E-mail e Senha, apenas os metadados do cofre (nomes de cômodos, rótulos de caixas, resumos de itens, quadros de disjuntores e contagens — nunca fotos de caixas ou credenciais de pagamento) são sincronizados com o banco isolado por locatário do CaixaPin (`crate-pin` no Firestore) vinculado ao seu ID de usuário autenticado.

## 5. Backups Criptografados e Controle de Dados
Você mantém total propriedade e controle dos seus dados a qualquer momento:
- Exporte e restaure todo o seu cofre (incluindo fotos) como arquivo ZIP criptografado com **AES-256-GCM + PBKDF2-HMAC-SHA256** ou JSON/ZIP simples diretamente no **Estúdio** ou nas **Configurações**.
- Limpe miniaturas temporárias e arquivos PDF/etiquetas em cache com um toque.
- Exclua permanentemente sua conta na nuvem e os dados sincronizados a qualquer momento em **Configurações -> Conta -> Excluir Conta**, mantendo seu cofre local intacto, ou pelo [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#crate-pin).
- Consulte a política oficial do editor: [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#crate-pin).

## 6. Aviso de Segurança Elétrica
Os mapas de disjuntores e a documentação de painéis elétricos do CaixaPin são apenas registros de referência pessoal. Siga sempre as normas elétricas locais, desligue a chave geral antes de mexer no quadro e confirme tensão zero com um testador aprovado antes de tocar em qualquer fio ou componente.
